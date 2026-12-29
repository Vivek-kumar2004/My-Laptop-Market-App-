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
        "New Dealer Registration",
        f"{name} from {place} is waiting for your approval.",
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


def notify_registration(vendor_id: int, business: str, city: str, awaiting_approval: bool = True) -> None:
    if not awaiting_approval:
        return
    title, body = registration_copy(business, city)
    notify_event(
        f"vendor-register-{int(vendor_id)}",
        "vendor_register",
        title,
        body,
        extra={"target_id": str(vendor_id), "target_name": _text(business), "route": "dealer_approval"},
    )


SUMMARY_DOC = "admin_daily_summary"


def load_summary_config() -> dict:
    snap = firestore.client().collection("settings").document(SUMMARY_DOC).get()
    row = snap.to_dict() if snap.exists else {}
    hour = 21
    try:
        hour = int(row.get("hour_ist") if row.get("hour_ist") is not None else 21)
    except (TypeError, ValueError):
        hour = 21
    hour = min(23, max(0, hour))
    return {
        "enabled": bool(row.get("enabled")) if "enabled" in row else False,
        "hour_ist": hour,
        "timezone": "Asia/Kolkata",
        "updated_at": _text(row.get("updated_at")),
    }


def save_summary_config(body: dict, admin: dict | None = None) -> tuple[dict, int]:
    current = load_summary_config()
    if "enabled" in body:
        current["enabled"] = bool(body.get("enabled"))
    if "hour_ist" in body:
        try:
            current["hour_ist"] = min(23, max(0, int(body.get("hour_ist"))))
        except (TypeError, ValueError):
            return {"success": False, "message": "Choose an hour between 0 and 23."}, 422
    current["updated_at"] = _now()
    firestore.client().collection("settings").document(SUMMARY_DOC).set(
        {"enabled": current["enabled"], "hour_ist": current["hour_ist"], "updated_at": current["updated_at"]},
        merge=True,
    )
    from moderation import audit

    audit(admin, "update", "daily_summary", 0, {"enabled": current["enabled"], "hour_ist": current["hour_ist"]})
    return {"success": True, "config": current}, 200


def summary_copy() -> tuple[str, str]:
    from admin_mobile import analytics_payload

    payload = analytics_payload("today")
    cards = payload.get("cards") or {}
    pending = cards.get("pending_approvals")
    new_dealers = cards.get("new_registrations_today")
    parts = []
    if new_dealers is not None:
        parts.append(f"{int(new_dealers)} new dealer registration{'s' if int(new_dealers) != 1 else ''}")
    if pending is not None:
        parts.append(f"{int(pending)} awaiting approval")
    if cards.get("total_stock") is not None:
        parts.append(f"{int(cards.get('total_stock') or 0)} live listings")
    body = ", ".join(parts) if parts else "Open the admin dashboard for today's marketplace totals."
    return "Daily marketplace summary", body + "."


def maybe_run_daily_summary(force: bool = False) -> dict:
    config = load_summary_config()
    now = datetime.now(IST)
    if not force and not config["enabled"]:
        return {"success": True, "ran": False, "reason": "disabled", "config": config}
    if not force and now.hour != int(config["hour_ist"]):
        return {"success": True, "ran": False, "reason": "outside_hour", "config": config}
    title, body = summary_copy()
    notify_event(f"daily-summary-{now.strftime('%Y-%m-%d')}", "daily_summary", title, body)
    return {"success": True, "ran": True, "config": config}


def notify_support(dealer_id: int, business: str, preview: str, message_id: int) -> None:
    title, body = support_copy(business, preview)
    notify_event(
        f"support-{int(message_id)}",
        "support_message",
        title,
        body,
        extra={"target_id": str(dealer_id), "target_name": _text(business), "route": "support_thread"},
    )
