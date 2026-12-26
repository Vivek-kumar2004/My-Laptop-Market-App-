from __future__ import annotations

import secrets
import time

from products_write import (
    BUCKET,
    MAX_VIDEO_BYTES,
    MEDIA_BASE,
    VIDEO_TYPES,
    _bucket,
    _field,
    _text,
    _vendor,
)


def _video_ext(content_type: str, filename: str) -> tuple[str | None, str | None]:
    mime = (content_type or "").split(";")[0].strip().lower()
    ext = VIDEO_TYPES.get(mime)
    if ext:
        return ext, mime
    guessed = filename.rsplit(".", 1)[-1].lower() if "." in filename else ""
    if guessed == "qt":
        guessed = "mov"
    if guessed not in VIDEO_TYPES.values():
        return None, None
    resolved = {value: key for key, value in VIDEO_TYPES.items()}.get(guessed, "video/mp4")
    return guessed, resolved


def start_video_upload(req) -> tuple[dict, int]:
    vendor_raw = _field(req, "vendor_id")
    if not vendor_raw.isdigit():
        return {"status": False, "message": "Log in to upload a short"}, 422
    vendor_id = int(vendor_raw)
    if _vendor(vendor_id) is None:
        return {"status": False, "message": "Vendor not found"}, 404
    try:
        size = int(_field(req, "size") or "0")
    except ValueError:
        size = 0
    if size <= 0:
        return {"status": False, "message": "Choose a video from your gallery"}, 422
    if size > MAX_VIDEO_BYTES:
        return {
            "status": False,
            "message": "This video exceeds the 100 MB limit. Please select a smaller video.",
        }, 422
    ext, content_type = _video_ext(_field(req, "content_type"), _field(req, "filename"))
    if not ext or not content_type:
        return {"status": False, "message": "Choose an mp4, mov, or webm video from your gallery."}, 422
    name = f"{int(time.time())}_{secrets.token_hex(8)}.{ext}"
    blob = _bucket().blob(f"products/{name}")
    upload_url = blob.create_resumable_upload_session(
        content_type=content_type,
        size=size,
        origin=None,
    )
    return {
        "status": True,
        "data": {
            "upload_url": upload_url,
            "object_name": name,
            "content_type": content_type,
            "bucket": BUCKET,
        },
    }, 200


def stored_video_url(object_name: str) -> tuple[str | None, str | None]:
    name = _text(object_name).split("/")[-1]
    if not name or ".." in name or "/" in _text(object_name).strip("/"):
        if _text(object_name).startswith("products/"):
            name = _text(object_name).split("/")[-1]
        else:
            return None, "Choose a video from your gallery"
    blob = _bucket().blob(f"products/{name}")
    if not blob.exists():
        return None, "The video upload did not finish. Retry the upload."
    blob.reload()
    size = int(blob.size or 0)
    if size <= 0:
        blob.delete()
        return None, "The video upload did not finish. Retry the upload."
    if size > MAX_VIDEO_BYTES:
        blob.delete()
        return None, "This video exceeds the 100 MB limit. Please select a smaller video."
    content_type = (blob.content_type or "").split(";")[0].lower()
    ext = name.rsplit(".", 1)[-1].lower()
    if content_type not in VIDEO_TYPES and ext not in VIDEO_TYPES.values():
        blob.delete()
        return None, "Choose an mp4, mov, or webm video from your gallery."
    return f"{MEDIA_BASE}/{name}", None
