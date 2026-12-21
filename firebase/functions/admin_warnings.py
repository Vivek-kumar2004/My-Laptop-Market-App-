from __future__ import annotations

from datetime import datetime, timezone

from firebase_admin import firestore

CATEGORIES = [
    "Incorrect product details",
    "Misleading prices",
    "Duplicate listings",
    "Inappropriate images",
    "Spam",
    "Suspicious activity",
    "Abusive behaviour",
    "Marketplace policy violation",
    "Other",
]
LEVELS = ["Friendly Reminder", "First Warning", "Second Warning", "Final Warning"]


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def list_warnings(dealer_id: int | None = None) -> list[dict]:
    rows = []
    query = firestore.client().collection("dealer_warnings")
    stream = query.where("dealer_id", "==", int(dealer_id)).stream() if dealer_id else query.stream()
    for doc in stream:
        row = doc.to_dict() or {}
        row["id"] = doc.id
        rows.append(row)
    rows.sort(key=lambda row: _text(row.get("created_at")), reverse=True)
    return rows


def save_note(dealer_id: int, body: str, admin: dict | None) -> tuple[dict, int]:
    text = _text(body)
    if text == "":
        return {"success": False, "message": "Note is required."}, 422
    firestore.client().collection("admin_notes").add(
        {
            "dealer_id": int(dealer_id),
            "body": text,
            "admin_id": int((admin or {}).get("admin_id") or 0),
            "admin_username": _text((admin or {}).get("username")),
            "created_at": _now(),
            "private": True,
        }
    )
    from moderation import audit

    audit(admin, "note", "dealer", dealer_id, {})
    from admin_data import invalidate

    invalidate()
    return {"success": True, "message": "Private note saved."}, 200


def send_warning(body: dict, admin: dict | None) -> tuple[dict, int]:
    dealer_id = int(body.get("dealer_id") or 0)
    category = _text(body.get("category")) or "Other"
    level = _text(body.get("level")) or "Friendly Reminder"
    if category not in CATEGORIES:
        category = "Other"
    if level not in LEVELS:
        level = "Friendly Reminder"
    if dealer_id <= 0:
        return {"success": False, "message": "Select a dealer."}, 422
    listing_id = _text(body.get("listing_id"))
    instructions = _text(body.get("instructions"))
    custom = _text(body.get("message"))
    from admin_data import dealer_by_id

    dealer = dealer_by_id(dealer_id) or {}
    name = dealer.get("contact_person") or dealer.get("shop_name") or "Dealer"
    message = custom or (
        f"Hello {name},\n\nThis is a {level.lower()} from My Laptop Market regarding {category.lower()}."
        + (f" Listing #{listing_id}." if listing_id else "")
        + (f"\n\n{instructions}" if instructions else "")
        + "\n\nPlease review this and reply if you need help.\n\nTeam My Laptop Market"
    )
    from official_account import official_vendor_id
    from messages import send_official_message
    from moderation import audit

    payload, status = send_official_message(
        official_vendor_id(),
        dealer_id,
        message,
        extra={"official": 1, "allow_replies": True, "title": level, "product_id": listing_id or None, "warning": True},
        send_push=True,
    )
    if status >= 400:
        return payload, status
    firestore.client().collection("dealer_warnings").add(
        {
            "dealer_id": dealer_id,
            "category": category,
            "level": level,
            "listing_id": listing_id,
            "message": message,
            "instructions": instructions,
            "status": "sent",
            "acknowledged": False,
            "admin_id": int((admin or {}).get("admin_id") or 0),
            "admin_username": _text((admin or {}).get("username")),
            "created_at": _now(),
        }
    )
    firestore.client().collection("vendors").document(str(dealer_id)).set({"admin_warning": message[:500]}, merge=True)
    audit(admin, "warn", "dealer", dealer_id, {"level": level, "category": category, "listing_id": listing_id})
    from admin_data import invalidate

    invalidate()
    return {"success": True, "message": "Warning sent through the official conversation."}, 200


def set_thread_status(dealer_id: int, status: str, admin: dict | None = None) -> None:
    status = _text(status) or "open"
    firestore.client().collection("official_threads").document(str(int(dealer_id))).set(
        {"dealer_id": int(dealer_id), "status": status, "updated_at": _now()},
        merge=True,
    )
    if admin:
        from moderation import audit

        audit(admin, "thread_" + status, "official_thread", dealer_id, {})
    from admin_data import invalidate

    invalidate()


def reopen_thread(dealer_id: int) -> None:
    ref = firestore.client().collection("official_threads").document(str(int(dealer_id)))
    snap = ref.get()
    data = snap.to_dict() or {} if snap.exists else {}
    if _text(data.get("status")) == "resolved":
        ref.set({"status": "open", "updated_at": _now(), "replies_allowed": True}, merge=True)
    else:
        ref.set({"dealer_id": int(dealer_id), "status": data.get("status") or "open", "replies_allowed": True}, merge=True)
