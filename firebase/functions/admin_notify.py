from __future__ import annotations

from datetime import datetime, timedelta, timezone

from firebase_admin import firestore

IST = timezone(timedelta(hours=5, minutes=30))

DEFAULT_PREFS = {
    "new_registration": True,
    "pending_approval_reminders": True,
    "gst_verification": True,
    "support_messages": True,
    "reported_products": True,
    "correction_submissions": True,
    "new_stock": False,
    "new_requirements": False,
    "new_shorts": False,
    "daily_summary": True,
    "security_alerts": True,
    "quiet_hours_enabled": False,
    "quiet_start": "22:00",
    "quiet_end": "07:00",
}

EVENT_PREF = {
    "vendor_register": "new_registration",
    "pending_reminder": "pending_approval_reminders",
    "gst_review": "gst_verification",
    "support_message": "support_messages",
    "listing_report": "reported_products",
    "correction": "correction_submissions",
    "new_stock": "new_stock",
    "new_requirement": "new_requirements",
    "new_short": "new_shorts",
    "daily_summary": "daily_summary",
    "security": "security_alerts",
}


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def default_prefs() -> dict:
    return dict(DEFAULT_PREFS)


def load_prefs(admin_id: int) -> dict:
    prefs = default_prefs()
    if admin_id <= 0:
        return prefs
    snap = firestore.client().collection("admin_notification_prefs").document(str(admin_id)).get()
    if snap.exists:
        row = snap.to_dict() or {}
        for key in DEFAULT_PREFS:
            if key in row:
                prefs[key] = row[key]
    return prefs


def save_prefs(admin_id: int, body: dict) -> tuple[dict, int]:
    if admin_id <= 0:
        return {"success": False, "message": "Admin login required."}, 401
    prefs = load_prefs(admin_id)
    for key, default in DEFAULT_PREFS.items():
        if key not in body:
            continue
        value = body.get(key)
        if isinstance(default, bool):
            prefs[key] = bool(value)
        else:
            prefs[key] = _text(value)[:5] or default
    prefs["updated_at"] = _now()
    firestore.client().collection("admin_notification_prefs").document(str(admin_id)).set(prefs, merge=True)
    return {"success": True, "prefs": prefs}, 200


def _quiet(prefs: dict) -> bool:
    if not prefs.get("quiet_hours_enabled"):
        return False
    now = datetime.now(IST).strftime("%H:%M")
    start = _text(prefs.get("quiet_start")) or "22:00"
    end = _text(prefs.get("quiet_end")) or "07:00"
    if start <= end:
        return start <= now < end
    return now >= start or now < end


def registration_copy(business: str, city: str) -> tuple[str, str]:
    name = _text(business) or "A dealer"
    place = _text(city) or "India"
    return (
        "🆕 New Dealer Registration",
        f"{name} from {place} has registered and is awaiting your approval.",
    )


def gst_copy(business: str) -> tuple[str, str]:
    return "✅ GST Verification Required", f"{_text(business) or 'A dealer'} has submitted GST details for review."


def support_copy(business: str, preview: str) -> tuple[str, str]:
    text = " ".join(_text(preview).split())
    if len(text) > 80:
        text = text[:77].rstrip() + "..."
    return f"💬 {_text(business) or 'Dealer'}", text or "New support message"


def claim_event(event_id: str) -> bool:
    event_id = _text(event_id)
    if event_id == "":
        return False
    ref = firestore.client().collection("admin_notification_events").document(event_id)
    snap = ref.get()
    if snap.exists:
        return False
    ref.set({"created_at": _now()})
    return True


def notify_event(event_id: str, push_type: str, title: str, body: str, extra: dict | None = None) -> None:
    extra = extra or {}
    if not claim_event(event_id):
        return
    pref_key = EVENT_PREF.get(push_type, "")
    try:
        from push_apns import notify_admins
    except Exception:
        return
    allowed_ids = []
    try:
        tokens = firestore.client().collection("admin_push_tokens").stream()
        seen = set()
        for doc in tokens:
            row = doc.to_dict() or {}
            admin_id = int(row.get("admin_id") or 0)
            if admin_id <= 0 or admin_id in seen:
                continue
            seen.add(admin_id)
            prefs = load_prefs(admin_id)
            if pref_key and not prefs.get(pref_key, False):
                continue
            if _quiet(prefs) and push_type != "security":
                continue
            allowed_ids.append(admin_id)
    except Exception:
        allowed_ids = None
    try:
        notify_admins(title, body, push_type, extra=extra, admin_ids=allowed_ids)
    except TypeError:
        notify_admins(title, body, push_type)
    except Exception:
        return


def notify_registration(vendor_id: int, business: str, city: str) -> None:
    title, body = registration_copy(business, city)
    notify_event(
        f"vendor-register-{int(vendor_id)}",
        "vendor_register",
        title,
        body,
        extra={"target_id": str(vendor_id), "target_name": _text(business)},
    )


def notify_support(dealer_id: int, business: str, preview: str, message_id: int) -> None:
    title, body = support_copy(business, preview)
    notify_event(
        f"support-{int(message_id)}",
        "support_message",
        title,
        body,
        extra={"target_id": str(dealer_id), "target_name": _text(business)},
    )
