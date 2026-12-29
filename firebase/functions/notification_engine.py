from __future__ import annotations

import hashlib
from datetime import datetime, timedelta, timezone
from zoneinfo import ZoneInfo

from notification_match import lots_match_requirement
from notification_templates import render, rotate_index

IST = ZoneInfo("Asia/Kolkata")
DEFAULT_PREFS = {
    "all": True,
    "chat": True,
    "new_lots": True,
    "new_requirements": True,
    "match_stock": True,
    "match_buyers": True,
    "upload_reminders": True,
    "requirement_reminders": True,
    "unread_reminders": True,
    "daily_summary": True,
    "message_previews": True,
    "app_updates": True,
    "promotional": True,
}
KIND_PREF = {
    "chat": "chat",
    "new_lot": "new_lots",
    "new_requirement": "new_requirements",
    "match_stock": "match_stock",
    "match_buyer": "match_buyers",
    "first_lot": "upload_reminders",
    "first_requirement": "requirement_reminders",
    "unread_reminder": "unread_reminders",
    "daily_summary": "daily_summary",
    "app_update": "app_updates",
}


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _now() -> datetime:
    return datetime.now(timezone.utc)


def _ist(moment: datetime | None = None) -> datetime:
    return (moment or _now()).astimezone(IST)


def badge_label(count: int) -> str:
    if count <= 0:
        return ""
    if count > 99:
        return "99+"
    return str(count)


def unit_label(count: int) -> str:
    value = int(count or 0)
    return "1 unit" if value == 1 else f"{value} units"


def in_quiet_hours(moment: datetime | None = None) -> bool:
    hour = _ist(moment).hour
    return hour >= 21 or hour < 9


def next_allowed_time(moment: datetime | None = None) -> datetime:
    local = _ist(moment)
    if local.hour >= 21:
        nxt = (local + timedelta(days=1)).replace(hour=9, minute=0, second=0, microsecond=0)
    elif local.hour < 9:
        nxt = local.replace(hour=9, minute=0, second=0, microsecond=0)
    else:
        nxt = local
    return nxt.astimezone(timezone.utc)


def _db():
    from firebase_admin import firestore

    return firestore.client()


def _vendor(vendor_id: int) -> dict:
    doc = _db().collection("vendors").document(str(vendor_id)).get()
    return doc.to_dict() or {} if doc.exists else {}


def _prefs(vendor: dict) -> dict:
    stored = vendor.get("notification_prefs") or {}
    prefs = dict(DEFAULT_PREFS)
    if isinstance(stored, dict):
        for key, value in stored.items():
            if key in prefs:
                prefs[key] = bool(value)
    return prefs


def _language(vendor: dict) -> str:
    language = _text(vendor.get("app_language")).lower()
    return "hi" if language.startswith("hi") else "en"


def _eligible(vendor: dict) -> bool:
    if not vendor:
        return False
    if int(vendor.get("status") or 0) != 1:
        return False
    if vendor.get("deleted"):
        return False
    shop = _text(vendor.get("shop_name"))
    mobile = "".join(ch for ch in _text(vendor.get("mobile")) if ch.isdigit())
    return bool(shop) and len(mobile) >= 10


def _event_id(*parts) -> str:
    raw = "|".join(_text(part) for part in parts)
    return hashlib.sha256(raw.encode()).hexdigest()


def _claim_event(event_id: str) -> bool:
    ref = _db().collection("notification_events").document(event_id)
    try:
        ref.create({"created_at": _now().strftime("%Y-%m-%d %H:%M:%S")})
        return True
    except Exception:
        return False


def _inbox_write(vendor_id: int, kind: str, title: str, body: str, target_id: str, target_name: str) -> None:
    _db().collection("vendor_notifications").add(
        {
            "vendor_id": vendor_id,
            "kind": kind,
            "title": title,
            "body": body,
            "target_id": target_id,
            "target_name": target_name,
            "read": False,
            "dismissed": False,
            "created_at": _now().strftime("%Y-%m-%d %H:%M:%S"),
        }
    )


def _queue(vendor_id: int, payload: dict, send_at: datetime) -> None:
    _db().collection("notification_queue").add(
        {
            "vendor_id": vendor_id,
            "payload": payload,
            "send_at": send_at.strftime("%Y-%m-%d %H:%M:%S"),
            "sent": False,
        }
    )


def _blocked_or_muted(receiver_id: int, sender_id: int) -> bool:
    vendor = _vendor(receiver_id)
    blocked = {int(item) for item in (vendor.get("blocked_vendors") or []) if str(item).isdigit() or isinstance(item, int)}
    muted = {int(item) for item in (vendor.get("muted_conversations") or []) if str(item).isdigit() or isinstance(item, int)}
    return sender_id in blocked or sender_id in muted


def deliver(
    vendor_id: int,
    kind: str,
    title: str,
    body: str,
    push_type: str,
    extra: dict | None = None,
    event_id: str = "",
    allow_quiet: bool = False,
) -> bool:
    vendor = _vendor(vendor_id)
    if not _eligible(vendor):
        return False
    prefs = _prefs(vendor)
    pref_key = KIND_PREF.get(kind)
    if not prefs.get("all", True):
        return False
    if pref_key and not prefs.get(pref_key, True):
        return False
    extra = extra or {}
    target_id = _text(extra.get("target_id"))
    target_name = _text(extra.get("target_name"))
    if event_id and not _claim_event(event_id):
        return False
    _inbox_write(vendor_id, kind, title, body, target_id, target_name)
    if kind != "chat" and not allow_quiet and in_quiet_hours():
        _queue(
            vendor_id,
            {"kind": kind, "title": title, "body": body, "push_type": push_type, "extra": extra},
            next_allowed_time(),
        )
        return True
    try:
        from push_apns import notify

        notify([vendor_id], title, body, push_type, extra)
    except Exception:
        return False
    return True


def notify_chat(sender_id: int, receiver_id: int, text: str, message_id: int = 0) -> None:
    if sender_id == receiver_id:
        return
    try:
        from official_account import is_official_vendor, official_vendor_id

        if receiver_id == official_vendor_id() or is_official_vendor(_vendor(receiver_id)):
            sender = _vendor(sender_id)
            sender_name = _text(sender.get("shop_name")) or _text(sender.get("username")) or "Dealer"
            preview = " ".join(_text(text).split())
            from admin_notify import notify_support

            notify_support(sender_id, sender_name, preview, message_id)
            return
    except Exception:
        pass
    if _blocked_or_muted(receiver_id, sender_id):
        return
    vendor = _vendor(receiver_id)
    sender = _vendor(sender_id)
    sender_name = _text(sender.get("shop_name")) or _text(sender.get("username")) or "Dealer"
    prefs = _prefs(vendor)
    preview = " ".join(_text(text).split())
    if len(preview) > 80:
        preview = preview[:77] + "..."
    title, body = render(
        "chat",
        _language(vendor),
        sender_name=sender_name,
        message_preview=preview,
        hide_preview=not prefs.get("message_previews", True),
    )
    deliver(
        receiver_id,
        "chat",
        title,
        body,
        "message",
        {"target_id": str(sender_id), "target_name": sender_name},
        event_id=_event_id("chat", message_id or f"{sender_id}-{receiver_id}-{preview}"),
        allow_quiet=True,
    )


def _active_vendors(except_id: int = 0) -> list[dict]:
    rows = []
    for doc in _db().collection("vendors").stream():
        row = doc.to_dict() or {}
        vendor_id = int(row.get("id") or 0)
        if vendor_id and vendor_id != except_id and _eligible(row):
            rows.append(row)
    return rows


def _price_label(product: dict) -> tuple[str, bool]:
    try:
        price = float(product.get("price") or 0)
    except (TypeError, ValueError):
        price = 0
    if price <= 0:
        return "", False
    digits = str(int(price))
    if len(digits) > 3:
        head, tail = digits[:-3], digits[-3:]
        parts = []
        while len(head) > 2:
            parts.append(head[-2:])
            head = head[:-2]
        if head:
            parts.append(head)
        formatted = "₹" + ",".join(reversed(parts)) + "," + tail
    else:
        formatted = f"₹{digits}"
    return f"{formatted}/unit", True


def _city(vendor: dict) -> str:
    return _text(vendor.get("location")) or _text(vendor.get("state")) or "India"


def notify_new_lot(product: dict) -> None:
    if int(product.get("status") or 0) != 1:
        return
    vendor_id = int(product.get("vendor_id") or 0)
    product_id = int(product.get("id") or 0)
    name = _text(product.get("product_name")) or "Stock"
    quantity = int(product.get("stock") or product.get("stock_count") or 0)
    seller = _vendor(vendor_id)
    price, per_unit = _price_label(product)
    city = _city(seller)
    matched_buyers = set()
    for req in _db().collection("requirements").stream():
        row = req.to_dict() or {}
        if _text(row.get("status") or "active") != "active":
            continue
        buyer_id = int(row.get("vendor_id") or 0)
        if not buyer_id or buyer_id == vendor_id:
            continue
        if lots_match_requirement(name, _text(product.get("category")), _text(row.get("title")), _text(row.get("category"))):
            buyer = _vendor(buyer_id)
            title, body = render(
                "match_stock",
                _language(buyer),
                quantity=quantity or int(row.get("quantity") or 0) or 1,
                productName=name,
            )
            deliver(
                buyer_id,
                "match_stock",
                title,
                body,
                "product",
                {"target_id": str(product_id), "target_name": name},
                event_id=_event_id("match_stock", product_id, buyer_id),
            )
            matched_buyers.add(buyer_id)
    for vendor in _active_vendors(vendor_id):
        other_id = int(vendor.get("id") or 0)
        if other_id in matched_buyers:
            continue
        title, body = render(
            "new_lot",
            _language(vendor),
            product_name=name,
            quantity=quantity,
            price=price,
            city=city,
            per_unit=per_unit,
        )
        deliver(
            other_id,
            "new_lot",
            title,
            body,
            "product",
            {"target_id": str(product_id), "target_name": name},
            event_id=_event_id("new_lot", product_id, other_id),
        )
    _db().collection("vendors").document(str(vendor_id)).set({"first_lot_at": _now().strftime("%Y-%m-%d %H:%M:%S")}, merge=True)


def notify_new_requirement(requirement: dict) -> None:
    if _text(requirement.get("status") or "active") != "active":
        return
    vendor_id = int(requirement.get("vendor_id") or 0)
    requirement_id = int(requirement.get("id") or 0)
    title_text = _text(requirement.get("title")) or "stock"
    quantity = int(requirement.get("quantity") or 0)
    buyer = _vendor(vendor_id)
    city = _city(buyer)
    matched_sellers = set()
    products = _db().collection("products").where("status", "==", 1).stream()
    inventory = {}
    for doc in products:
        row = doc.to_dict() or {}
        seller_id = int(row.get("vendor_id") or 0)
        if not seller_id or seller_id == vendor_id:
            continue
        if lots_match_requirement(_text(row.get("product_name")), _text(row.get("category")), title_text, _text(requirement.get("category"))):
            inventory.setdefault(seller_id, row)
    for seller_id, row in inventory.items():
        seller = _vendor(seller_id)
        product_name = _text(row.get("product_name")) or title_text
        title, body = render(
            "match_buyer",
            _language(seller),
            quantity=quantity or int(row.get("stock") or 0) or 1,
            productName=product_name,
        )
        deliver(
            seller_id,
            "match_buyer",
            title,
            body,
            "requirement",
            {"target_id": str(requirement_id), "target_name": title_text},
            event_id=_event_id("match_buyer", requirement_id, seller_id),
        )
        matched_sellers.add(seller_id)
    for vendor in _active_vendors(vendor_id):
        other_id = int(vendor.get("id") or 0)
        if other_id in matched_sellers:
            continue
        title, body = render(
            "new_requirement",
            _language(vendor),
            product_name=title_text,
            quantity=quantity,
            city=city,
        )
        deliver(
            other_id,
            "new_requirement",
            title,
            body,
            "requirement",
            {"target_id": str(requirement_id), "target_name": title_text},
            event_id=_event_id("new_requirement", requirement_id, other_id),
        )
    _db().collection("vendors").document(str(vendor_id)).set(
        {"first_requirement_at": _now().strftime("%Y-%m-%d %H:%M:%S")},
        merge=True,
    )


def _has_lot(vendor_id: int) -> bool:
    for doc in _db().collection("products").where("vendor_id", "==", vendor_id).limit(1).stream():
        return True
    return False


def _has_requirement(vendor_id: int) -> bool:
    for doc in _db().collection("requirements").where("vendor_id", "==", vendor_id).limit(1).stream():
        return True
    return False


def _parse_stamp(value: str) -> datetime | None:
    text = _text(value).replace("T", " ")[:19]
    if not text:
        return None
    try:
        return datetime.strptime(text, "%Y-%m-%d %H:%M:%S").replace(tzinfo=timezone.utc)
    except ValueError:
        return None


def _ensure_eligible_at(vendor: dict) -> datetime:
    stamp = _parse_stamp(_text(vendor.get("eligible_at")))
    if stamp:
        return stamp
    now = _now()
    _db().collection("vendors").document(str(vendor.get("id"))).set(
        {"eligible_at": now.strftime("%Y-%m-%d %H:%M:%S")},
        merge=True,
    )
    return now


def run_scheduled_jobs(now: datetime | None = None) -> dict:
    moment = now or _now()
    local = _ist(moment)
    sent = {"lot_reminders": 0, "requirement_reminders": 0, "unread": 0, "summary": 0, "queued": 0, "official": 0}
    _flush_queue(moment, sent)
    try:
        from official_messages import process_due

        sent["official"] = process_due()
    except Exception:
        sent["official"] = 0
    vendors = _active_vendors()
    if local.hour == 11:
        for vendor in vendors:
            vendor_id = int(vendor.get("id") or 0)
            if _has_lot(vendor_id) or vendor.get("first_lot_at"):
                continue
            eligible_at = _ensure_eligible_at(vendor)
            if moment - eligible_at < timedelta(hours=24):
                continue
            day_key = local.strftime("%Y-%m-%d")
            variant = rotate_index(int(vendor.get("lot_reminder_count") or 0))
            title, body = render("first_lot", _language(vendor), variant=variant)
            if deliver(
                vendor_id,
                "first_lot",
                title,
                body,
                "upload_lot",
                {"target_id": "upload", "target_name": "Upload lot"},
                event_id=_event_id("first_lot", vendor_id, day_key),
            ):
                _db().collection("vendors").document(str(vendor_id)).set(
                    {"lot_reminder_count": int(vendor.get("lot_reminder_count") or 0) + 1},
                    merge=True,
                )
                sent["lot_reminders"] += 1
    if local.hour == 16:
        for vendor in vendors:
            vendor_id = int(vendor.get("id") or 0)
            if _has_requirement(vendor_id) or vendor.get("first_requirement_at"):
                continue
            eligible_at = _ensure_eligible_at(vendor)
            if moment - eligible_at < timedelta(hours=24):
                continue
            day_key = local.strftime("%Y-%m-%d")
            variant = rotate_index(int(vendor.get("requirement_reminder_count") or 0))
            title, body = render("first_requirement", _language(vendor), variant=variant)
            if deliver(
                vendor_id,
                "first_requirement",
                title,
                body,
                "post_requirement",
                {"target_id": "requirement", "target_name": "Post requirement"},
                event_id=_event_id("first_requirement", vendor_id, day_key),
            ):
                _db().collection("vendors").document(str(vendor_id)).set(
                    {"requirement_reminder_count": int(vendor.get("requirement_reminder_count") or 0) + 1},
                    merge=True,
                )
                sent["requirement_reminders"] += 1
    _unread_reminders(vendors, moment, local, sent)
    if local.hour == 19:
        _daily_summary(vendors, local, sent)
    return sent


def _flush_queue(moment: datetime, sent: dict) -> None:
    if in_quiet_hours(moment):
        return
    stamp = moment.strftime("%Y-%m-%d %H:%M:%S")
    for doc in _db().collection("notification_queue").where("sent", "==", False).stream():
        row = doc.to_dict() or {}
        if _text(row.get("send_at")) > stamp:
            continue
        payload = row.get("payload") or {}
        vendor_id = int(row.get("vendor_id") or 0)
        try:
            from push_apns import notify

            notify(
                [vendor_id],
                _text(payload.get("title")),
                _text(payload.get("body")),
                _text(payload.get("push_type")),
                payload.get("extra") or {},
            )
            doc.reference.update({"sent": True})
            sent["queued"] += 1
        except Exception:
            continue


def _unread_reminders(vendors: list[dict], moment: datetime, local: datetime, sent: dict) -> None:
    cutoff = (moment - timedelta(hours=2)).strftime("%Y-%m-%d %H:%M:%S")
    day_key = local.strftime("%Y-%m-%d")
    unread_by_vendor: dict[int, int] = {}
    for doc in _db().collection("messages").where("is_read", "==", 0).stream():
        row = doc.to_dict() or {}
        created = _text(row.get("created_at"))
        if created > cutoff:
            continue
        receiver = int(row.get("receiver_id") or 0)
        unread_by_vendor[receiver] = unread_by_vendor.get(receiver, 0) + 1
    vendor_map = {int(row.get("id") or 0): row for row in vendors}
    for vendor_id, count in unread_by_vendor.items():
        vendor = vendor_map.get(vendor_id)
        if not vendor or count <= 0:
            continue
        title, body = render("unread_reminder", _language(vendor), count=count)
        if deliver(
            vendor_id,
            "unread_reminder",
            title,
            body,
            "messages",
            {"target_id": "messages", "target_name": "Messages"},
            event_id=_event_id("unread_reminder", vendor_id, day_key),
        ):
            sent["unread"] += 1


def engagement_settings() -> dict:
    snap = _db().collection("settings").document("engagement").get()
    data = snap.to_dict() or {}
    ids = []
    for item in data.get("test_vendor_ids") or [22]:
        try:
            vendor_id = int(item)
        except (TypeError, ValueError):
            continue
        if vendor_id > 0 and vendor_id not in ids:
            ids.append(vendor_id)
    if 22 not in ids:
        ids.append(22)
    hour = 19
    try:
        hour = int(data.get("hour_ist") if data.get("hour_ist") is not None else 19)
    except (TypeError, ValueError):
        hour = 19
    hour = min(23, max(0, hour))
    return {
        "enabled": bool(data.get("enabled")) if "enabled" in data else True,
        "production_enabled": bool(data.get("production_enabled")),
        "test_vendor_ids": ids,
        "hour_ist": hour,
        "timezone": "Asia/Kolkata",
        "missing_stock": bool(data.get("missing_stock")) if "missing_stock" in data else True,
        "missing_requirement": bool(data.get("missing_requirement")) if "missing_requirement" in data else True,
        "inactive_users": bool(data.get("inactive_users")) if "inactive_users" in data else True,
        "daily_limit": int(data.get("daily_limit") or 1),
        "title_en": _text(data.get("title_en")) or "My Laptop Market",
        "body_en": _text(data.get("body_en")),
        "body_hi": _text(data.get("body_hi")),
        "updated_at": _text(data.get("updated_at")),
    }


def save_engagement_settings(body: dict, admin: dict | None = None) -> tuple[dict, int]:
    current = engagement_settings()
    if "enabled" in body:
        current["enabled"] = bool(body.get("enabled"))
    if "hour_ist" in body:
        try:
            current["hour_ist"] = min(23, max(0, int(body.get("hour_ist"))))
        except (TypeError, ValueError):
            return {"success": False, "message": "Choose an hour between 0 and 23."}, 422
    for key in ("missing_stock", "missing_requirement", "inactive_users"):
        if key in body:
            current[key] = bool(body.get(key))
    if "daily_limit" in body:
        try:
            current["daily_limit"] = min(3, max(1, int(body.get("daily_limit"))))
        except (TypeError, ValueError):
            return {"success": False, "message": "Daily frequency must be 1 to 3."}, 422
    for key in ("title_en", "body_en", "body_hi"):
        if key in body:
            current[key] = _text(body.get(key))[:500]
    current["updated_at"] = _now().strftime("%Y-%m-%d %H:%M:%S")
    _db().collection("settings").document("engagement").set(
        {
            "enabled": current["enabled"],
            "hour_ist": current["hour_ist"],
            "missing_stock": current["missing_stock"],
            "missing_requirement": current["missing_requirement"],
            "inactive_users": current["inactive_users"],
            "daily_limit": current["daily_limit"],
            "title_en": current["title_en"],
            "body_en": current["body_en"],
            "body_hi": current["body_hi"],
            "updated_at": current["updated_at"],
            "production_enabled": current["production_enabled"],
            "test_vendor_ids": current["test_vendor_ids"],
        },
        merge=True,
    )
    try:
        from moderation import audit

        audit(admin, "update", "engagement", 0, {"hour_ist": current["hour_ist"], "enabled": current["enabled"]})
    except Exception:
        pass
    return {"success": True, "config": current}, 200


def _city_of(vendor: dict) -> str:
    city = _text(vendor.get("location") or vendor.get("city"))
    return city.split(",")[0].strip()


def _shop_of(vendor: dict) -> str:
    return _text(vendor.get("shop_name")) or _text(vendor.get("username")) or "Dealer"


def _same_city(left: str, right: str) -> bool:
    a = _text(left).split(",")[0].strip().lower()
    b = _text(right).split(",")[0].strip().lower()
    return bool(a) and a == b


def personal_daily_copy(vendor: dict, stats: dict, language: str) -> tuple[str, str] | None:
    lot_count = int(stats.get("lot_count") or 0)
    requirement_count = int(stats.get("requirement_count") or 0)
    match_buyers = int(stats.get("match_buyers") or 0)
    match_stock = int(stats.get("match_stock") or 0)
    city_lot_count = int(stats.get("city_lot_count") or 0)
    unread_count = int(stats.get("unread_count") or 0)
    own_lots = int(stats.get("own_lots") or 0)
    city = _city_of(vendor)
    if lot_count == 0 and requirement_count == 0 and unread_count == 0:
        return None
    if match_buyers > 0:
        reason = "match_buyers"
    elif match_stock > 0:
        reason = "match_stock"
    elif city_lot_count > 0 and city:
        reason = "city"
    elif unread_count > 0:
        reason = "unread"
    elif own_lots == 0 and requirement_count > 0:
        reason = "list_stock"
    else:
        reason = "market"
    shop = _shop_of(vendor)
    hindi = str(language or "").lower().startswith("hi")
    fields = {
        "reason": reason,
        "shopName": shop,
        "city": city or ("भारत" if hindi else "India"),
        "lotCount": lot_count,
        "requirementCount": requirement_count,
        "matchCount": match_buyers or match_stock,
        "cityLotCount": city_lot_count,
        "unreadCount": unread_count,
        "matchSuffix": "" if (match_buyers or match_stock) == 1 else "s",
        "citySuffix": "" if city_lot_count == 1 else "s",
        "unreadSuffix": "" if unread_count == 1 else "s",
    }
    if hindi:
        fields["matchSuffix"] = ""
        fields["citySuffix"] = ""
        fields["unreadSuffix"] = ""
    return render("daily_engagement", language, **fields)


def _daily_summary(vendors: list[dict], local: datetime, sent: dict) -> None:
    start = local.replace(hour=0, minute=0, second=0, microsecond=0).astimezone(timezone.utc)
    start_stamp = start.strftime("%Y-%m-%d %H:%M:%S")
    today_lots = []
    lots_by_vendor: dict[int, list[dict]] = {}
    for doc in _db().collection("products").where("status", "==", 1).stream():
        row = doc.to_dict() or {}
        vendor_id = int(row.get("vendor_id") or 0)
        lots_by_vendor.setdefault(vendor_id, []).append(row)
        created = _text(row.get("created_at") or row.get("stock_date"))
        if created >= start_stamp[:10]:
            today_lots.append(row)
    today_requirements = []
    requirements_by_vendor: dict[int, list[dict]] = {}
    for doc in _db().collection("requirements").stream():
        row = doc.to_dict() or {}
        if _text(row.get("status") or "active") != "active":
            continue
        vendor_id = int(row.get("vendor_id") or 0)
        requirements_by_vendor.setdefault(vendor_id, []).append(row)
        created = _text(row.get("created_at"))
        if created >= start_stamp:
            today_requirements.append(row)
    unread_by_vendor: dict[int, int] = {}
    for doc in _db().collection("messages").where("is_read", "==", 0).stream():
        row = doc.to_dict() or {}
        receiver = int(row.get("receiver_id") or 0)
        unread_by_vendor[receiver] = unread_by_vendor.get(receiver, 0) + 1
    lot_count = len(today_lots)
    requirement_count = len(today_requirements)
    if lot_count == 0 and requirement_count == 0 and not any(unread_by_vendor.values()):
        return
    settings = engagement_settings()
    allowed = None if settings["production_enabled"] else set(settings["test_vendor_ids"])
    day_key = local.strftime("%Y-%m-%d")
    vendor_city = {int(vendor.get("id") or 0): _city_of(vendor) for vendor in vendors}
    for vendor in vendors:
        vendor_id = int(vendor.get("id") or 0)
        if allowed is not None and vendor_id not in allowed:
            continue
        own_lots = lots_by_vendor.get(vendor_id) or []
        own_requirements = requirements_by_vendor.get(vendor_id) or []
        city = vendor_city.get(vendor_id) or ""
        city_lot_count = 0
        match_buyers = 0
        match_stock = 0
        for lot in today_lots:
            if int(lot.get("vendor_id") or 0) == vendor_id:
                continue
            lot_city = vendor_city.get(int(lot.get("vendor_id") or 0), "")
            if _same_city(city, lot_city):
                city_lot_count += 1
            for requirement in own_requirements:
                if lots_match_requirement(
                    product_name=_text(lot.get("product_name")),
                    product_category=_text(lot.get("category")),
                    requirement_title=_text(requirement.get("title") or requirement.get("product_name")),
                    requirement_category=_text(requirement.get("category")),
                ):
                    match_stock += 1
                    break
        for requirement in today_requirements:
            if int(requirement.get("vendor_id") or 0) == vendor_id:
                continue
            for lot in own_lots:
                if lots_match_requirement(
                    product_name=_text(lot.get("product_name")),
                    product_category=_text(lot.get("category")),
                    requirement_title=_text(requirement.get("title") or requirement.get("product_name")),
                    requirement_category=_text(requirement.get("category")),
                ):
                    match_buyers += 1
                    break
        copy = personal_daily_copy(
            vendor,
            {
                "lot_count": lot_count,
                "requirement_count": requirement_count,
                "match_buyers": match_buyers,
                "match_stock": match_stock,
                "city_lot_count": city_lot_count,
                "unread_count": unread_by_vendor.get(vendor_id, 0),
                "own_lots": len(own_lots),
            },
            _language(vendor),
        )
        if not copy:
            continue
        title, body = copy
        target = "market"
        target_name = "Market"
        if match_buyers == 0 and match_stock == 0 and unread_by_vendor.get(vendor_id, 0) > 0 and lot_count == 0 and requirement_count == 0:
            target = "messages"
            target_name = "Messages"
        if deliver(
            vendor_id,
            "daily_summary",
            title,
            body,
            target,
            {"target_id": target, "target_name": target_name},
            event_id=_event_id("daily_summary", vendor_id, day_key),
        ):
            sent["summary"] += 1


def run_engagement_reminders(now: datetime | None = None, force: bool = False) -> dict:
    moment = now or _now()
    local = _ist(moment)
    settings = engagement_settings()
    result = {
        "success": True,
        "hour": local.hour,
        "production_enabled": settings["production_enabled"],
        "test_vendor_ids": settings["test_vendor_ids"],
        "summary": 0,
        "skipped": False,
    }
    if not settings.get("enabled", True) and not force:
        result["skipped"] = True
        result["reason"] = "Engagement reminders are disabled."
        return result
    target_hour = int(settings.get("hour_ist") or 19)
    if local.hour != target_hour and not (force and not settings["production_enabled"]):
        result["skipped"] = True
        result["reason"] = f"Engagement reminders run at {target_hour}:00 IST."
        return result
    sent = {"summary": 0}
    _daily_summary(_active_vendors(), local, sent)
    result["summary"] = sent["summary"]
    return result


def save_preferences(vendor_id: int, body: dict) -> tuple[dict, int]:
    vendor = _vendor(vendor_id)
    if not vendor:
        return {"success": False, "message": "Vendor not found."}, 404
    prefs = _prefs(vendor)
    incoming = body.get("prefs") if isinstance(body.get("prefs"), dict) else body
    for key in DEFAULT_PREFS:
        if key in incoming:
            prefs[key] = bool(incoming.get(key))
    update = {"notification_prefs": prefs}
    language = _text(body.get("language") or incoming.get("language"))
    if language:
        update["app_language"] = "hi" if language.lower().startswith("hi") else "en"
    _db().collection("vendors").document(str(vendor_id)).set(update, merge=True)
    return {"success": True, "prefs": prefs, "language": update.get("app_language") or _language(vendor)}, 200


def get_preferences(vendor_id: int) -> tuple[dict, int]:
    vendor = _vendor(vendor_id)
    if not vendor:
        return {"success": False, "message": "Vendor not found."}, 404
    return {
        "success": True,
        "prefs": _prefs(vendor),
        "language": _language(vendor),
        "blocked_vendors": vendor.get("blocked_vendors") or [],
        "muted_conversations": vendor.get("muted_conversations") or [],
    }, 200


def save_language(vendor_id: int, language: str) -> tuple[dict, int]:
    if not _vendor(vendor_id):
        return {"success": False, "message": "Vendor not found."}, 404
    lang = "hi" if _text(language).lower().startswith("hi") else "en"
    _db().collection("vendors").document(str(vendor_id)).set({"app_language": lang}, merge=True)
    return {"success": True, "language": lang}, 200


def list_inbox(vendor_id: int, kind: str = "", cursor: str = "", limit: int = 20) -> tuple[dict, int]:
    rows = []
    for doc in _db().collection("vendor_notifications").where("vendor_id", "==", vendor_id).stream():
        row = doc.to_dict() or {}
        if row.get("dismissed"):
            continue
        if kind and kind != "all" and _text(row.get("kind")) != kind and not _kind_group(kind, _text(row.get("kind"))):
            continue
        row["id"] = doc.id
        rows.append(row)
    rows.sort(key=lambda item: _text(item.get("created_at")), reverse=True)
    if cursor:
        rows = [row for row in rows if _text(row.get("created_at")) < cursor]
    page = rows[: max(1, min(limit, 50))]
    unread = sum(1 for row in rows if not row.get("read"))
    next_cursor = page[-1]["created_at"] if len(rows) > len(page) else ""
    return {"success": True, "notifications": page, "unread": unread, "next_cursor": next_cursor}, 200


def _kind_group(group: str, kind: str) -> bool:
    mapping = {
        "messages": {"chat", "unread_reminder"},
        "lots": {"new_lot"},
        "requirements": {"new_requirement"},
        "matches": {"match_stock", "match_buyer"},
        "reminders": {"first_lot", "first_requirement", "unread_reminder", "daily_summary"},
    }
    return kind in mapping.get(group, set())


def mark_read(vendor_id: int, notification_id: str = "", all_items: bool = False) -> tuple[dict, int]:
    client = _db()
    if all_items:
        for doc in client.collection("vendor_notifications").where("vendor_id", "==", vendor_id).stream():
            doc.reference.update({"read": True})
        return {"success": True}, 200
    if not notification_id:
        return {"success": False, "message": "Notification id is required."}, 422
    ref = client.collection("vendor_notifications").document(notification_id)
    snap = ref.get()
    if not snap.exists or int((snap.to_dict() or {}).get("vendor_id") or 0) != vendor_id:
        return {"success": False, "message": "Notification not found."}, 404
    ref.update({"read": True})
    return {"success": True}, 200


def dismiss(vendor_id: int, notification_id: str) -> tuple[dict, int]:
    ref = _db().collection("vendor_notifications").document(notification_id)
    snap = ref.get()
    if not snap.exists or int((snap.to_dict() or {}).get("vendor_id") or 0) != vendor_id:
        return {"success": False, "message": "Notification not found."}, 404
    ref.update({"dismissed": True, "read": True})
    return {"success": True}, 200


def set_mute(vendor_id: int, contact_id: int, muted: bool) -> tuple[dict, int]:
    vendor = _vendor(vendor_id)
    if not vendor:
        return {"success": False, "message": "Vendor not found."}, 404
    current = [int(item) for item in (vendor.get("muted_conversations") or [])]
    if muted and contact_id not in current:
        current.append(contact_id)
    if not muted:
        current = [item for item in current if item != contact_id]
    _db().collection("vendors").document(str(vendor_id)).set({"muted_conversations": current}, merge=True)
    return {"success": True, "muted_conversations": current}, 200


def set_block(vendor_id: int, contact_id: int, blocked: bool) -> tuple[dict, int]:
    vendor = _vendor(vendor_id)
    if not vendor:
        return {"success": False, "message": "Vendor not found."}, 404
    current = [int(item) for item in (vendor.get("blocked_vendors") or [])]
    if blocked and contact_id not in current:
        current.append(contact_id)
    if not blocked:
        current = [item for item in current if item != contact_id]
    _db().collection("vendors").document(str(vendor_id)).set({"blocked_vendors": current}, merge=True)
    return {"success": True, "blocked_vendors": current}, 200


def delete_vendor_tokens(vendor_id: int) -> None:
    for doc in _db().collection("vendor_push_tokens").where("vendor_id", "==", vendor_id).stream():
        doc.reference.delete()


def tick(req) -> tuple[dict, int]:
    import os

    secret = _text(os.environ.get("NOTIFICATION_TICK_SECRET"))
    provided = _text(req.headers.get("X-Notification-Tick") or (req.get_json(silent=True) or {}).get("secret"))
    if secret == "" or provided != secret:
        return {"success": False, "message": "Tick secret missing or invalid."}, 401
    result = run_scheduled_jobs()
    return {"success": True, "result": result}, 200
