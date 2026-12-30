from __future__ import annotations

import time
from datetime import datetime, timedelta, timezone

from concurrent.futures import ThreadPoolExecutor

from firebase_admin import firestore

IST = timezone(timedelta(hours=5, minutes=30))
_CACHE: dict = {"at": 0.0, "payload": None}
_LIGHT_CACHE: dict = {"at": 0.0, "payload": None}
_DEALER_CACHE: dict = {"at": 0.0, "dealers": None}
_SEARCH_CACHE: dict = {"at": 0.0, "dealers": None, "products": None}
_ANALYTICS_CACHE: dict = {}
CACHE_SECONDS = 45


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _int(value) -> int:
    try:
        return int(value or 0)
    except (TypeError, ValueError):
        return 0


def _digits(value) -> str:
    return "".join(ch for ch in _text(value) if ch.isdigit())


def dealer_city(row: dict) -> str:
    return _text(row.get("location") or row.get("city") or row.get("billing_city"))


def dealer_state(row: dict) -> str:
    return _text(row.get("state") or row.get("state_name") or row.get("region"))


def dealer_owner(row: dict) -> str:
    return _text(row.get("contact_person") or row.get("owner_name") or row.get("name"))


def gst_index_fields(vendor: dict) -> dict:
    details = vendor.get("gst_details") if isinstance(vendor.get("gst_details"), dict) else {}
    log = vendor.get("gst_verification_log") if isinstance(vendor.get("gst_verification_log"), list) else []
    last = log[-1] if log and isinstance(log[-1], dict) else {}
    state = _text(vendor.get("gst_verification_state"))
    if not state and _int(vendor.get("gst_verified")) == 1:
        state = "verified"
    reason = _text(vendor.get("gst_failure_reason") or last.get("message"))
    retry_at = _stamp(vendor.get("gst_retry_at"))
    retry_count = _int(vendor.get("gst_retry_count"))
    if state == "unavailable" and retry_at:
        retry_label = f"Automatic retry scheduled for {retry_at}"
    elif retry_count:
        retry_label = f"{retry_count} automatic retr{'y' if retry_count == 1 else 'ies'} completed"
    else:
        retry_label = "No automatic retry scheduled"
    return {
        "gst_verification_state": state,
        "gst_status": _text(vendor.get("gst_status") or details.get("status")),
        "gst_legal_name": _text(details.get("legal_name") or vendor.get("gst_legal_name")),
        "gst_trade_name": _text(details.get("trade_name")),
        "gst_last_checked_at": _stamp(vendor.get("gst_last_checked_at") or last.get("at")),
        "gst_retry_at": retry_at,
        "gst_retry_count": retry_count,
        "gst_retry_label": retry_label,
        "gst_failure_reason": reason,
        "gst_details": details,
    }


def gst_is_open_queue(row: dict) -> bool:
    if not _text(row.get("gstin")):
        return False
    if _int(row.get("gst_verified")) == 1 or _text(row.get("gst_verification_state")) == "verified":
        return False
    return _text(row.get("gst_verification_state")) != "invalid"


def dealer_matches_query(row: dict, query: str) -> bool:
    needle = _text(query).lower()
    if needle == "":
        return True
    blob = " ".join(
        [
            _text(row.get("shop_name")),
            _text(row.get("username")),
            str(row.get("id") or ""),
            _text(row.get("mobile")),
            _digits(row.get("mobile")),
            _text(row.get("email")),
            _text(row.get("gstin")),
            dealer_city(row),
            dealer_state(row),
            dealer_owner(row),
        ]
    ).lower()
    if needle in blob:
        return True
    digit_needle = _digits(needle)
    return bool(digit_needle) and digit_needle in _digits(row.get("mobile"))


def _stamp(value) -> str:
    text = _text(value).replace("Z", "").replace("T", " ")
    return text[:19]


def _parse(value) -> datetime | None:
    text = _stamp(value)
    if not text:
        return None
    for fmt in ("%Y-%m-%d %H:%M:%S", "%Y-%m-%d"):
        try:
            return datetime.strptime(text[:19] if fmt.endswith("%S") else text[:10], fmt).replace(tzinfo=timezone.utc)
        except ValueError:
            continue
    return None


def _now() -> datetime:
    return datetime.now(timezone.utc)


def ist_label(value) -> str:
    parsed = _parse(value)
    if parsed is None:
        return _text(value) or "—"
    return parsed.astimezone(IST).strftime("%d %b %Y, %I:%M %p IST")


def date_window(preset: str, start: str = "", end: str = "") -> tuple[datetime | None, datetime | None]:
    now = datetime.now(IST)
    today = now.replace(hour=0, minute=0, second=0, microsecond=0)
    preset = _text(preset).lower() or "last_30"
    if preset == "today":
        return today.astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "yesterday":
        start_dt = today - timedelta(days=1)
        return start_dt.astimezone(timezone.utc), today.astimezone(timezone.utc)
    if preset == "last_7":
        return (today - timedelta(days=6)).astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "last_15":
        return (today - timedelta(days=14)).astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "this_week":
        start_dt = today - timedelta(days=today.weekday())
        return start_dt.astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "last_week":
        this_week = today - timedelta(days=today.weekday())
        return (this_week - timedelta(days=7)).astimezone(timezone.utc), this_week.astimezone(timezone.utc)
    if preset == "this_month":
        return today.replace(day=1).astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "last_month":
        first_this = today.replace(day=1)
        last_month_end = first_this
        last_month_start = (first_this - timedelta(days=1)).replace(day=1)
        return last_month_start.astimezone(timezone.utc), last_month_end.astimezone(timezone.utc)
    if preset == "this_year":
        return today.replace(month=1, day=1).astimezone(timezone.utc), now.astimezone(timezone.utc)
    if preset == "all_time":
        return None, None
    if preset == "custom":
        try:
            start_dt = datetime.strptime(_text(start)[:10], "%Y-%m-%d").replace(tzinfo=IST)
            end_dt = datetime.strptime(_text(end)[:10], "%Y-%m-%d").replace(tzinfo=IST) + timedelta(days=1)
            return start_dt.astimezone(timezone.utc), end_dt.astimezone(timezone.utc)
        except ValueError:
            pass
    return (today - timedelta(days=29)).astimezone(timezone.utc), now.astimezone(timezone.utc)


def previous_window(preset: str, start: str = "", end: str = "") -> tuple[datetime | None, datetime | None]:
    preset = _text(preset).lower() or "last_30"
    if preset == "today":
        return date_window("yesterday")
    if preset == "yesterday":
        now = datetime.now(IST)
        today = now.replace(hour=0, minute=0, second=0, microsecond=0)
        start_dt = today - timedelta(days=2)
        end_dt = today - timedelta(days=1)
        return start_dt.astimezone(timezone.utc), end_dt.astimezone(timezone.utc)
    if preset == "this_week":
        return date_window("last_week")
    if preset == "last_week":
        now = datetime.now(IST)
        today = now.replace(hour=0, minute=0, second=0, microsecond=0)
        this_week = today - timedelta(days=today.weekday())
        last_week = this_week - timedelta(days=7)
        return (last_week - timedelta(days=7)).astimezone(timezone.utc), last_week.astimezone(timezone.utc)
    if preset == "this_month":
        return date_window("last_month")
    if preset == "last_month":
        now = datetime.now(IST)
        today = now.replace(hour=0, minute=0, second=0, microsecond=0)
        first_this = today.replace(day=1)
        last_month_start = (first_this - timedelta(days=1)).replace(day=1)
        prev_start = (last_month_start - timedelta(days=1)).replace(day=1)
        return prev_start.astimezone(timezone.utc), last_month_start.astimezone(timezone.utc)
    if preset == "this_year":
        now = datetime.now(IST)
        today = now.replace(hour=0, minute=0, second=0, microsecond=0)
        this_year = today.replace(month=1, day=1)
        last_year = this_year.replace(year=this_year.year - 1)
        return last_year.astimezone(timezone.utc), this_year.astimezone(timezone.utc)
    window_start, window_end = date_window(preset, start, end)
    if window_start is None or window_end is None:
        return None, None
    span = window_end - window_start
    return window_start - span, window_start


def _in_window(value, start: datetime | None, end: datetime | None) -> bool:
    parsed = _parse(value)
    if parsed is None:
        return False
    if start is None and end is None:
        return True
    if start is None or end is None:
        return False
    return start <= parsed < end


def _logo(vendor: dict) -> str:
    return _text(vendor.get("logo_url") or vendor.get("logo")) or "https://storage.googleapis.com/mylaptopmarket-app-web/images/refurbit-logo.jpg"


def _official_id() -> int:
    try:
        from official_account import official_vendor_id

        return official_vendor_id()
    except Exception:
        return 0


def _load_snapshot() -> dict:
    now = time.time()
    if _CACHE["payload"] is not None and now - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        return _CACHE["payload"]
    client = firestore.client()
    official_id = _official_id()

    def _stream(name: str):
        return list(client.collection(name).stream())

    with ThreadPoolExecutor(max_workers=8) as pool:
        vendor_docs = pool.submit(_stream, "vendors")
        product_docs = pool.submit(_stream, "products")
        requirement_docs = pool.submit(_stream, "requirements")
        short_docs = pool.submit(_stream, "shorts")
        invoice_docs = pool.submit(_stream, "invoices")
        message_docs = pool.submit(_stream, "messages")
        token_docs = pool.submit(_stream, "vendor_push_tokens")
        warning_docs = pool.submit(_stream, "dealer_warnings")
        inquiry_docs = pool.submit(_stream, "inquiries")
        thread_docs = pool.submit(_stream, "official_threads")
        vendors_raw = vendor_docs.result()
        products = [(doc.to_dict() or {}) for doc in product_docs.result()]
        requirements = [(doc.to_dict() or {}) for doc in requirement_docs.result()]
        shorts = [(doc.to_dict() or {}) for doc in short_docs.result()]
        invoices = [(doc.to_dict() or {}) for doc in invoice_docs.result()]
        messages = [(doc.to_dict() or {}) for doc in message_docs.result()]
        tokens = [(doc.to_dict() or {}) for doc in token_docs.result()]
        warnings = [(doc.to_dict() or {}) for doc in warning_docs.result()]
        inquiries = [(doc.to_dict() or {}) for doc in inquiry_docs.result()]
        threads = {doc.id: (doc.to_dict() or {}) for doc in thread_docs.result()}

    vendors = []
    for doc in vendors_raw:
        row = doc.to_dict() or {}
        vendor_id = _int(row.get("id") or doc.id)
        if vendor_id <= 0 or vendor_id == official_id or _int(row.get("is_official")) == 1:
            continue
        created = getattr(doc, "create_time", None)
        created_at = _stamp(row.get("created_at"))
        if not created_at and created is not None:
            try:
                created_at = created.astimezone(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
            except Exception:
                created_at = _stamp(created)
        row["id"] = vendor_id
        row["_created_at"] = created_at
        vendors.append(row)

    for row in products:
        if not _stamp(row.get("created_at")):
            row["created_at"] = _stamp(row.get("listed_on") or row.get("created") or row.get("updated_at"))
        if not _stamp(row.get("updated_at")):
            row["updated_at"] = _stamp(row.get("deleted_at") or row.get("moderated_at") or row.get("created_at"))
    for row in requirements:
        if not _stamp(row.get("created_at")):
            row["created_at"] = _stamp(row.get("posted_at") or row.get("created") or row.get("updated_at"))
    for row in shorts:
        if not _stamp(row.get("created_at")):
            row["created_at"] = _stamp(row.get("uploaded_at") or row.get("created") or row.get("updated_at"))
    for row in warnings:
        if not _stamp(row.get("created_at")):
            row["created_at"] = _stamp(row.get("sent_at") or row.get("updated_at"))
    for row in messages:
        if not _stamp(row.get("created_at")):
            row["created_at"] = _stamp(row.get("updated_at"))

    stock_count: dict[int, int] = {}
    active_stock = 0
    reported = 0
    for row in products:
        vendor_id = _int(row.get("vendor_id"))
        deleted = _text(row.get("moderation_status")).lower() == "deleted" or bool(row.get("deleted_at"))
        if not deleted:
            stock_count[vendor_id] = stock_count.get(vendor_id, 0) + 1
            if _int(row.get("status")) == 1 and _text(row.get("moderation_status")).lower() not in {"hidden", "deleted"}:
                active_stock += 1
        if _text(row.get("moderation_status")).lower() in {"reported", "flagged"} or row.get("reported"):
            reported += 1

    req_count: dict[int, int] = {}
    active_requirements = 0
    for row in requirements:
        vendor_id = _int(row.get("vendor_id"))
        req_count[vendor_id] = req_count.get(vendor_id, 0) + 1
        if _text(row.get("status")).lower() in {"", "active"}:
            active_requirements += 1

    short_count: dict[int, int] = {}
    for row in shorts:
        short_count[_int(row.get("vendor_id"))] = short_count.get(_int(row.get("vendor_id")), 0) + 1

    last_message: dict[int, str] = {}
    unread_support = 0
    open_support = 0
    official_id = official_id or _official_id()
    support_contacts = set()
    for row in messages:
        sender = _int(row.get("sender_id"))
        receiver = _int(row.get("receiver_id"))
        stamp = _stamp(row.get("created_at"))
        for vendor_id in (sender, receiver):
            if vendor_id and vendor_id != official_id and stamp > last_message.get(vendor_id, ""):
                last_message[vendor_id] = stamp
        if official_id and sender != official_id and receiver == official_id:
            support_contacts.add(sender)
            if _int(row.get("is_read")) == 0:
                unread_support += 1
    for dealer_id in support_contacts:
        status = _text((threads.get(str(dealer_id)) or {}).get("status") or "open")
        if status != "resolved":
            open_support += 1

    platforms: dict[int, set[str]] = {}
    versions: dict[int, str] = {}
    token_seen: dict[int, str] = {}
    for row in tokens:
        vendor_id = _int(row.get("vendor_id"))
        platform = _text(row.get("platform")).lower() or "ios"
        platforms.setdefault(vendor_id, set()).add(platform)
        if _text(row.get("app_version")):
            versions[vendor_id] = _text(row.get("app_version"))
        seen = _stamp(row.get("updated_at") or row.get("created_at"))
        if seen > token_seen.get(vendor_id, ""):
            token_seen[vendor_id] = seen

    warn_count: dict[int, int] = {}
    for row in warnings:
        warn_count[_int(row.get("dealer_id"))] = warn_count.get(_int(row.get("dealer_id")), 0) + 1

    dealers = []
    for vendor in vendors:
        vendor_id = _int(vendor.get("id"))
        last_active = max(
            [stamp for stamp in (_stamp(vendor.get("last_login") or vendor.get("last_seen") or vendor.get("last_active")), last_message.get(vendor_id)) if stamp],
            default="",
        )
        dealers.append(
            {
                "id": vendor_id,
                "shop_name": _text(vendor.get("shop_name")),
                "username": _text(vendor.get("username")),
                "mobile": _text(vendor.get("mobile")),
                "email": _text(vendor.get("email")),
                "location": dealer_city(vendor),
                "city": dealer_city(vendor),
                "state": dealer_state(vendor),
                "gstin": _text(vendor.get("gstin")),
                "gst_verified": _int(vendor.get("gst_verified")),
                **gst_index_fields(vendor),
                "status": _int(vendor.get("status")),
                "logo": _logo(vendor),
                "cover": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
                "contact_person": dealer_owner(vendor),
                "created_at": vendor.get("_created_at") or "",
                "approved_at": _stamp(vendor.get("approved_at") or vendor.get("verified_at")),
                "rejected_at": _stamp(vendor.get("rejected_at")),
                "gst_submitted_at": _stamp(vendor.get("gst_submitted_at") or vendor.get("gst_updated_at")),
                "gst_verified_at": _stamp(vendor.get("gst_verified_at")),
                "last_login": _stamp(vendor.get("last_login") or vendor.get("last_seen")),
                "last_active": last_active,
                "stock_count": stock_count.get(vendor_id, 0),
                "requirements_count": req_count.get(vendor_id, 0),
                "shorts_count": short_count.get(vendor_id, 0),
                "warning_count": warn_count.get(vendor_id, 0) or (1 if _text(vendor.get("admin_warning")) else 0),
                "platforms": sorted(platforms.get(vendor_id) or []),
                "app_version": versions.get(vendor_id, ""),
                "admin_warning": _text(vendor.get("admin_warning")),
                "subscription_end": _text(vendor.get("subscription_end")),
                "application_status": _text(vendor.get("application_status")),
                "logo_url": _logo(vendor),
                "shop_photo_url": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
                "billing_address": _text(vendor.get("billing_address")),
                "gst_details": vendor.get("gst_details") or {},
            }
        )

    payload = {
        "dealers": dealers,
        "products": products,
        "requirements": requirements,
        "shorts": shorts,
        "invoices": invoices,
        "messages": messages,
        "tokens": tokens,
        "warnings": warnings,
        "inquiries": inquiries,
        "threads": threads,
        "active_stock": active_stock,
        "active_requirements": active_requirements,
        "unread_support": unread_support,
        "open_support": open_support,
        "reported": reported,
        "official_id": official_id,
    }
    _CACHE["at"] = now
    _CACHE["payload"] = payload
    return payload


def invalidate() -> None:
    _CACHE["payload"] = None
    _CACHE["at"] = 0.0
    _LIGHT_CACHE["payload"] = None
    _LIGHT_CACHE["at"] = 0.0
    _DEALER_CACHE["dealers"] = None
    _DEALER_CACHE["at"] = 0.0
    _SEARCH_CACHE["dealers"] = None
    _SEARCH_CACHE["products"] = None
    _SEARCH_CACHE["at"] = 0.0
    _ANALYTICS_CACHE.clear()


def _load_light() -> dict:
    now = time.time()
    if _LIGHT_CACHE["payload"] is not None and now - float(_LIGHT_CACHE["at"] or 0) < CACHE_SECONDS:
        return _LIGHT_CACHE["payload"]
    if _CACHE["payload"] is not None and now - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        data = _CACHE["payload"]
        payload = {
            "pending_gst": sum(1 for row in data["dealers"] if gst_is_open_queue(row)),
            "new_inquiries": sum(1 for row in data["inquiries"] if _text(row.get("status")) == "new"),
            "unread_support": data["unread_support"],
            "open_warnings": sum(1 for row in data["warnings"] if _text(row.get("status") or "sent") != "acknowledged"),
        }
        _LIGHT_CACHE["at"] = now
        _LIGHT_CACHE["payload"] = payload
        return payload
    client = firestore.client()
    official_id = _official_id()
    pending_gst = 0
    for doc in client.collection("vendors").stream():
        row = doc.to_dict() or {}
        if _int(row.get("is_official")) == 1:
            continue
        if gst_is_open_queue(row):
            pending_gst += 1
    unread = 0
    if official_id:
        for doc in client.collection("messages").where("receiver_id", "==", official_id).stream():
            row = doc.to_dict() or {}
            if _int(row.get("is_read")) == 0:
                unread += 1
    new_inquiries = 0
    for doc in client.collection("inquiries").stream():
        if _text((doc.to_dict() or {}).get("status")) == "new":
            new_inquiries += 1
    open_warnings = 0
    for doc in client.collection("dealer_warnings").stream():
        if _text((doc.to_dict() or {}).get("status") or "sent") != "acknowledged":
            open_warnings += 1
    payload = {
        "unread_support": unread,
        "pending_gst": pending_gst,
        "new_inquiries": new_inquiries,
        "open_warnings": open_warnings,
    }
    _LIGHT_CACHE["at"] = now
    _LIGHT_CACHE["payload"] = payload
    return payload


def sidebar_counts() -> dict:
    return _load_light()


def dealer_by_id(dealer_id: int) -> dict | None:
    dealer_id = int(dealer_id)
    if _CACHE["payload"] is not None and time.time() - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        for row in _CACHE["payload"]["dealers"]:
            if row["id"] == dealer_id:
                return row
    client = firestore.client()
    snap = client.collection("vendors").document(str(dealer_id)).get()
    if not snap.exists:
        return None
    vendor = snap.to_dict() or {}
    if _int(vendor.get("is_official")) == 1:
        return None
    stock = 0
    for doc in client.collection("products").where("vendor_id", "==", dealer_id).stream():
        row = doc.to_dict() or {}
        if _text(row.get("moderation_status")).lower() != "deleted" and not row.get("deleted_at"):
            stock += 1
    requirements = sum(1 for _ in client.collection("requirements").where("vendor_id", "==", dealer_id).stream())
    warnings = sum(1 for _ in client.collection("dealer_warnings").where("dealer_id", "==", dealer_id).stream())
    return {
        "id": dealer_id,
        "shop_name": _text(vendor.get("shop_name")),
        "username": _text(vendor.get("username")),
        "mobile": _text(vendor.get("mobile")),
        "email": _text(vendor.get("email")),
        "location": dealer_city(vendor),
        "city": dealer_city(vendor),
        "state": dealer_state(vendor),
        "gstin": _text(vendor.get("gstin")),
        "gst_verified": _int(vendor.get("gst_verified")),
        **gst_index_fields(vendor),
        "status": _int(vendor.get("status")),
        "logo": _logo(vendor),
        "cover": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
        "contact_person": dealer_owner(vendor),
        "created_at": _stamp(vendor.get("created_at")),
        "last_active": _stamp(vendor.get("last_active")),
        "stock_count": stock,
        "requirements_count": requirements,
        "shorts_count": 0,
        "warning_count": warnings,
        "platforms": [],
        "app_version": _text(vendor.get("app_version")),
        "admin_warning": _text(vendor.get("admin_warning")),
        "subscription_end": _text(vendor.get("subscription_end")),
        "application_status": _text(vendor.get("application_status")),
        "logo_url": _logo(vendor),
        "shop_photo_url": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
        "billing_address": _text(vendor.get("billing_address")),
        "gst_details": vendor.get("gst_details") or {},
        "email": _text(vendor.get("email")),
    }


def _dealer_rows() -> list[dict]:
    now = time.time()
    if _CACHE["payload"] is not None and now - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        return list(_CACHE["payload"]["dealers"])
    if _DEALER_CACHE["dealers"] is not None and now - float(_DEALER_CACHE["at"] or 0) < CACHE_SECONDS:
        return list(_DEALER_CACHE["dealers"])
    return _load_dealer_index()


def _load_dealer_index() -> list[dict]:
    """Vendor directory used by dealer search. It skips messages, invoices and media."""
    client = firestore.client()
    official_id = _official_id()

    def _stream(name: str):
        return list(client.collection(name).stream())

    with ThreadPoolExecutor(max_workers=4) as pool:
        vendor_docs = pool.submit(_stream, "vendors")
        product_docs = pool.submit(_stream, "products")
        requirement_docs = pool.submit(_stream, "requirements")
        token_docs = pool.submit(_stream, "vendor_push_tokens")
        vendors_raw = vendor_docs.result()
        products = [(doc.to_dict() or {}) for doc in product_docs.result()]
        requirements = [(doc.to_dict() or {}) for doc in requirement_docs.result()]
        tokens = [(doc.to_dict() or {}) for doc in token_docs.result()]

    stock_count: dict[int, int] = {}
    for row in products:
        vendor_id = _int(row.get("vendor_id"))
        deleted = _text(row.get("moderation_status")).lower() == "deleted" or bool(row.get("deleted_at"))
        if not deleted:
            stock_count[vendor_id] = stock_count.get(vendor_id, 0) + 1
    req_count: dict[int, int] = {}
    for row in requirements:
        req_count[_int(row.get("vendor_id"))] = req_count.get(_int(row.get("vendor_id")), 0) + 1
    platforms: dict[int, set[str]] = {}
    versions: dict[int, str] = {}
    for row in tokens:
        vendor_id = _int(row.get("vendor_id"))
        platform = _text(row.get("platform")).lower() or "ios"
        platforms.setdefault(vendor_id, set()).add(platform)
        if _text(row.get("app_version")):
            versions[vendor_id] = _text(row.get("app_version"))

    dealers = []
    for doc in vendors_raw:
        vendor = doc.to_dict() or {}
        vendor_id = _int(vendor.get("id") or doc.id)
        if vendor_id <= 0 or vendor_id == official_id or _int(vendor.get("is_official")) == 1:
            continue
        created = getattr(doc, "create_time", None)
        created_at = _stamp(vendor.get("created_at"))
        if not created_at and created is not None:
            try:
                created_at = created.astimezone(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
            except Exception:
                created_at = _stamp(created)
        last_active = _stamp(vendor.get("last_login") or vendor.get("last_seen") or vendor.get("last_active"))
        dealers.append(
            {
                "id": vendor_id,
                "shop_name": _text(vendor.get("shop_name")),
                "username": _text(vendor.get("username")),
                "mobile": _text(vendor.get("mobile")),
                "email": _text(vendor.get("email")),
                "location": dealer_city(vendor),
                "city": dealer_city(vendor),
                "state": dealer_state(vendor),
                "gstin": _text(vendor.get("gstin")),
                "gst_verified": _int(vendor.get("gst_verified")),
                **gst_index_fields(vendor),
                "status": _int(vendor.get("status")),
                "logo": _logo(vendor),
                "cover": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
                "contact_person": dealer_owner(vendor),
                "created_at": created_at,
                "approved_at": _stamp(vendor.get("approved_at") or vendor.get("verified_at")),
                "rejected_at": _stamp(vendor.get("rejected_at")),
                "gst_submitted_at": _stamp(vendor.get("gst_submitted_at") or vendor.get("gst_updated_at")),
                "gst_verified_at": _stamp(vendor.get("gst_verified_at")),
                "last_login": _stamp(vendor.get("last_login") or vendor.get("last_seen")),
                "last_active": last_active,
                "stock_count": stock_count.get(vendor_id, 0),
                "requirements_count": req_count.get(vendor_id, 0),
                "shorts_count": 0,
                "warning_count": 1 if _text(vendor.get("admin_warning")) else 0,
                "platforms": sorted(platforms.get(vendor_id) or []),
                "app_version": versions.get(vendor_id) or _text(vendor.get("app_version")),
                "admin_warning": _text(vendor.get("admin_warning")),
                "subscription_end": _text(vendor.get("subscription_end")),
                "application_status": _text(vendor.get("application_status")),
                "logo_url": _logo(vendor),
                "shop_photo_url": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
                "billing_address": _text(vendor.get("billing_address")),
                "gst_details": vendor.get("gst_details") or {},
            }
        )
    _DEALER_CACHE["at"] = time.time()
    _DEALER_CACHE["dealers"] = dealers
    return dealers


def filter_dealers(args: dict | None = None) -> list[dict]:
    args = args or {}
    rows = list(_dealer_rows())
    query = _text(args.get("q"))
    status = _text(args.get("status"))
    gst = _text(args.get("gst"))
    city = _text(args.get("city")).lower()
    state = _text(args.get("state")).lower()
    platform = _text(args.get("platform")).lower()
    version = _text(args.get("version"))
    flag = _text(args.get("filter"))
    now = _now()

    def inactive_for(row, days: int) -> bool:
        parsed = _parse(row.get("last_active"))
        if parsed is None:
            return False
        return parsed < now - timedelta(days=days)

    filtered = []
    for row in rows:
        if query and not dealer_matches_query(row, query):
            continue
        if status == "active" and row["status"] != 1:
            continue
        if status == "inactive" and row["status"] == 1:
            continue
        if gst == "verified" and not row["gst_verified"]:
            continue
        if gst == "unverified" and row["gst_verified"]:
            continue
        if city and city not in dealer_city(row).lower():
            continue
        if state and state not in dealer_state(row).lower():
            continue
        if flag == "recently_active":
            parsed = _parse(row.get("last_active"))
            if parsed is None or parsed < now - timedelta(days=7):
                continue
        if flag == "inactive" and not inactive_for(row, 7):
            continue
        if platform and platform not in row["platforms"]:
            continue
        if version and version != row["app_version"]:
            continue
        if flag == "verified" and not row["gst_verified"]:
            continue
        if flag == "unverified" and row["gst_verified"]:
            continue
        if flag == "recent":
            created = _parse(row.get("created_at"))
            if created is None or created < now - timedelta(days=7):
                continue
        if flag == "no_stock" and row["stock_count"]:
            continue
        if flag == "no_requirements" and row["requirements_count"]:
            continue
        if flag == "inactive_7" and not inactive_for(row, 7):
            continue
        if flag == "inactive_30" and not inactive_for(row, 30):
            continue
        if flag == "warned" and not row["warning_count"]:
            continue
        if flag == "suspended" and row["status"] == 1:
            continue
        application = _text(args.get("application") or args.get("approval"))
        row_application = _text(row.get("application_status"))
        if application == "pending" and not (row_application in {"pending", ""} and row["status"] != 1):
            continue
        if application == "approved" and row["status"] != 1:
            continue
        if application == "rejected" and row_application != "rejected":
            continue
        if application == "suspended" and not (row_application == "suspended" or (row["status"] != 1 and row_application not in {"pending", "rejected", "information_requested"})):
            continue
        preset = _text(args.get("range") or args.get("preset"))
        if preset:
            window_start, window_end = date_window(preset, _text(args.get("start")), _text(args.get("end")))
            field = _text(args.get("date_field") or "created_at")
            if not _in_window(row.get(field), window_start, window_end):
                continue
        filtered.append(row)

    sort = _text(args.get("sort") or "shop_name")
    reverse = _text(args.get("dir")) == "desc"
    filtered.sort(key=lambda row: _text(row.get(sort)).lower() if isinstance(row.get(sort), str) else row.get(sort) or 0, reverse=reverse)
    return filtered


def records_in_range(rows: list, args: dict | None = None, field: str = "created_at") -> list:
    args = args or {}
    preset = _text(args.get("range") or args.get("preset"))
    if not preset:
        return rows
    window_start, window_end = date_window(preset, _text(args.get("start")), _text(args.get("end")))
    date_field = _text(args.get("date_field") or field)
    filtered = []
    for row in rows:
        stamp = row.get(date_field) or row.get("listed_on") or row.get("created_at") or row.get("created")
        if _in_window(stamp, window_start, window_end):
            filtered.append(row)
    return filtered


def paginate(rows: list, page: int, size: int = 50) -> tuple[list, int, int]:
    page = max(1, int(page or 1))
    size = min(100, max(10, int(size or 50)))
    total = len(rows)
    start = (page - 1) * size
    return rows[start : start + size], total, page


def _count_window(rows, field, start, end) -> int | None:
    known = 0
    matched = 0
    for row in rows:
        stamp = row.get(field) if isinstance(row, dict) else None
        if not stamp:
            continue
        known += 1
        if _in_window(stamp, start, end):
            matched += 1
    if known == 0:
        return None
    return matched


def _delta(current, previous) -> dict:
    if current is None or previous is None:
        return {"previous": previous, "change": None, "percent": None}
    change = int(current) - int(previous)
    percent = None if int(previous) == 0 else round((change / int(previous)) * 100, 1)
    return {"previous": int(previous), "change": change, "percent": percent}


def analytics(preset: str = "last_30", start: str = "", end: str = "") -> dict:
    cache_key = f"{_text(preset) or 'last_30'}|{_text(start)}|{_text(end)}"
    cached = _ANALYTICS_CACHE.get(cache_key)
    if cached and time.time() - float(cached[0]) < CACHE_SECONDS:
        return cached[1]
    data = _load_snapshot()
    window_start, window_end = date_window(preset, start, end)
    prev_start, prev_end = previous_window(preset, start, end)
    dealers = data["dealers"]
    enabled = sum(1 for row in dealers if row["status"] == 1)
    disabled = len(dealers) - enabled
    recently_active = 0
    last_active_known = 0
    for row in dealers:
        if row.get("last_active"):
            last_active_known += 1
            parsed = _parse(row.get("last_active"))
            if parsed and parsed >= _now() - timedelta(days=7):
                recently_active += 1
    new_today = 0
    created_known = 0
    today_start, today_end = date_window("today")
    for row in dealers:
        if row.get("created_at"):
            created_known += 1
            if _in_window(row.get("created_at"), today_start, today_end):
                new_today += 1

    def series(rows, field="created_at"):
        buckets: dict[str, int] = {}
        known = 0
        for row in rows:
            stamp = _stamp(row.get(field) or row.get("listed_on") or row.get("created"))
            if not stamp:
                continue
            known += 1
            if not _in_window(stamp, window_start, window_end):
                continue
            parsed = _parse(stamp)
            day = parsed.astimezone(IST).date().isoformat() if parsed else stamp[:10]
            buckets[day] = buckets.get(day, 0) + 1
        days = []
        chart_start = window_start
        chart_end = window_end
        if chart_start is None or chart_end is None:
            chart_start, chart_end = date_window("last_30")
        cursor = chart_start.astimezone(IST).date()
        last = chart_end.astimezone(IST).date()
        while cursor <= last:
            key = cursor.isoformat()
            days.append({"date": key, "count": buckets.get(key, 0)})
            cursor += timedelta(days=1)
        return {"available": known > 0, "points": days[-31:]}

    android = ios = 0
    versions: dict[str, int] = {}
    for row in data["tokens"]:
        platform = _text(row.get("platform")).lower() or "ios"
        if platform == "android":
            android += 1
        else:
            ios += 1
        version = _text(row.get("app_version")) or "Unknown"
        versions[version] = versions.get(version, 0) + 1

    support_volume = series(
        [row for row in data["messages"] if data["official_id"] in {_int(row.get("sender_id")), _int(row.get("receiver_id"))}]
    )
    cards = {
        "total_dealers": len(dealers),
        "active_accounts": enabled,
        "inactive_accounts": disabled,
        "new_registrations_today": new_today if created_known else None,
        "gst_verified": sum(1 for row in dealers if row["gst_verified"]),
        "pending_verifications": sum(1 for row in dealers if gst_is_open_queue(row)),
        "total_stock": sum(1 for row in data["products"] if _text(row.get("moderation_status")).lower() != "deleted"),
        "active_stock": data["active_stock"],
        "total_shorts": len(data["shorts"]),
        "active_requirements": data["active_requirements"],
        "unread_support": data["unread_support"],
        "open_support": data["open_support"],
        "reported_listings": data["reported"] if data["reported"] else None,
        "total_invoices": len(data["invoices"]),
        "recently_active_7d": recently_active if last_active_known else None,
    }
    products = data["products"]
    requirements = data["requirements"]
    shorts = data["shorts"]
    messages = data["messages"]
    warnings = data["warnings"]
    campaigns = []
    try:
        campaigns = [doc.to_dict() or {} for doc in firestore.client().collection("official_campaigns").stream()]
    except Exception:
        campaigns = []
    unique_active = _count_window(dealers, "last_active", window_start, window_end)
    logged_in = _count_window(dealers, "last_login", window_start, window_end)
    pending_approvals = sum(
        1
        for row in dealers
        if row["status"] != 1 and _text(row.get("application_status")) not in {"rejected", "suspended"}
    )
    period = {
        "new_registrations": _count_window(dealers, "created_at", window_start, window_end),
        "unique_active_users": unique_active,
        "users_logged_in": logged_in,
        "dealers_approved": _count_window(dealers, "approved_at", window_start, window_end),
        "dealers_rejected": _count_window(dealers, "rejected_at", window_start, window_end),
        "gst_submissions": _count_window(dealers, "gst_submitted_at", window_start, window_end),
        "gst_approvals": _count_window(dealers, "gst_verified_at", window_start, window_end),
        "new_stock": _count_window(products, "created_at", window_start, window_end) if any(row.get("created_at") or row.get("listed_on") for row in products) else _count_window([{"created_at": row.get("listed_on")} for row in products], "created_at", window_start, window_end),
        "stock_changed": _count_window(products, "updated_at", window_start, window_end),
        "new_requirements": _count_window(requirements, "created_at", window_start, window_end),
        "shorts_uploaded": _count_window(shorts, "created_at", window_start, window_end),
        "messages_sent": _count_window(messages, "created_at", window_start, window_end),
        "support_started": _count_window(
            [{"created_at": (row or {}).get("created_at") or (row or {}).get("updated_at")} for row in (data.get("threads") or {}).values()],
            "created_at",
            window_start,
            window_end,
        ),
        "warnings_issued": _count_window(warnings, "created_at", window_start, window_end),
        "campaigns_sent": _count_window(campaigns, "created_at", window_start, window_end),
    }
    previous = {
        "new_registrations": _count_window(dealers, "created_at", prev_start, prev_end),
        "new_stock": _count_window(products, "created_at", prev_start, prev_end),
        "new_requirements": _count_window(requirements, "created_at", prev_start, prev_end),
        "messages_sent": _count_window(messages, "created_at", prev_start, prev_end),
    }
    comparisons = {key: _delta(period.get(key), previous.get(key)) for key in previous}
    payload = {
        "success": True,
        "cards": cards,
        "overall": {
            "total_dealers": cards["total_dealers"],
            "enabled_accounts": cards["active_accounts"],
            "disabled_accounts": cards["inactive_accounts"],
            "pending_approvals": pending_approvals,
            "gst_verified": cards["gst_verified"],
            "active_stock": cards["active_stock"],
        },
        "period": period,
        "comparisons": comparisons,
        "updated_at": datetime.now(IST).strftime("%d %b %Y, %I:%M %p IST"),
        "timezone": "Asia/Kolkata",
        "charts": {
            "registrations": series([{"created_at": row.get("created_at")} for row in dealers]),
            "stock": series(data["products"]),
            "requirements": series(data["requirements"]),
            "marketplace": series(data["products"] + data["requirements"] + data["shorts"]),
            "support": support_volume,
            "platforms": {"available": bool(data["tokens"]), "android": android, "ios": ios},
            "versions": {"available": bool(versions), "items": sorted(versions.items(), key=lambda item: item[1], reverse=True)[:8]},
        },
        "window": {"preset": preset, "start": _stamp(window_start), "end": _stamp(window_end)},
    }
    _ANALYTICS_CACHE[cache_key] = (time.time(), payload)
    return payload


def _search_dealers() -> list[dict]:
    now = time.time()
    if _SEARCH_CACHE["dealers"] is not None and now - float(_SEARCH_CACHE["at"] or 0) < CACHE_SECONDS:
        return _SEARCH_CACHE["dealers"]
    if _CACHE["payload"] is not None and now - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        _SEARCH_CACHE["dealers"] = _CACHE["payload"]["dealers"]
        _SEARCH_CACHE["at"] = now
        return _SEARCH_CACHE["dealers"]
    official_id = _official_id()
    rows = []
    for doc in firestore.client().collection("vendors").stream():
        vendor = doc.to_dict() or {}
        vendor_id = _int(vendor.get("id") or doc.id)
        if vendor_id <= 0 or vendor_id == official_id or _int(vendor.get("is_official")) == 1:
            continue
        rows.append(
            {
                "id": vendor_id,
                "shop_name": _text(vendor.get("shop_name")),
                "username": _text(vendor.get("username")),
                "mobile": _text(vendor.get("mobile")),
                "email": _text(vendor.get("email")),
                "location": dealer_city(vendor),
                "city": dealer_city(vendor),
                "state": dealer_state(vendor),
                "gstin": _text(vendor.get("gstin")),
                "gst_verified": _int(vendor.get("gst_verified")),
                **gst_index_fields(vendor),
                "status": _int(vendor.get("status")),
                "logo": _logo(vendor),
                "contact_person": dealer_owner(vendor),
                "application_status": _text(vendor.get("application_status")),
            }
        )
    _SEARCH_CACHE["dealers"] = rows
    _SEARCH_CACHE["at"] = now
    return rows


def dealer_suggest(query: str, limit: int = 600) -> dict:
    needle = _text(query)
    if needle == "":
        return {"success": True, "dealers": [], "total": 0}
    matched = [row for row in _search_dealers() if dealer_matches_query(row, needle)]
    rows = []
    for row in matched[: max(1, min(int(limit or 600), 600))]:
        rows.append(
            {
                "id": row["id"],
                "shop_name": row.get("shop_name") or row.get("username") or f"Dealer #{row['id']}",
                "username": row.get("username") or "",
                "contact_person": dealer_owner(row),
                "mobile": row.get("mobile") or "",
                "email": row.get("email") or "",
                "location": dealer_city(row),
                "state": dealer_state(row),
                "gstin": row.get("gstin") or "",
                "gst_verified": _int(row.get("gst_verified")),
                "status": _int(row.get("status")),
                "application_status": _text(row.get("application_status")),
                "logo": row.get("logo") or row.get("logo_url") or "",
            }
        )
    return {"success": True, "dealers": rows, "total": len(matched)}


def dealer_places() -> dict:
    states: dict[str, set[str]] = {}
    for row in _search_dealers():
        state = dealer_state(row)
        city = dealer_city(row)
        if not state and not city:
            continue
        key = state or "Unknown"
        states.setdefault(key, set())
        if city:
            states[key].add(city)
    payload = [
        {"state": state, "cities": sorted(cities, key=str.lower)}
        for state, cities in sorted(states.items(), key=lambda item: item[0].lower())
    ]
    return {"success": True, "states": payload}


def global_search(query: str, limit: int = 8) -> dict:
    needle = _text(query).lower()
    if len(needle) < 2:
        return {"success": True, "groups": []}
    groups = []

    dealers = []
    for row in _search_dealers():
        if not dealer_matches_query(row, needle):
            continue
        dealers.append(
            {
                "title": row["shop_name"] or row["username"],
                "subtitle": f"@{row['username']} · #{row['id']} · {row['location'] or 'India'} · {'Verified' if row['gst_verified'] else 'Unverified'} · {'Active' if row['status']==1 else 'Inactive'}",
                "logo": row["logo"],
                "url": f"/api/admin/dealers/{row['id']}",
                "message_url": f"/api/admin/official?dealer={row['id']}",
            }
        )
        if len(dealers) >= limit:
            break
    if dealers:
        groups.append({"label": "Dealers", "items": dealers})

    listings = []
    products = _SEARCH_CACHE.get("products")
    if products is None:
        if _CACHE["payload"] is not None and time.time() - float(_CACHE["at"] or 0) < CACHE_SECONDS:
            products = _CACHE["payload"]["products"]
        else:
            products = [(doc.to_dict() or {}) for doc in firestore.client().collection("products").stream()]
        _SEARCH_CACHE["products"] = products
    for row in products:
        blob = " ".join([_text(row.get("product_name")), str(row.get("id") or ""), _text(row.get("vendor_name"))]).lower()
        if needle not in blob:
            continue
        listings.append(
            {
                "title": _text(row.get("product_name")) or f"Listing #{row.get('id')}",
                "subtitle": f"Listing #{row.get('id')} · {_text(row.get('vendor_name'))}",
                "url": f"/api/admin/products/{int(row.get('id') or 0)}",
            }
        )
        if len(listings) >= limit:
            break
    if listings:
        groups.append({"label": "Stock", "items": listings})

    requirements = []
    requirement_rows = []
    if _CACHE["payload"] is not None and time.time() - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        requirement_rows = _CACHE["payload"]["requirements"]
    for row in requirement_rows:
        blob = " ".join([_text(row.get("title") or row.get("product_name") or row.get("requirement")), str(row.get("id") or "")]).lower()
        if needle not in blob:
            continue
        requirements.append(
            {
                "title": _text(row.get("title") or row.get("product_name") or f"Requirement #{row.get('id')}"),
                "subtitle": f"Requirement #{row.get('id')}",
                "url": "/api/admin/requirements_list",
            }
        )
        if len(requirements) >= limit:
            break
    if requirements:
        groups.append({"label": "Requirements", "items": requirements})

    invoices = []
    invoice_rows = []
    if _CACHE["payload"] is not None and time.time() - float(_CACHE["at"] or 0) < CACHE_SECONDS:
        invoice_rows = _CACHE["payload"]["invoices"]
    for row in invoice_rows:
        blob = " ".join([_text(row.get("invoice_number")), str(row.get("id") or ""), _text(row.get("vendor_name"))]).lower()
        if needle not in blob:
            continue
        invoices.append(
            {
                "title": _text(row.get("invoice_number")) or f"Invoice #{row.get('id')}",
                "subtitle": _text(row.get("vendor_name")),
                "url": f"/api/admin/invoice/{int(row.get('id') or 0)}",
            }
        )
        if len(invoices) >= limit:
            break
    if invoices:
        groups.append({"label": "Invoices", "items": invoices})

    return {"success": True, "groups": groups, "query": query}


def dealer_records(dealer_id: int) -> dict:
    dealer_id = int(dealer_id)
    dealer = dealer_by_id(dealer_id)
    client = firestore.client()
    products = [(doc.to_dict() or {}) for doc in client.collection("products").where("vendor_id", "==", dealer_id).stream()]
    requirements = [(doc.to_dict() or {}) for doc in client.collection("requirements").where("vendor_id", "==", dealer_id).stream()]
    shorts = [(doc.to_dict() or {}) for doc in client.collection("shorts").where("vendor_id", "==", dealer_id).stream()]
    invoices = [(doc.to_dict() or {}) for doc in client.collection("invoices").where("vendor_id", "==", dealer_id).stream()]
    official_id = _official_id()
    official = []
    peer = []
    seen = set()
    for field in ("sender_id", "receiver_id"):
        for doc in client.collection("messages").where(field, "==", dealer_id).stream():
            row = doc.to_dict() or {}
            message_id = _int(row.get("id") or doc.id)
            if message_id in seen:
                continue
            seen.add(message_id)
            sender = _int(row.get("sender_id"))
            receiver = _int(row.get("receiver_id"))
            if official_id in {sender, receiver}:
                official.append(row)
            else:
                peer.append(row)
    official.sort(key=lambda row: _stamp(row.get("created_at")))
    warnings = [(doc.to_dict() or {}) for doc in client.collection("dealer_warnings").where("dealer_id", "==", dealer_id).stream()]
    notes = []
    for doc in firestore.client().collection("admin_notes").where("dealer_id", "==", int(dealer_id)).stream():
        notes.append(doc.to_dict() or {})
    notes.sort(key=lambda row: _stamp(row.get("created_at")), reverse=True)
    timeline = []
    if dealer and dealer.get("created_at"):
        timeline.append({"at": dealer["created_at"], "label": "Dealer registered"})
    for row in products:
        timeline.append({"at": _stamp(row.get("created_at")), "label": f"Uploaded stock #{row.get('id')} {_text(row.get('product_name'))}"})
    for row in requirements:
        timeline.append({"at": _stamp(row.get("created_at")), "label": f"Posted requirement #{row.get('id')}"})
    for row in warnings:
        timeline.append({"at": _stamp(row.get("created_at")), "label": f"Warning: {_text(row.get('level'))} · {_text(row.get('category'))}"})
    for row in official[-20:]:
        who = "Official message" if _int(row.get("sender_id")) == official_id else "Dealer support message"
        timeline.append({"at": _stamp(row.get("created_at")), "label": who})
    timeline = [item for item in timeline if item.get("at")]
    timeline.sort(key=lambda item: item["at"], reverse=True)
    return {
        "dealer": dealer,
        "products": products,
        "requirements": requirements,
        "shorts": shorts,
        "invoices": invoices,
        "official": official,
        "peer": peer,
        "warnings": warnings,
        "notes": notes,
        "timeline": timeline[:80],
    }
