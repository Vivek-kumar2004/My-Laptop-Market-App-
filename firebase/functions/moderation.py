from __future__ import annotations

from datetime import datetime, timezone

from firebase_admin import firestore

DELETE_REASONS = [
    "Incorrect product information",
    "Duplicate listing",
    "Invalid product images",
    "Misleading pricing",
    "Spam",
    "Prohibited content",
    "Sold or unavailable stock",
    "Other",
]


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def _admin_name(admin: dict | None) -> str:
    admin = admin or {}
    return _text(admin.get("username")) or f"admin-{int(admin.get('admin_id') or 0)}"


def audit(admin: dict | None, action: str, target_type: str, target_id, details: dict | None = None) -> None:
    firestore.client().collection("admin_audit").add(
        {
            "admin_id": int((admin or {}).get("admin_id") or 0),
            "admin_username": _admin_name(admin),
            "action": action,
            "target_type": target_type,
            "target_id": str(target_id),
            "details": details or {},
            "created_at": _now(),
        }
    )


def is_publicly_visible(row: dict | None) -> bool:
    if not isinstance(row, dict):
        return False
    status = _text(row.get("moderation_status")).lower()
    if status in {"hidden", "deleted"}:
        return False
    if row.get("deleted_at"):
        return False
    return True


def _reason(raw: str) -> str:
    text = _text(raw)
    if text in DELETE_REASONS:
        return text
    return text or "Other"


def _notify_dealer(vendor_id: int, template: str, values: dict) -> None:
    try:
        from official_messages import send_template_to_dealer

        send_template_to_dealer(vendor_id, template, values)
    except Exception:
        return


def product_detail(product_id: int) -> tuple[dict, int]:
    from products_write import _images_of, _product, _text as ptext
    from price_lot import stock_date_of

    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    vendor = {}
    vendor_id = int(product.get("vendor_id") or 0)
    if vendor_id:
        snap = firestore.client().collection("vendors").document(str(vendor_id)).get()
        vendor = snap.to_dict() or {} if snap.exists else {}
    images = _images_of(product)
    return {
        "success": True,
        "data": {
            "id": int(product.get("id") or product_id),
            "vendor_id": vendor_id,
            "vendor_name": vendor.get("shop_name") or vendor.get("username") or "Vendor",
            "product_name": ptext(product.get("product_name")),
            "description": ptext(product.get("description")),
            "category": product.get("category"),
            "brand": product.get("brand"),
            "processor": product.get("processor"),
            "generation": product.get("generation"),
            "ram": product.get("ram"),
            "ssd": product.get("ssd"),
            "condition": product.get("condition"),
            "stock": int(product.get("stock") or 0),
            "min_order": int(product.get("min_order") or 0),
            "original_price": _text(product.get("original_price")),
            "price": _text(product.get("price")),
            "price_type": product.get("price_type") or "unit",
            "status": int(product.get("status") or 0),
            "moderation_status": _text(product.get("moderation_status")) or ("active" if int(product.get("status") or 0) == 1 else "hidden"),
            "images": images,
            "front_image": product.get("front_image"),
            "has_stock_sheet": bool(product.get("has_stock_sheet")),
            "stock_date": stock_date_of(product),
            "created_at": product.get("created_at"),
            "updated_at": product.get("updated_at"),
            "youtube_video": product.get("youtube_video"),
        },
    }, 200


def hide_product(product_id: int, admin: dict | None, notify: bool = False, reason: str = "") -> tuple[dict, int]:
    from products_write import _product

    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    previous = int(product.get("status") or 0)
    product["_ref"].update(
        {
            "status": 0,
            "previous_status": previous,
            "moderation_status": "hidden",
            "hidden_at": _now(),
            "hidden_by": _admin_name(admin),
            "hide_reason": _reason(reason) if reason else "",
            "updated_at": _now(),
        }
    )
    audit(admin, "hide", "product", product_id, {"reason": reason, "previous_status": previous})
    if notify:
        _notify_dealer(
            int(product.get("vendor_id") or 0),
            "listing_removed",
            {
                "dealerName": _dealer_name(product),
                "productName": _text(product.get("product_name")) or f"Listing #{product_id}",
                "reason": _reason(reason) or "Hidden by moderation",
            },
        )
    return {"success": True, "message": "Listing hidden from the marketplace."}, 200


def restore_product(product_id: int, admin: dict | None, notify: bool = False) -> tuple[dict, int]:
    from products_write import _product

    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    status = int(product.get("previous_status") or 1) or 1
    product["_ref"].update(
        {
            "status": status,
            "moderation_status": "active" if status == 1 else "hidden",
            "deleted_at": None,
            "deleted_by": None,
            "delete_reason": None,
            "hidden_at": None,
            "restored_at": _now(),
            "restored_by": _admin_name(admin),
            "updated_at": _now(),
        }
    )
    audit(admin, "restore", "product", product_id, {"status": status})
    if notify:
        _notify_dealer(
            int(product.get("vendor_id") or 0),
            "listing_updated",
            {
                "dealerName": _dealer_name(product),
                "productName": _text(product.get("product_name")) or f"Listing #{product_id}",
                "changes": "Listing restored by moderation",
            },
        )
    return {"success": True, "message": "Listing restored."}, 200


def soft_delete_product(product_id: int, admin: dict | None, reason: str = "", notify: bool = False) -> tuple[dict, int]:
    from products_write import _product

    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    previous = int(product.get("status") or 0)
    name = _text(product.get("product_name")) or f"Product #{product_id}"
    product["_ref"].update(
        {
            "status": 0,
            "previous_status": previous,
            "moderation_status": "deleted",
            "deleted_at": _now(),
            "deleted_by": _admin_name(admin),
            "delete_reason": _reason(reason),
            "updated_at": _now(),
        }
    )
    audit(admin, "soft_delete", "product", product_id, {"reason": _reason(reason), "name": name})
    if notify:
        _notify_dealer(
            int(product.get("vendor_id") or 0),
            "listing_removed",
            {
                "dealerName": _dealer_name(product),
                "productName": name,
                "reason": _reason(reason),
            },
        )
    return {"success": True, "message": f"Listing #{product_id} was removed from the marketplace."}, 200


def permanent_delete_product(product_id: int, admin: dict | None, confirm: str = "") -> tuple[dict, int]:
    from products_write import _delete_sheet_blob, _delete_stored_image, _images_of, _product

    if _text(confirm).upper() != "DELETE":
        return {"success": False, "message": "Type DELETE to permanently remove this listing."}, 422
    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    name = _text(product.get("product_name")) or f"Product #{product_id}"
    vendor_id = int(product.get("vendor_id") or 0)
    for image in _images_of(product):
        _delete_stored_image(image)
    _delete_stored_image(_text(product.get("front_image")))
    _delete_sheet_blob(product_id)
    product["_ref"].delete()
    try:
        from shorts import unlink_product_shorts

        unlink_product_shorts(product_id)
    except Exception:
        pass
    audit(admin, "permanent_delete", "product", product_id, {"name": name, "vendor_id": vendor_id})
    return {"success": True, "message": f'Listing "{name}" was permanently deleted.'}, 200


def admin_update_product(req, product_id: int, admin: dict | None, notify: bool = False) -> tuple[dict, int]:
    from products_write import _field, _product, update_product

    product = _product(product_id)
    if product is None:
        return {"success": False, "message": "Product not found"}, 404
    before = {
        "product_name": product.get("product_name"),
        "description": product.get("description"),
        "category": product.get("category"),
        "brand": product.get("brand"),
        "processor": product.get("processor"),
        "generation": product.get("generation"),
        "ram": product.get("ram"),
        "ssd": product.get("ssd"),
        "condition": product.get("condition"),
        "stock": product.get("stock"),
        "min_order": product.get("min_order"),
        "original_price": product.get("original_price"),
        "price": product.get("price"),
        "price_type": product.get("price_type"),
        "status": product.get("status"),
    }
    payload, status = update_product(req, product_id, vendor_id=int(product.get("vendor_id") or 0), as_admin=True)
    if status >= 400 or not payload.get("status"):
        return {"success": False, "message": payload.get("message") or "Could not update listing"}, status
    after_product = _product(product_id) or {}
    changes = []
    for key, old in before.items():
        new = after_product.get(key)
        if _text(old) != _text(new):
            changes.append(f"{key}: {_text(old) or '—'} → {_text(new) or '—'}")
    after_product["_ref"].update(
        {
            "updated_at": _now(),
            "updated_by_admin": _admin_name(admin),
            "brand": _field(req, "brand") or after_product.get("brand"),
        }
    )
    audit(admin, "update", "product", product_id, {"changes": changes})
    if notify:
        _notify_dealer(
            int(product.get("vendor_id") or 0),
            "listing_updated",
            {
                "dealerName": _dealer_name(product),
                "productName": _text(after_product.get("product_name") or product.get("product_name")),
                "changes": "; ".join(changes) or "Listing details were reviewed",
            },
        )
    return {
        "success": True,
        "message": "Listing updated.",
        "data": {"id": product_id, "changes": changes},
    }, 200


def _vendor_name(vendor_id: int) -> str:
    if vendor_id <= 0:
        return "Dealer"
    snap = firestore.client().collection("vendors").document(str(vendor_id)).get()
    vendor = snap.to_dict() or {} if snap.exists else {}
    return _text(vendor.get("shop_name") or vendor.get("username")) or "Dealer"


def _dealer_name(product: dict) -> str:
    return _vendor_name(int(product.get("vendor_id") or 0))


def _requirement(requirement_id: int):
    doc = firestore.client().collection("requirements").document(str(requirement_id)).get()
    if not doc.exists:
        return None
    row = doc.to_dict() or {}
    row["_ref"] = doc.reference
    return row


def hide_requirement(requirement_id: int, admin: dict | None, notify: bool = False, reason: str = "") -> tuple[dict, int]:
    row = _requirement(requirement_id)
    if row is None:
        return {"success": False, "message": "Requirement not found"}, 404
    row["_ref"].update({"status": "hidden", "moderation_status": "hidden", "updated_at": _now(), "hide_reason": _reason(reason) if reason else ""})
    audit(admin, "hide", "requirement", requirement_id, {"reason": reason})
    if notify:
        _notify_dealer(int(row.get("vendor_id") or 0), "listing_removed", {"dealerName": _vendor_name(int(row.get("vendor_id") or 0)), "productName": _text(row.get("title")), "reason": _reason(reason) or "Hidden by moderation"})
    return {"success": True, "message": "Requirement hidden."}, 200


def restore_requirement(requirement_id: int, admin: dict | None, notify: bool = False) -> tuple[dict, int]:
    row = _requirement(requirement_id)
    if row is None:
        return {"success": False, "message": "Requirement not found"}, 404
    row["_ref"].update({"status": "active", "moderation_status": "active", "deleted_at": None, "updated_at": _now()})
    audit(admin, "restore", "requirement", requirement_id, {})
    if notify:
        _notify_dealer(
            int(row.get("vendor_id") or 0),
            "listing_updated",
            {
                "dealerName": _vendor_name(int(row.get("vendor_id") or 0)),
                "productName": _text(row.get("title")) or f"Requirement #{requirement_id}",
                "changes": "Requirement restored by moderation",
            },
        )
    return {"success": True, "message": "Requirement restored."}, 200


def soft_delete_requirement(requirement_id: int, admin: dict | None, reason: str = "", notify: bool = False) -> tuple[dict, int]:
    row = _requirement(requirement_id)
    if row is None:
        return {"success": False, "message": "Requirement not found"}, 404
    row["_ref"].update(
        {
            "status": "deleted",
            "moderation_status": "deleted",
            "deleted_at": _now(),
            "deleted_by": _admin_name(admin),
            "delete_reason": _reason(reason),
            "updated_at": _now(),
        }
    )
    audit(admin, "soft_delete", "requirement", requirement_id, {"reason": _reason(reason)})
    if notify:
        _notify_dealer(int(row.get("vendor_id") or 0), "listing_removed", {"dealerName": _vendor_name(int(row.get("vendor_id") or 0)), "productName": _text(row.get("title")), "reason": _reason(reason)})
    return {"success": True, "message": "Requirement removed."}, 200


def permanent_delete_requirement(requirement_id: int, admin: dict | None, confirm: str = "") -> tuple[dict, int]:
    if _text(confirm).upper() != "DELETE":
        return {"success": False, "message": "Type DELETE to permanently remove this requirement."}, 422
    row = _requirement(requirement_id)
    if row is None:
        return {"success": False, "message": "Requirement not found"}, 404
    row["_ref"].delete()
    audit(admin, "permanent_delete", "requirement", requirement_id, {})
    return {"success": True, "message": "Requirement permanently deleted."}, 200


def admin_requirements_list(filter_name: str = "all") -> dict:
    wanted = _text(filter_name).lower() or "all"
    rows = []
    vendors = {doc.id: doc.to_dict() or {} for doc in firestore.client().collection("vendors").stream()}
    for doc in firestore.client().collection("requirements").stream():
        row = doc.to_dict() or {}
        status = _text(row.get("status")) or "active"
        if wanted != "all" and status != wanted:
            continue
        vendor = vendors.get(str(row.get("vendor_id"))) or {}
        rows.append(
            {
                "id": int(row.get("id") or 0),
                "vendor_id": int(row.get("vendor_id") or 0),
                "vendor_name": vendor.get("shop_name") or vendor.get("username") or "Vendor",
                "title": _text(row.get("title")),
                "category": row.get("category"),
                "quantity": row.get("quantity"),
                "status": status,
                "created_at": row.get("created_at"),
            }
        )
    rows.sort(key=lambda item: item["id"], reverse=True)
    return {"success": True, "data": rows}


def _short(short_id: str):
    client = firestore.client()
    doc = client.collection("shorts").document(str(short_id)).get()
    if doc.exists:
        row = doc.to_dict() or {}
        row["_ref"] = doc.reference
        return row
    if str(short_id).isdigit():
        for item in client.collection("shorts").where("id", "==", int(short_id)).limit(1).stream():
            row = item.to_dict() or {}
            row["_ref"] = item.reference
            return row
    return None


def admin_shorts() -> dict:
    rows = []
    vendors = {doc.id: doc.to_dict() or {} for doc in firestore.client().collection("vendors").stream()}
    for doc in firestore.client().collection("shorts").stream():
        row = doc.to_dict() or {}
        vendor = vendors.get(str(row.get("vendor_id"))) or {}
        rows.append(
            {
                "id": str(row.get("id") or doc.id),
                "vendor_id": int(row.get("vendor_id") or 0),
                "vendor_name": vendor.get("shop_name") or "Vendor",
                "caption": _text(row.get("caption")),
                "product_name": _text(row.get("product_name")),
                "product_id": row.get("product_id"),
                "url": _text(row.get("url")),
                "status": _text(row.get("moderation_status")) or "active",
            }
        )
    rows.sort(key=lambda item: str(item["id"]), reverse=True)
    return {"success": True, "data": rows}


def hide_short(short_id: str, admin: dict | None, notify: bool = False, reason: str = "") -> tuple[dict, int]:
    row = _short(short_id)
    if row is None:
        return {"success": False, "message": "Short not found"}, 404
    row["_ref"].update({"moderation_status": "hidden", "hidden_at": _now(), "hide_reason": _reason(reason) if reason else ""})
    audit(admin, "hide", "short", short_id, {"reason": reason})
    if notify:
        _notify_dealer(int(row.get("vendor_id") or 0), "listing_removed", {"dealerName": _vendor_name(int(row.get("vendor_id") or 0)), "productName": _text(row.get("caption") or row.get("product_name") or "Short"), "reason": _reason(reason) or "Hidden by moderation"})
    return {"success": True, "message": "Short hidden."}, 200


def restore_short(short_id: str, admin: dict | None, notify: bool = False) -> tuple[dict, int]:
    row = _short(short_id)
    if row is None:
        return {"success": False, "message": "Short not found"}, 404
    row["_ref"].update({"moderation_status": "active", "deleted_at": None})
    audit(admin, "restore", "short", short_id, {})
    if notify:
        _notify_dealer(
            int(row.get("vendor_id") or 0),
            "listing_updated",
            {
                "dealerName": _vendor_name(int(row.get("vendor_id") or 0)),
                "productName": _text(row.get("caption") or row.get("product_name") or "Short"),
                "changes": "Short restored by moderation",
            },
        )
    return {"success": True, "message": "Short restored."}, 200


def soft_delete_short(short_id: str, admin: dict | None, reason: str = "", notify: bool = False) -> tuple[dict, int]:
    row = _short(short_id)
    if row is None:
        return {"success": False, "message": "Short not found"}, 404
    row["_ref"].update({"moderation_status": "deleted", "deleted_at": _now(), "deleted_by": _admin_name(admin), "delete_reason": _reason(reason)})
    audit(admin, "soft_delete", "short", short_id, {"reason": _reason(reason)})
    if notify:
        _notify_dealer(int(row.get("vendor_id") or 0), "listing_removed", {"dealerName": _vendor_name(int(row.get("vendor_id") or 0)), "productName": _text(row.get("caption") or "Short"), "reason": _reason(reason)})
    return {"success": True, "message": "Short removed."}, 200


def permanent_delete_short(short_id: str, admin: dict | None, confirm: str = "") -> tuple[dict, int]:
    if _text(confirm).upper() != "DELETE":
        return {"success": False, "message": "Type DELETE to permanently remove this short."}, 422
    row = _short(short_id)
    if row is None:
        return {"success": False, "message": "Short not found"}, 404
    row["_ref"].delete()
    audit(admin, "permanent_delete", "short", short_id, {})
    return {"success": True, "message": "Short permanently deleted."}, 200
