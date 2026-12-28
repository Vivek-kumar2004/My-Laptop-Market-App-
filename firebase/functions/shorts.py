from __future__ import annotations

from firebase_admin import firestore

from products_write import (
    _delete_stored_image,
    _field,
    _product,
    _save_video,
    _text,
    _vendor,
    normalize_price_type,
)


def _dealer_logo(vendor: dict) -> str:
    from auth import uploaded_dealer_logo_url

    return uploaded_dealer_logo_url(vendor.get("logo_url") or vendor.get("logo"))


def _shorts():
    return firestore.client().collection("shorts")


def _next_short_id() -> int:
    client = firestore.client()
    ref = client.collection("settings").document("counters")
    transaction = client.transaction()

    @firestore.transactional
    def allocate(transaction):
        snap = ref.get(transaction=transaction)
        current = int((snap.to_dict() or {}).get("shorts") or 0)
        nxt = current + 1
        transaction.set(ref, {"shorts": nxt}, merge=True)
        return nxt

    return allocate(transaction)


def _lot_available(product_id) -> bool:
    if not product_id:
        return False
    try:
        product = _product(int(product_id))
    except (TypeError, ValueError):
        return False
    if product is None:
        return False
    status = int(product.get("status") or 0)
    stock = int(product.get("stock") or 0)
    return status == 1 and stock > 0


def _format_short(doc_id: str, data: dict, vendor: dict | None = None) -> dict:
    vendor = vendor or {}
    product_id = data.get("product_id")
    available = _lot_available(product_id)
    return {
        "id": str(data.get("id") or doc_id),
        "vendor_id": data.get("vendor_id"),
        "product_id": product_id if available else None,
        "url": _text(data.get("url")),
        "caption": _text(data.get("caption")),
        "hashtags": _text(data.get("hashtags")),
        "product_name": _text(data.get("product_name")),
        "price": _text(data.get("price")),
        "price_type": _text(data.get("price_type")),
        "quantity": _text(data.get("quantity")),
        "category": _text(data.get("category")),
        "condition": _text(data.get("condition")),
        "vendor_name": _text(vendor.get("shop_name")),
        "vendor_logo_url": _dealer_logo(vendor),
        "vendor_gst_verified": int(vendor.get("gst_verified") or 0),
        "lot_available": available,
        "independent": not bool(product_id),
    }


def _legacy_product_shorts() -> list[dict]:
    rows = []
    vendors = {}
    for doc in firestore.client().collection("products").stream():
        product = doc.to_dict() or {}
        url = _text(product.get("youtube_video"))
        if not url or "youtu" in url.lower():
            continue
        vendor_id = product.get("vendor_id")
        if vendor_id not in vendors:
            vendors[vendor_id] = _vendor(int(vendor_id)) if str(vendor_id).isdigit() else {}
        vendor = vendors.get(vendor_id) or {}
        product_id = product.get("id")
        rows.append(
            {
                "id": f"lot-{product_id}",
                "vendor_id": vendor_id,
                "product_id": product_id,
                "url": url,
                "caption": _text(product.get("description")),
                "hashtags": "",
                "product_name": _text(product.get("product_name")),
                "price": _text(product.get("price")),
                "price_type": normalize_price_type(product.get("price_type")) or "",
                "quantity": str(product.get("stock") or ""),
                "category": _text(product.get("category")),
                "condition": _text(product.get("condition")),
                "vendor_name": _text(vendor.get("shop_name")),
                "vendor_logo_url": _dealer_logo(vendor),
                "vendor_gst_verified": int(vendor.get("gst_verified") or 0),
                "lot_available": _lot_available(product_id),
                "independent": False,
            }
        )
    return rows


def list_shorts(_req=None) -> tuple[dict, int]:
    rows = []
    seen_urls = set()
    for doc in _shorts().stream():
        data = doc.to_dict() or {}
        if str(data.get("moderation_status") or "").strip().lower() in {"hidden", "deleted"} or data.get("deleted_at"):
            continue
        vendor = _vendor(int(data.get("vendor_id") or 0)) if str(data.get("vendor_id") or "").isdigit() else {}
        item = _format_short(doc.id, data, vendor)
        if item["url"]:
            rows.append(item)
            seen_urls.add(item["url"])
    for item in _legacy_product_shorts():
        if item["url"] not in seen_urls:
            rows.append(item)
    rows.sort(key=lambda item: str(item.get("id")), reverse=True)
    return {"status": True, "data": rows}, 200


def create_short(req) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to add a short"}, 422
    vendor_id = int(vendor_raw)
    vendor = _vendor(vendor_id)
    if vendor is None:
        return {"status": False, "message": "Vendor not found"}, 404
    upload = req.files.get("short_video") if req.files else None
    object_name = _field(req, "video_object")
    if object_name:
        from media_upload import stored_video_url

        url, error = stored_video_url(object_name)
    elif upload is None or not getattr(upload, "filename", ""):
        return {"status": False, "message": "Choose a video from your gallery"}, 422
    else:
        url, error = _save_video(upload)
    if error:
        return {"status": False, "message": error}, 422

    product_raw = _field(req, "product_id")
    product_id = int(product_raw) if product_raw.isdigit() else None
    product = _product(product_id) if product_id else None
    if product_id and (product is None or int(product.get("vendor_id") or 0) != vendor_id):
        return {"status": False, "message": "Linked stock was not found"}, 404

    short_id = _next_short_id()
    doc = {
        "id": short_id,
        "vendor_id": vendor_id,
        "product_id": product_id,
        "url": url,
        "caption": _field(req, "caption"),
        "hashtags": _field(req, "hashtags"),
        "product_name": _field(req, "product_name") or _text((product or {}).get("product_name")),
        "price": _field(req, "price") or _text((product or {}).get("price")),
        "price_type": normalize_price_type(_field(req, "price_type"))
        or normalize_price_type((product or {}).get("price_type"))
        or "",
        "quantity": _field(req, "quantity") or str((product or {}).get("stock") or ""),
        "category": _field(req, "category") or _text((product or {}).get("category")),
        "condition": _field(req, "condition") or _text((product or {}).get("condition")),
        "status": 1,
    }
    _shorts().document(str(short_id)).set(doc)
    if product is not None:
        old = _text(product.get("youtube_video"))
        product["_ref"].update({"youtube_video": url})
        if old and old != url and "youtu" not in old.lower():
            # Keep the previous file if another independent short still uses it.
            still_used = any(_text((row.to_dict() or {}).get("url")) == old for row in _shorts().stream())
            if not still_used:
                _delete_stored_image(old)
    return {"status": True, "message": "Short published", "data": _format_short(str(short_id), doc, vendor)}, 200


def delete_independent_short(req, short_id: int) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to remove a short"}, 422
    ref = _shorts().document(str(short_id))
    snap = ref.get()
    if not snap.exists:
        return {"status": False, "message": "Short not found"}, 404
    data = snap.to_dict() or {}
    if int(data.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Short not found"}, 404
    url = _text(data.get("url"))
    product_id = data.get("product_id")
    ref.delete()
    if product_id:
        product = _product(int(product_id))
        if product and _text(product.get("youtube_video")) == url:
            product["_ref"].update({"youtube_video": None})
    if url:
        still_used = any(_text((row.to_dict() or {}).get("url")) == url for row in _shorts().stream())
        if not still_used:
            product_still = False
            if product_id:
                product = _product(int(product_id))
                product_still = bool(product and _text(product.get("youtube_video")) == url)
            if not product_still:
                _delete_stored_image(url)
    return {"status": True, "message": "Short removed"}, 200


def unlink_product_shorts(product_id: int) -> None:
    for doc in _shorts().where("product_id", "==", product_id).stream():
        doc.reference.update({"product_id": None})
