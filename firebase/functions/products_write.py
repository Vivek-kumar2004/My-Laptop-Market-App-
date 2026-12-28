from __future__ import annotations

import json
import re
import secrets
import time
import zipfile
import xml.etree.ElementTree as ET
from datetime import datetime
from io import BytesIO
from zoneinfo import ZoneInfo

from firebase_admin import firestore
from google.cloud import storage

BUCKET = "mylaptopmarket-app-media"
MEDIA_BASE = "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products"
VENDOR_MEDIA_BASE = "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/vendors"
OFFICIAL_MEDIA_BASE = "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/official"
CATEGORIES = ["Laptops", "Desktop", "TFT/Screen", "Server", "Storage", "Accessories", "Graphics Card"]
IMAGE_TYPES = {
    "image/jpeg": "jpg",
    "image/jpg": "jpg",
    "image/png": "png",
    "image/gif": "gif",
    "image/webp": "webp",
    "image/heic": "heic",
    "image/heif": "heif",
}
MAX_BYTES = 8 * 1024 * 1024
MAX_VIDEO_BYTES = 100 * 1024 * 1024
MAX_TITLE_WORDS = 50
VIDEO_TYPES = {
    "video/mp4": "mp4",
    "video/quicktime": "mov",
    "video/webm": "webm",
    "video/3gpp": "3gp",
}
MAX_ROWS = 400
MAX_COLS = 12
IMAGE_REQUIRED_MESSAGE = "Please upload at least one product image to continue."


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _field(req, name: str) -> str:
    if req.form and name in req.form:
        return _text(req.form.get(name))
    body = req.get_json(silent=True) or {}
    if name in body:
        return _text(body.get(name))
    return _text(req.args.get(name))


def _has_field(req, name: str) -> bool:
    if req.form is not None and name in req.form:
        return True
    body = req.get_json(silent=True) or {}
    if name in body:
        return True
    args = getattr(req, "args", None)
    return bool(args is not None and name in args)


def youtube_video_for_update(req, existing):
    if not _has_field(req, "youtube_video"):
        return existing or None
    return _field(req, "youtube_video") or None


def _bucket():
    return storage.Client().bucket(BUCKET)


def _file_name(value: str) -> str:
    return _text(value).split("?")[0].rstrip("/").split("/")[-1]


def _vendor(vendor_id: int):
    doc = firestore.client().collection("vendors").document(str(vendor_id)).get()
    if not doc.exists:
        return None
    return doc.to_dict() or {}


def _product(product_id: int):
    client = firestore.client()
    doc = client.collection("products").document(str(product_id)).get()
    if doc.exists:
        data = doc.to_dict() or {}
        data["_ref"] = doc.reference
        return data
    for snap in client.collection("products").where("id", "==", int(product_id)).limit(1).stream():
        data = snap.to_dict() or {}
        data["_ref"] = snap.reference
        return data
    for snap in client.collection("products").where("id", "==", str(product_id)).limit(1).stream():
        data = snap.to_dict() or {}
        data["_ref"] = snap.reference
        return data
    return None


def listing_id_for_save(existing_id, created_id):
    return existing_id if existing_id else created_id


def remember_listing_request(store: dict, vendor_id: int, request_key: str, create):
    key = _text(request_key)
    if not key:
        return create()
    slot = f"{int(vendor_id)}:{key}"
    if slot in store:
        return store[slot]
    product_id = create()
    store[slot] = product_id
    return product_id


def _request_key(req) -> str:
    header = ""
    headers = getattr(req, "headers", None)
    if headers is not None:
        header = _text(headers.get("Idempotency-Key") or headers.get("X-Client-Request-Id"))
    return _field(req, "client_request_id") or header


def _listing_request_ref(vendor_id: int, request_key: str):
    safe = re.sub(r"[^A-Za-z0-9._-]", "", request_key)[:80]
    return firestore.client().collection("listing_requests").document(f"{int(vendor_id)}_{safe}")


def _claimed_listing_id(vendor_id: int, request_key: str):
    if not request_key:
        return None
    snap = _listing_request_ref(vendor_id, request_key).get()
    if not snap.exists:
        return None
    data = snap.to_dict() or {}
    product_id = data.get("product_id")
    return int(product_id) if str(product_id or "").isdigit() else None


def _claim_listing_request(vendor_id: int, request_key: str):
    if not request_key:
        return None
    ref = _listing_request_ref(vendor_id, request_key)
    existing = _claimed_listing_id(vendor_id, request_key)
    if existing:
        return existing
    try:
        ref.create({"vendor_id": int(vendor_id), "request_key": request_key, "status": "pending"})
        return None
    except Exception:
        for _ in range(8):
            existing = _claimed_listing_id(vendor_id, request_key)
            if existing:
                return existing
            time.sleep(0.25)
        existing = _claimed_listing_id(vendor_id, request_key)
        return existing if existing else "busy"


def _release_listing_request(vendor_id: int, request_key: str) -> None:
    if not request_key:
        return
    ref = _listing_request_ref(vendor_id, request_key)
    snap = ref.get()
    if snap.exists and not (snap.to_dict() or {}).get("product_id"):
        ref.delete()


def _store_listing_request(vendor_id: int, request_key: str, product_id: int) -> None:
    if not request_key:
        return
    _listing_request_ref(vendor_id, request_key).set(
        {
            "vendor_id": int(vendor_id),
            "request_key": request_key,
            "product_id": int(product_id),
            "status": "saved",
        },
        merge=True,
    )


def _next_product_id() -> int:
    client = firestore.client()
    ref = client.collection("settings").document("counters")
    transaction = client.transaction()

    @firestore.transactional
    def allocate(transaction):
        snap = ref.get(transaction=transaction)
        current = int((snap.to_dict() or {}).get("products") or 0)
        if current <= 0:
            for doc in client.collection("products").stream():
                current = max(current, int((doc.to_dict() or {}).get("id") or 0))
        nxt = current + 1
        transaction.set(ref, {"products": nxt}, merge=True)
        return nxt

    return allocate(transaction)


def _images_of(product: dict) -> list[str]:
    raw = product.get("images")
    if isinstance(raw, list):
        return [item for item in raw if isinstance(item, str) and item]
    if isinstance(raw, str) and raw:
        try:
            decoded = json.loads(raw)
        except json.JSONDecodeError:
            decoded = None
        if isinstance(decoded, list):
            return [item for item in decoded if isinstance(item, str) and item]
        return [raw]
    return []


def _save_image(upload, folder: str = "products") -> tuple[str | None, str | None]:
    data = upload.read()
    if len(data) > MAX_BYTES:
        return None, "Each photo must be 8 MB or smaller after compression."
    content_type = (upload.mimetype or "").split(";")[0].lower()
    ext = IMAGE_TYPES.get(content_type)
    if ext is None:
        guessed = _file_name(upload.filename or "").rsplit(".", 1)[-1].lower()
        if guessed == "jpeg":
            guessed = "jpg"
        if guessed not in {"jpg", "png", "gif", "webp", "heic", "heif"}:
            return None, "Upload a jpeg, png, gif, or webp photo."
        ext = guessed
        content_type = {
            "jpg": "image/jpeg",
            "png": "image/png",
            "gif": "image/gif",
            "webp": "image/webp",
        }.get(ext, "application/octet-stream")
    if folder == "products":
        from watermark import apply_watermark

        data, marked_type = apply_watermark(data, ext)
        if marked_type:
            content_type = marked_type
    name = f"{int(time.time())}_{secrets.token_hex(8)}.{ext}"
    blob = _bucket().blob(f"{folder}/{name}")
    blob.upload_from_string(data, content_type=content_type)
    if folder == "products":
        base = MEDIA_BASE
    elif folder == "official":
        base = OFFICIAL_MEDIA_BASE
    else:
        base = VENDOR_MEDIA_BASE
    return f"{base}/{name}", None


def _save_video(upload, folder: str = "products") -> tuple[str | None, str | None]:
    data = upload.read()
    if len(data) > MAX_VIDEO_BYTES:
        return None, "This video exceeds the 100 MB limit. Please select a smaller video."
    content_type = (upload.mimetype or "").split(";")[0].lower()
    ext = VIDEO_TYPES.get(content_type)
    if ext is None:
        guessed = _file_name(upload.filename or "").rsplit(".", 1)[-1].lower()
        if guessed == "qt":
            guessed = "mov"
        if guessed not in VIDEO_TYPES.values():
            return None, "Choose an mp4, mov, or webm video from your gallery."
        ext = guessed
        content_type = {value: key for key, value in VIDEO_TYPES.items()}.get(ext, "video/mp4")
    name = f"{int(time.time())}_{secrets.token_hex(8)}.{ext}"
    blob = _bucket().blob(f"{folder}/{name}")
    blob.upload_from_string(data, content_type=content_type)
    base = MEDIA_BASE if folder == "products" else VENDOR_MEDIA_BASE
    return f"{base}/{name}", None


def upload_short(req, product_id: int) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to add a short"}, 422
    product = _product(product_id)
    if product is None or int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404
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
    old = _text(product.get("youtube_video"))
    if old and old != url:
        _delete_stored_image(old)
    product["_ref"].update({"youtube_video": url})
    return {"status": True, "message": "Short uploaded", "data": {"id": product_id, "url": url}}, 200


def delete_short(req, product_id: int) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to remove a short"}, 422
    product = _product(product_id)
    if product is None or int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404
    old = _text(product.get("youtube_video"))
    if not old:
        return {"status": False, "message": "This listing has no short"}, 404
    _delete_stored_image(old)
    product["_ref"].update({"youtube_video": None})
    return {"status": True, "message": "Short removed"}, 200


def product_image_count(images, front, sheet=False, video="") -> int:
    count = len([item for item in (images or []) if item])
    if _text(front):
        count += 1
    return count


def listing_requires_images(status, images, front, sheet=False, video="") -> bool:
    try:
        status_value = int(status)
    except (TypeError, ValueError):
        status_value = 1
    if status_value != 1:
        return False
    return product_image_count(images, front, sheet=sheet, video=video) < 1


def _front_upload_present(req) -> bool:
    upload = req.files.get("front_image") if getattr(req, "files", None) else None
    return upload is not None and bool(getattr(upload, "filename", ""))


def _uploads(req) -> list:
    files = req.files.getlist("images[]")
    if not files:
        files = req.files.getlist("images")
    return [item for item in files if item and item.filename]


def stored_front_url(req) -> str:
    url = _field(req, "front_image_url")
    if url.startswith(MEDIA_BASE + "/"):
        return url
    return ""


def stored_image_urls(req) -> list[str]:
    raw = _field(req, "image_urls")
    if not raw:
        return []
    values = []
    try:
        decoded = json.loads(raw)
        if isinstance(decoded, list):
            values = decoded
    except json.JSONDecodeError:
        values = [part.strip() for part in raw.split(",")]
    allowed = (MEDIA_BASE + "/",)
    urls = []
    for item in values:
        url = _text(item)
        if url.startswith(allowed) and url not in urls:
            urls.append(url)
    return urls


def upload_product_image(req) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to upload photos"}, 422
    if _vendor(int(vendor_raw)) is None:
        return {"status": False, "message": "Vendor not found"}, 404
    upload = None
    if req.files:
        upload = req.files.get("image") or req.files.get("images[]") or req.files.get("front_image")
    if upload is None or not getattr(upload, "filename", ""):
        return {"status": False, "message": IMAGE_REQUIRED_MESSAGE}, 422
    url, error = _save_image(upload)
    if error:
        return {"status": False, "message": error}, 422
    return {"status": True, "data": {"url": url}}, 200


def _store_front(req, current: str = "") -> tuple[str, str | None]:
    upload = req.files.get("front_image") if req.files else None
    if upload is not None and getattr(upload, "filename", ""):
        url, error = _save_image(upload)
        if error:
            return current, error
        if current and current != url:
            _delete_stored_image(current)
        return url, None
    pending = stored_front_url(req)
    if pending:
        return pending, None
    if _field(req, "remove_front_image") in {"1", "true", "on"}:
        if current:
            _delete_stored_image(current)
        return "", None
    return current, None


def _delete_stored_image(value: str) -> None:
    folder = ""
    if "/api/media/products/" in value:
        folder = "products"
    elif "/api/media/vendors/" in value:
        folder = "vendors"
    if not folder:
        return
    name = _file_name(value)
    if not name or "/" in name or ".." in name:
        return
    blob = _bucket().blob(f"{folder}/{name}")
    if blob.exists():
        blob.delete()


def parse_byte_range(header: str, size: int) -> tuple[int, int] | None | str:
    text = (header or "").strip()
    if not text:
        return None
    if not text.startswith("bytes=") or size <= 0:
        return "invalid"
    spec = text[6:].strip()
    if "," in spec:
        spec = spec.split(",", 1)[0].strip()
    start_text, _, end_text = spec.partition("-")
    try:
        if start_text == "" and end_text == "":
            return "invalid"
        if start_text == "":
            suffix = int(end_text)
            if suffix <= 0:
                return "invalid"
            start = max(0, size - suffix)
            end = size - 1
        else:
            start = int(start_text)
            end = int(end_text) if end_text else size - 1
    except ValueError:
        return "invalid"
    if start < 0 or start >= size or end < start:
        return "invalid"
    return start, min(end, size - 1)


def normalize_price_type(value) -> str | None:
    text = _text(value).lower().replace(" ", "_")
    if text in {"lot", "total", "total_lot", "lot_price"}:
        return "lot"
    if text in {"unit", "per_unit", "unit_price"}:
        return "unit"
    return None


def read_stored_image(folder: str, name: str, req=None):
    from flask import Response, request

    incoming = req or request
    if folder not in {"products", "vendors", "official"} or not re.fullmatch(r"[A-Za-z0-9._-]+", name):
        return Response("Not found", status=404)
    blob = _bucket().blob(f"{folder}/{name}")
    if not blob.exists():
        return Response("Not found", status=404)
    blob.reload()
    mime = blob.content_type or "application/octet-stream"
    size = int(blob.size or 0)
    headers = {
        "Cache-Control": "public, max-age=86400",
        "Access-Control-Allow-Origin": "*",
        "Accept-Ranges": "bytes",
        "Content-Length": str(size),
    }
    if incoming.method == "HEAD":
        response = Response(status=200, mimetype=mime)
        response.headers.extend(headers)
        return response
    parsed = parse_byte_range(incoming.headers.get("Range") or "", size)
    if parsed == "invalid":
        response = Response(status=416, mimetype=mime)
        response.headers.extend(headers)
        response.headers["Content-Range"] = f"bytes */{size}"
        return response
    if isinstance(parsed, tuple):
        start, end = parsed
        chunk = blob.download_as_bytes(start=start, end=end)
        response = Response(chunk, status=206, mimetype=mime)
        response.headers.extend(headers)
        response.headers["Content-Length"] = str(len(chunk))
        response.headers["Content-Range"] = f"bytes {start}-{end}/{size}"
        return response
    data = blob.download_as_bytes()
    response = Response(data, status=200, mimetype=mime)
    response.headers.extend(headers)
    response.headers["Content-Length"] = str(len(data))
    return response


def read_product_image(name: str, req=None):
    return read_stored_image("products", name, req)


def _prices(req) -> tuple[str, str, str]:
    from price_lot import money_text

    selling, selling_error = money_text(_field(req, "price"))
    if selling_error or selling == "":
        return "", "", selling_error or "Enter the selling price."
    original, original_error = money_text(_field(req, "original_price"))
    if original_error:
        return "", "", original_error
    if original and float(original) <= float(selling):
        return "", "", "Original price must be higher than the selling price."
    return selling, original, ""


def title_word_count(name: str) -> int:
    return len([word for word in name.split() if word.strip()])


def title_problem(name: str, previous: str = "") -> str:
    if name == "":
        return "Check product name, category, description, price and stock."
    return ""


WORKER_URL = "https://api-cpdjr5brxa-el.a.run.app/api/internal/listing-notifications"
WORKER_SA = "260494254228-compute@developer.gserviceaccount.com"


def queue_product_notification(vendor_id: int, product_name: str, product_id: int, status: int) -> None:
    firestore.client().collection("listing_notification_jobs").document(str(product_id)).set(
        {
            "vendor_id": int(vendor_id),
            "product_name": product_name,
            "product_id": int(product_id),
            "status": int(status),
            "state": "queued",
            "updated_at": time.time(),
        }
    )


def enqueue_listing_notification_worker() -> None:
    from google.cloud import tasks_v2

    client = tasks_v2.CloudTasksClient()
    parent = client.queue_path("mylaptopmarket-app", "asia-south1", "mlm-listing-notifications")
    client.create_task(
        parent=parent,
        task={
            "http_request": {
                "http_method": tasks_v2.HttpMethod.POST,
                "url": WORKER_URL,
                "oidc_token": {
                    "service_account_email": WORKER_SA,
                    "audience": WORKER_URL,
                },
            }
        },
    )


def claim_listing_notification_job(store: dict, product_id) -> bool:
    row = store.get(str(product_id))
    if not row or row.get("state") != "queued":
        return False
    row["state"] = "sending"
    return True


def _claim_queued_job(product_id: int) -> dict | None:
    ref = firestore.client().collection("listing_notification_jobs").document(str(product_id))

    @firestore.transactional
    def claim(transaction):
        snap = ref.get(transaction=transaction)
        if not snap.exists:
            return None
        row = snap.to_dict() or {}
        if row.get("state") != "queued":
            return None
        transaction.set(ref, {"state": "sending", "updated_at": time.time()}, merge=True)
        return row

    return claim(firestore.client().transaction())


def deliver_listing_notification(vendor_id: int, product_name: str, product_id: int, status: int) -> None:
    job = firestore.client().collection("listing_notification_jobs").document(str(product_id))
    try:
        if int(status) == 1:
            from notification_engine import notify_new_lot

            snap = firestore.client().collection("products").document(str(product_id)).get()
            product = snap.to_dict() or {
                "id": product_id,
                "vendor_id": vendor_id,
                "product_name": product_name,
                "status": status,
            }
            notify_new_lot(product)
        job.set({"state": "sent", "updated_at": time.time()}, merge=True)
    except Exception:
        job.set({"state": "queued", "updated_at": time.time()}, merge=True)


def _requeue_stale_notification_jobs(now: float | None = None) -> None:
    cutoff = (now or time.time()) - 180
    for doc in firestore.client().collection("listing_notification_jobs").where("state", "==", "sending").limit(20).stream():
        row = doc.to_dict() or {}
        updated = float(row.get("updated_at") or 0)
        if updated and updated > cutoff:
            continue
        doc.reference.set({"state": "queued", "updated_at": time.time()}, merge=True)


def process_listing_notification_jobs(limit: int = 8) -> dict:
    sent = 0
    _requeue_stale_notification_jobs()
    for doc in firestore.client().collection("listing_notification_jobs").where("state", "==", "queued").limit(limit).stream():
        claimed = _claim_queued_job(int((doc.to_dict() or {}).get("product_id") or doc.id or 0))
        if not claimed:
            continue
        deliver_listing_notification(
            int(claimed.get("vendor_id") or 0),
            str(claimed.get("product_name") or ""),
            int(claimed.get("product_id") or 0),
            int(claimed.get("status") or 0),
        )
        sent += 1
    return {"status": True, "sent": sent}


def listing_by_request(vendor_id: int, request_key: str) -> tuple[dict, int]:
    product_id = _claimed_listing_id(vendor_id, request_key)
    if not product_id:
        return {"status": False, "message": "Listing not found"}, 404
    return {"status": True, "message": "Product added successfully", "data": {"id": product_id}}, 200


def add_product(req, vendor_id: int | None = None) -> tuple[dict, int]:
    vendor_raw = str(vendor_id) if vendor_id else _field(req, "vendor_id")
    name = _field(req, "product_name")
    category = _field(req, "category")
    description = _field(req, "description")
    price = _field(req, "price")
    stock = _field(req, "stock")
    title_error = title_problem(name)
    if title_error and name != "":
        return {"status": False, "message": title_error}, 422
    if not vendor_raw.isdigit() or name == "" or category == "" or description == "" or price == "" or stock == "":
        return {"status": False, "message": "Check product name, category, description, price and stock."}, 422
    selling, original, price_error = _prices(req)
    if price_error:
        return {"status": False, "message": price_error}, 422
    try:
        stock_value = int(stock)
    except ValueError:
        return {"status": False, "message": "Price and stock must be numbers."}, 422
    pending_urls = stored_image_urls(req)
    pending_front = stored_front_url(req)
    if not _uploads(req) and not _front_upload_present(req) and not pending_urls and not pending_front:
        return {"status": False, "message": IMAGE_REQUIRED_MESSAGE}, 422
    vendor_id = int(vendor_raw)
    if _vendor(vendor_id) is None:
        return {"status": False, "message": "Vendor not found"}, 404

    request_key = _request_key(req)
    claimed = _claim_listing_request(vendor_id, request_key)
    if claimed == "busy":
        return {"status": False, "message": "This listing is already being saved. Wait a moment and refresh."}, 409
    if claimed:
        return {"status": True, "message": "Product added successfully", "data": {"id": claimed}}, 200

    images = list(pending_urls)
    for upload in _uploads(req):
        url, error = _save_image(upload)
        if error:
            _release_listing_request(vendor_id, request_key)
            return {"status": False, "message": error}, 422
        images.append(url)
    front, error = _store_front(req)
    if error:
        _release_listing_request(vendor_id, request_key)
        return {"status": False, "message": error}, 422

    status = _field(req, "status") or "1"
    product_id = _next_product_id()
    from price_lot import today_ist

    listed_on = today_ist()
    doc = {
        "id": product_id,
        "vendor_id": vendor_id,
        "product_name": name,
        "category": category,
        "description": description,
        "price": selling,
        "original_price": original,
        "stock_date": listed_on,
        "created_at": listed_on,
        "stock": stock_value,
        "youtube_video": _field(req, "youtube_video") or None,
        "images": images,
        "front_image": front,
        "status": int(status) if status.lstrip("-").isdigit() else 1,
        "has_stock_sheet": False,
        "ssd": _field(req, "ssd") or None,
        "condition": _field(req, "condition") or None,
        "price_type": normalize_price_type(_field(req, "price_type")),
        "processor": _field(req, "processor") or None,
        "generation": _field(req, "generation") or None,
        "ram": _field(req, "ram") or None,
        "brand": _field(req, "brand") or None,
        "min_order": int(_field(req, "min_order")) if _field(req, "min_order").isdigit() else 0,
    }
    from catalog_search import build_search_text

    doc["search_text"] = build_search_text(doc, _vendor(vendor_id) or {})
    if listing_requires_images(doc["status"], images, front):
        _release_listing_request(vendor_id, request_key)
        return {"status": False, "message": IMAGE_REQUIRED_MESSAGE}, 422
    firestore.client().collection("products").document(str(product_id)).set(doc)
    _store_listing_request(vendor_id, request_key, product_id)
    queued = False
    for _ in range(3):
        try:
            queue_product_notification(vendor_id, name, product_id, int(doc["status"]))
            queued = True
            break
        except Exception:
            time.sleep(0.05)
    if queued:
        try:
            enqueue_listing_notification_worker()
        except Exception:
            pass
    else:
        from alerts import product_posted

        product_posted(vendor_id, name, product_id, int(doc["status"]))
    return {"status": True, "message": "Product added successfully", "data": {"id": product_id}}, 200


def update_product(req, product_id: int, vendor_id: int | None = None, as_admin: bool = False) -> tuple[dict, int]:
    product = _product(product_id)
    if product is None:
        return {"status": False, "message": "Product not found"}, 404
    vendor_raw = str(vendor_id) if vendor_id else _field(req, "vendor_id")
    if as_admin:
        vendor_raw = str(int(product.get("vendor_id") or 0))
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Product not found"}, 404
    if int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404

    name = _field(req, "product_name")
    category = _field(req, "category")
    description = _field(req, "description")
    price = _field(req, "price")
    stock = _field(req, "stock")
    title_error = title_problem(name, _text(product.get("product_name")))
    if title_error and name != "":
        return {"status": False, "message": title_error}, 422
    if name == "" or category == "" or description == "" or price == "" or stock == "":
        return {"status": False, "message": "Check product name, category, description, price and stock."}, 422
    allowed = list(CATEGORIES)
    current = _text(product.get("category"))
    if current and current not in allowed:
        allowed.append(current)
    if category not in allowed:
        return {"status": False, "message": "Invalid category"}, 422
    selling, original, price_error = _prices(req)
    if price_error:
        return {"status": False, "message": price_error}, 422
    try:
        stock_value = int(stock)
    except ValueError:
        return {"status": False, "message": "Price and stock must be numbers."}, 422

    images = _images_of(product)
    removed = []
    if req.form and "existing_images" in req.form:
        by_name = {_file_name(item): item for item in images}
        ordered = []
        for item in req.form.getlist("existing_images"):
            key = _file_name(item)
            if key in by_name:
                ordered.append(by_name.pop(key))
        removed = list(by_name.values())
        images = ordered
    elif (req.form and req.form.get("images_submitted")) or "keep_images" in (req.form or {}) or (
        (req.get_json(silent=True) or {}).get("keep_images") is not None and req.is_json
    ):
        if req.form and hasattr(req.form, "getlist") and (req.form.get("images_submitted") or "keep_images" in req.form):
            raw = req.form.getlist("keep_images")
        else:
            raw = (req.get_json(silent=True) or {}).get("keep_images")
        if isinstance(raw, str):
            try:
                raw = json.loads(raw)
            except json.JSONDecodeError:
                raw = [raw] if raw else []
        keep = {_file_name(item) for item in raw or [] if isinstance(item, str)}
        removed = [item for item in images if _file_name(item) not in keep]
        images = [item for item in images if _file_name(item) in keep]

    pending_uploads = _uploads(req)
    proposed_front = _text(product.get("front_image"))
    if _front_upload_present(req):
        proposed_front = "pending-front"
    elif _field(req, "remove_front_image") in {"1", "true", "on"}:
        proposed_front = ""
    status = _field(req, "status")
    next_status = int(status) if status.lstrip("-").isdigit() else int(product.get("status") or 1)
    if listing_requires_images(next_status, images + ["pending"] * len(pending_uploads), proposed_front):
        return {"status": False, "message": IMAGE_REQUIRED_MESSAGE}, 422

    for item in removed:
        _delete_stored_image(item)
    for upload in pending_uploads:
        url, error = _save_image(upload)
        if error:
            return {"status": False, "message": error}, 422
        images.append(url)
    front, error = _store_front(req, _text(product.get("front_image")))
    if error:
        return {"status": False, "message": error}, 422
    if listing_requires_images(next_status, images, front):
        return {"status": False, "message": IMAGE_REQUIRED_MESSAGE}, 422

    product["_ref"].update(
        {
            "product_name": name,
            "category": category,
            "description": description,
            "price": selling,
            "original_price": original,
            "stock": stock_value,
            "youtube_video": youtube_video_for_update(req, product.get("youtube_video")),
            "images": images,
            "front_image": front,
            "status": int(status) if status.lstrip("-").isdigit() else int(product.get("status") or 1),
            "ssd": _field(req, "ssd") or product.get("ssd"),
            "condition": _field(req, "condition") or product.get("condition"),
            "price_type": normalize_price_type(_field(req, "price_type")) or product.get("price_type") or None,
            "processor": _field(req, "processor") or product.get("processor"),
            "generation": _field(req, "generation") or product.get("generation"),
            "ram": _field(req, "ram") or product.get("ram"),
            "brand": _field(req, "brand") or product.get("brand"),
            "min_order": int(_field(req, "min_order")) if _field(req, "min_order").isdigit() else int(product.get("min_order") or 0),
            "updated_at": __import__("datetime").datetime.utcnow().strftime("%Y-%m-%d %H:%M:%S"),
        }
    )
    from catalog_search import build_search_text

    vendor = _vendor(int(vendor_raw)) or {}
    product["_ref"].update({"search_text": build_search_text({**product, "product_name": name, "category": category, "description": description, "ssd": _field(req, "ssd") or product.get("ssd"), "condition": _field(req, "condition") or product.get("condition"), "processor": _field(req, "processor") or product.get("processor"), "generation": _field(req, "generation") or product.get("generation"), "ram": _field(req, "ram") or product.get("ram"), "brand": _field(req, "brand") or product.get("brand")}, vendor)})
    saved_id = listing_id_for_save(product_id, None)
    return {"status": True, "message": "Product updated successfully", "data": {"id": saved_id}}, 200


def delete_product(req, product_id: int) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit() or int(vendor_raw) <= 0:
        return {"status": False, "message": "vendor_id is required"}, 422
    product = _product(product_id)
    if product is None or int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404
    for item in _images_of(product):
        _delete_stored_image(item)
    _delete_stored_image(_text(product.get("front_image")))
    _delete_sheet_blob(product_id)
    product["_ref"].delete()
    try:
        from shorts import unlink_product_shorts

        unlink_product_shorts(product_id)
    except Exception:
        pass
    return {"status": True, "message": "Product deleted successfully"}, 200


def _sheet_ref(product_id: int):
    return firestore.client().collection("stock_sheets").document(str(product_id))


def _delete_sheet_blob(product_id: int) -> None:
    doc = _sheet_ref(product_id).get()
    if not doc.exists:
        return
    path = _text((doc.to_dict() or {}).get("storage_path"))
    if path:
        blob = _bucket().blob(path)
        if blob.exists():
            blob.delete()
    doc.reference.delete()


def _local(tag: str) -> str:
    return tag.split("}")[-1]


def _column_index(cell_ref: str) -> int:
    letters = re.sub(r"[^A-Z]", "", cell_ref.upper()) or "A"
    index = 0
    for char in letters:
        index = index * 26 + (ord(char) - 64)
    return max(0, index - 1)


def _parse_xlsx(data: bytes) -> dict:
    sheets = _parse_xlsx_sheets(data)
    first = sheets[0] if sheets else {"name": "Sheet 1", "headers": [], "rows": [], "truncated": False}
    return {
        "headers": first["headers"],
        "rows": first["rows"],
        "truncated": first["truncated"],
        "sheets": sheets,
    }


def _parse_xlsx_sheets(data: bytes) -> list[dict]:
    try:
        archive = zipfile.ZipFile(BytesIO(data))
    except zipfile.BadZipFile:
        return []
    names = set(archive.namelist())
    shared = []
    if "xl/sharedStrings.xml" in names:
        root = ET.fromstring(archive.read("xl/sharedStrings.xml"))
        for item in root:
            if _local(item.tag) != "si":
                continue
            parts = []
            for node in item.iter():
                if _local(node.tag) == "t" and node.text:
                    parts.append(node.text)
            shared.append("".join(parts))
    sheets = []
    for index, (title, path) in enumerate(_xlsx_sheet_index(archive), start=1):
        if path not in names:
            continue
        parsed = _limit_matrix(_xlsx_matrix(archive.read(path), shared))
        parsed["name"] = title or f"Sheet {index}"
        sheets.append(parsed)
    if not sheets and "xl/worksheets/sheet1.xml" in names:
        parsed = _limit_matrix(_xlsx_matrix(archive.read("xl/worksheets/sheet1.xml"), shared))
        parsed["name"] = "Sheet 1"
        sheets.append(parsed)
    return sheets


def _xlsx_sheet_index(archive: zipfile.ZipFile) -> list[tuple[str, str]]:
    names = set(archive.namelist())
    rels = {}
    if "xl/_rels/workbook.xml.rels" in names:
        root = ET.fromstring(archive.read("xl/_rels/workbook.xml.rels"))
        for node in root:
            if _local(node.tag) != "Relationship":
                continue
            rel_id = node.attrib.get("Id") or ""
            target = (node.attrib.get("Target") or "").lstrip("/")
            if not rel_id or not target:
                continue
            if not target.startswith("xl/"):
                target = "xl/" + target
            rels[rel_id] = target
    ordered = []
    if "xl/workbook.xml" in names:
        root = ET.fromstring(archive.read("xl/workbook.xml"))
        for node in root.iter():
            if _local(node.tag) != "sheet":
                continue
            title = node.attrib.get("name") or ""
            rel_id = ""
            for key, value in node.attrib.items():
                if key.endswith("}id") or key == "id" or key.endswith(":id"):
                    rel_id = value
                    break
            path = rels.get(rel_id) or ""
            if path:
                ordered.append((title, path))
    if ordered:
        return ordered
    fallback = []
    for name in sorted(names):
        if name.startswith("xl/worksheets/sheet") and name.endswith(".xml"):
            fallback.append((f"Sheet {len(fallback) + 1}", name))
    return fallback


def _xlsx_matrix(sheet_xml: bytes, shared: list[str]) -> list[list[str]]:
    root = ET.fromstring(sheet_xml)
    matrix = []
    for row in root.iter():
        if _local(row.tag) != "row":
            continue
        line = []
        cursor = 0
        for cell in list(row):
            if _local(cell.tag) != "c":
                continue
            col = _column_index(cell.attrib.get("r", ""))
            while cursor < col:
                line.append("")
                cursor += 1
            kind = cell.attrib.get("t", "")
            value = ""
            if kind == "s":
                raw = ""
                for child in cell:
                    if _local(child.tag) == "v" and child.text:
                        raw = child.text
                value = shared[int(raw)] if raw.isdigit() and int(raw) < len(shared) else ""
            elif kind == "inlineStr":
                value = "".join(node.text or "" for node in cell.iter() if _local(node.tag) == "t")
            else:
                for child in cell:
                    if _local(child.tag) == "v" and child.text:
                        value = child.text
            line.append(value)
            cursor += 1
        matrix.append(line)
    return matrix


def _limit_matrix(matrix: list) -> dict:
    kept = []
    for row in matrix:
        if any(_text(cell) for cell in row):
            kept.append(row)
    truncated = len(kept) > MAX_ROWS + 1
    kept = kept[: MAX_ROWS + 1]
    width = min(MAX_COLS, max((len(row) for row in kept), default=0))
    if any(len(row) > MAX_COLS for row in kept):
        truncated = True
    headers = []
    first = kept[0] if kept else []
    for index in range(width):
        label = _text(first[index] if index < len(first) else "")
        headers.append(label or f"Column {index + 1}")
    rows = []
    for row in kept[1:]:
        rows.append([_text(row[index] if index < len(row) else "") for index in range(width)])
    return {"headers": headers, "rows": rows, "truncated": truncated}


def upload_stock_sheet(req, product_id: int, vendor_id: int | None = None, as_admin: bool = False) -> tuple[dict, int]:
    product = _product(product_id)
    if product is None:
        return {"status": False, "message": "Product not found"}, 404
    vendor_raw = str(vendor_id) if vendor_id else _field(req, "vendor_id")
    if as_admin:
        vendor_raw = str(int(product.get("vendor_id") or 0))
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Product not found"}, 404
    if int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404
    upload = req.files.get("file") or req.files.get("stock_sheet")
    if upload is None or not upload.filename:
        return {"status": False, "message": "Upload an Excel file (.xlsx or .xls)"}, 422
    ext = _file_name(upload.filename).rsplit(".", 1)[-1].lower()
    if ext not in {"xlsx", "xls"}:
        return {"status": False, "message": "Upload an Excel file (.xlsx or .xls)"}, 422
    data = upload.read()
    if len(data) > MAX_BYTES:
        return {"status": False, "message": "Excel file must be 5 MB or smaller"}, 422
    if not data.startswith(b"PK"):
        return {"status": False, "message": "Save the sheet as .xlsx and upload it again."}, 422
    parsed = _parse_xlsx(data)
    stored = f"stock-sheets/{product_id}_{secrets.token_hex(12)}.xlsx"
    _delete_sheet_blob(product_id)
    _bucket().blob(stored).upload_from_string(
        data,
        content_type="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    )
    _sheet_ref(product_id).set(
        {
            "product_id": product_id,
            "storage_path": stored,
            "original_name": _file_name(upload.filename) or "stock.xlsx",
            "row_count": len(parsed["rows"]),
        }
    )
    product["_ref"].update({"has_stock_sheet": True})
    return {
        "status": True,
        "message": "Stock sheet saved",
        "data": {
            "product_id": product_id,
            "original_name": _file_name(upload.filename) or "stock.xlsx",
            "row_count": len(parsed["rows"]),
        },
    }, 200


def read_stock_sheet(product_id: int, vendor_id: int) -> tuple[dict, int]:
    if vendor_id <= 0:
        return {"status": False, "message": "Login required"}, 401
    vendor = _vendor(vendor_id)
    if vendor is None or int(vendor.get("status") or 0) != 1:
        return {"status": False, "message": "Login required"}, 401
    doc = _sheet_ref(product_id).get()
    if not doc.exists:
        return {"status": False, "message": "No stock sheet on this listing"}, 404
    meta = doc.to_dict() or {}
    blob = _bucket().blob(_text(meta.get("storage_path")))
    if not blob.exists():
        return {"status": False, "message": "Stock sheet file is missing"}, 404
    parsed = _parse_xlsx(blob.download_as_bytes())
    viewed = datetime.now(ZoneInfo("Asia/Kolkata")).strftime("%d %b %Y, %I:%M %p")
    return {
        "status": True,
        "original_name": meta.get("original_name") or "",
        "viewer_name": vendor.get("shop_name") or "Vendor",
        "viewed_at": viewed,
        "headers": parsed["headers"],
        "rows": parsed["rows"],
        "truncated": parsed["truncated"],
        "sheets": parsed.get("sheets") or [
            {
                "name": "Sheet 1",
                "headers": parsed["headers"],
                "rows": parsed["rows"],
                "truncated": parsed["truncated"],
            }
        ],
    }, 200


def delete_stock_sheet(req, product_id: int, vendor_id: int | None = None) -> tuple[dict, int]:
    vendor_raw = str(vendor_id) if vendor_id else _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Product not found"}, 404
    product = _product(product_id)
    if product is None or int(product.get("vendor_id") or 0) != int(vendor_raw):
        return {"status": False, "message": "Product not found"}, 404
    _delete_sheet_blob(product_id)
    product["_ref"].update({"has_stock_sheet": False})
    return {"status": True, "message": "Stock sheet removed"}, 200
