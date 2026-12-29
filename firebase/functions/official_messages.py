from __future__ import annotations

import hashlib
import json
import secrets
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timedelta, timezone

from firebase_admin import firestore

from official_account import (
    OFFICIAL_LOGO,
    OFFICIAL_SHOP_NAME,
    ensure_official_account,
    official_vendor_id,
    set_thread_settings,
)

TEMPLATES = {
    "listing_removed": {
        "title": "Listing removed",
        "body_en": (
            'Hello {dealerName},\n\nYour listing "{productName}" has been removed from My Laptop Market.\n\n'
            "Reason: {reason}\n\nPlease review our listing guidelines before uploading again.\n\nTeam My Laptop Market"
        ),
        "body_hi": (
            'नमस्ते {dealerName},\n\nआपकी लिस्टिंग "{productName}" My Laptop Market से हटा दी गई है।\n\n'
            "कारण: {reason}\n\nदोबारा अपलोड करने से पहले लिस्टिंग दिशानिर्देश देखें।\n\nTeam My Laptop Market"
        ),
    },
    "listing_updated": {
        "title": "Listing updated",
        "body_en": (
            'Hello {dealerName},\n\nYour listing "{productName}" has been updated by our moderation team.\n\n'
            "Changes: {changes}\n\nYou can review the updated listing in your profile.\n\nTeam My Laptop Market"
        ),
        "body_hi": (
            'नमस्ते {dealerName},\n\nआपकी लिस्टिंग "{productName}" हमारी मॉडरेशन टीम ने अपडेट की है।\n\n'
            "बदलाव: {changes}\n\nअपडेटेड लिस्टिंग अपनी प्रोफ़ाइल में देख सकते हैं।\n\nTeam My Laptop Market"
        ),
    },
    "welcome": {
        "title": "Welcome",
        "body_en": (
            "Welcome to My Laptop Market!\n\nStart uploading your stock, post your buying requirements "
            "and connect with dealers across India.\n\nTeam My Laptop Market"
        ),
        "body_hi": (
            "My Laptop Market में आपका स्वागत है!\n\nअपना स्टॉक अपलोड करें, खरीद आवश्यकताएँ पोस्ट करें "
            "और भारत भर के डीलरों से जुड़ें।\n\nTeam My Laptop Market"
        ),
    },
    "first_stock": {
        "title": "Upload your first stock",
        "body_en": "Hello {dealerName},\n\nUpload your first stock so other dealers can find {businessName} on My Laptop Market.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nMy Laptop Market पर {businessName} दिखने के लिए अपना पहला स्टॉक अपलोड करें।\n\nTeam My Laptop Market",
    },
    "first_requirement": {
        "title": "Post your first requirement",
        "body_en": "Hello {dealerName},\n\nPost your first buying requirement so dealers can send matching stock.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nअपनी पहली खरीद आवश्यकता पोस्ट करें ताकि डीलर मैचिंग स्टॉक भेज सकें।\n\nTeam My Laptop Market",
    },
    "complete_profile": {
        "title": "Complete your profile",
        "body_en": "Hello {dealerName},\n\nPlease complete the {businessName} profile so buyers can trust your shop.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nकृपया {businessName} प्रोफ़ाइल पूरी करें ताकि खरीदार आपकी दुकान पर भरोसा कर सकें।\n\nTeam My Laptop Market",
    },
    "complete_gst": {
        "title": "Complete GST verification",
        "body_en": "Hello {dealerName},\n\nComplete GST verification for {businessName} to show the verified badge.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nवेरिफाइड बैज के लिए {businessName} का GST सत्यापन पूरा करें।\n\nTeam My Laptop Market",
    },
    "first_warning": {
        "title": "First warning",
        "body_en": "Hello {dealerName},\n\nThis is a first warning regarding {reason}. Listing {listingId} {productName}.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nयह {reason} के संबंध में पहली चेतावनी है। लिस्टिंग {listingId} {productName}।\n\nTeam My Laptop Market",
    },
    "final_warning": {
        "title": "Final warning",
        "body_en": "Hello {dealerName},\n\nThis is a final warning regarding {reason}. Please correct this immediately.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nयह {reason} के संबंध में अंतिम चेतावनी है। कृपया इसे तुरंत ठीक करें।\n\nTeam My Laptop Market",
    },
    "new_feature": {
        "title": "New application feature",
        "body_en": "Hello {dealerName},\n\nA new feature is now available in My Laptop Market.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nMy Laptop Market में एक नई सुविधा उपलब्ध है।\n\nTeam My Laptop Market",
    },
    "maintenance": {
        "title": "Scheduled maintenance",
        "body_en": "Hello {dealerName},\n\nMy Laptop Market will be under scheduled maintenance. Thank you for your patience.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nMy Laptop Market निर्धारित रखरखाव में रहेगा। आपके धैर्य के लिए धन्यवाद।\n\nTeam My Laptop Market",
    },
    "support_ack": {
        "title": "Support acknowledgement",
        "body_en": "Hello {dealerName},\n\nWe received your message and our support team will reply shortly.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nहमें आपका संदेश मिल गया है। हमारी सपोर्ट टीम जल्द जवाब देगी।\n\nTeam My Laptop Market",
    },
    "support_resolved": {
        "title": "Support resolved",
        "body_en": "Hello {dealerName},\n\nYour support conversation has been marked resolved. Reply anytime if you still need help.\n\nTeam My Laptop Market",
        "body_hi": "नमस्ते {dealerName},\n\nआपकी सपोर्ट बातचीत हल चिह्नित की गई है। मदद चाहिए तो कभी भी जवाब दें।\n\nTeam My Laptop Market",
    },
    "app_update": {
        "title": "Your marketplace just got better!",
        "body_en": "Update My Laptop Market to enjoy the latest features, performance improvements and bug fixes.",
        "body_hi": "नवीनतम सुविधाओं, बेहतर प्रदर्शन और सुधारों के लिए My Laptop Market अपडेट करें।",
        "cta": "Update Now",
    },
    "discover_features": {
        "title": "Discover our latest features!",
        "body_en": "Explore new ways to showcase your stock and connect with buyers on My Laptop Market.",
        "body_hi": "My Laptop Market पर अपना स्टॉक दिखाने और खरीदारों से जुड़ने के नए तरीके देखें।",
        "cta": "Explore Now",
    },
    "stock_reminder": {
        "title": "Have stock ready to sell?",
        "body_en": "Upload your latest inventory and connect with dealers across India.",
        "body_hi": "अपना नया स्टॉक अपलोड करें और भारत भर के डीलरों से जुड़ें।",
        "cta": "Upload Stock",
    },
    "shorts_promotion": {
        "title": "Showcase your stock with Shorts!",
        "body_en": "Upload a short video of your products and give buyers a closer look at your inventory.",
        "body_hi": "अपने उत्पादों का छोटा वीडियो अपलोड करें और खरीदारों को स्टॉक करीब से दिखाएँ।",
        "cta": "Upload Short",
    },
    "inactive_dealer": {
        "title": "We've missed you!",
        "body_en": "Discover the latest stock and buying requirements on My Laptop Market.",
        "body_hi": "My Laptop Market पर नया स्टॉक और खरीद आवश्यकताएँ देखें।",
        "cta": "Explore Market",
    },
}


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def _now_dt() -> datetime:
    return datetime.now(timezone.utc)


def templates() -> dict:
    stored = {}
    for doc in firestore.client().collection("official_templates").stream():
        stored[doc.id] = doc.to_dict() or {}
    items = []
    for key, value in TEMPLATES.items():
        row = dict(value)
        row.update(stored.get(key) or {})
        row["id"] = key
        items.append(row)
    for key, row in stored.items():
        if key not in TEMPLATES:
            item = dict(row)
            item["id"] = key
            items.append(item)
    return {"success": True, "data": items}


def save_template(template_id: str, body: dict) -> tuple[dict, int]:
    template_id = _text(template_id) or secrets.token_hex(4)
    firestore.client().collection("official_templates").document(template_id).set(
        {
            "title": _text(body.get("title")),
            "body_en": _text(body.get("body_en") or body.get("body")),
            "body_hi": _text(body.get("body_hi")),
            "updated_at": _now(),
        },
        merge=True,
    )
    return {"success": True, "message": "Template saved.", "id": template_id}, 200


def _vendor_rows() -> list[dict]:
    rows = []
    official_id = official_vendor_id()
    for doc in firestore.client().collection("vendors").stream():
        row = doc.to_dict() or {}
        vendor_id = int(row.get("id") or 0)
        if vendor_id <= 0 or vendor_id == official_id:
            continue
        if int(row.get("is_official") or 0) == 1:
            continue
        rows.append(row)
    return rows


def search_dealers(query: str = "") -> dict:
    needle = _text(query).lower()
    items = []
    for row in _vendor_rows():
        blob = " ".join(
            [
                _text(row.get("shop_name")),
                _text(row.get("username")),
                _text(row.get("id")),
                _text(row.get("mobile")),
                _text(row.get("email")),
            ]
        ).lower()
        if needle and needle not in blob:
            continue
        items.append(
            {
                "id": int(row.get("id") or 0),
                "shop_name": row.get("shop_name"),
                "username": row.get("username"),
                "mobile": row.get("mobile"),
                "email": row.get("email"),
                "location": row.get("location"),
                "state": row.get("state"),
                "gst_verified": int(row.get("gst_verified") or 0),
                "status": int(row.get("status") or 0),
            }
        )
    items.sort(key=lambda item: _text(item.get("shop_name")).lower())
    return {"success": True, "data": items[:200]}


def _place_list(value) -> list[str]:
    if isinstance(value, (list, tuple, set)):
        parts = [_text(item) for item in value]
    else:
        parts = [part.strip() for part in _text(value).split(",")]
    return [part.lower() for part in parts if part]


def _place_matches(needles: list[str], *values: str) -> bool:
    if not needles:
        return True
    haystack = " ".join(_text(value).lower() for value in values)
    return any(needle in haystack for needle in needles)


def _created_at(vendor: dict) -> str:
    return _text(vendor.get("created_at") or vendor.get("_created_at"))


def _promotional_allowed(vendor: dict, campaign_type: str) -> bool:
    if campaign_type in {"maintenance", "app_update"}:
        return True
    if vendor.get("promotional_opt_out") in {True, 1, "1", "true"}:
        return False
    prefs = vendor.get("notification_prefs") or {}
    if isinstance(prefs, dict) and prefs.get("promotional") is False:
        return False
    if isinstance(prefs, dict) and prefs.get("all") is False:
        return False
    return True


def resolve_recipients(body: dict) -> list[dict]:
    audience = _text(body.get("audience") or "individual")
    filters = body.get("filters") or []
    if isinstance(filters, str):
        filters = [part for part in filters.replace(" ", "").split(",") if part]
    filters = [_text(item) for item in filters if _text(item)]
    if audience and audience not in filters and audience not in {"individual", "selected"}:
        filters = [audience] + filters
    selected = body.get("dealer_ids") or body.get("vendor_ids") or []
    if isinstance(selected, str):
        selected = [part for part in selected.replace(" ", "").split(",") if part]
    selected_ids = {int(item) for item in selected if str(item).isdigit()}
    cities = _place_list(body.get("cities") or body.get("city"))
    states = _place_list(body.get("states") or body.get("state"))
    city = cities[0] if len(cities) == 1 else ""
    state = states[0] if len(states) == 1 else ""
    category = _text(body.get("category")).lower()
    campaign_type = _text(body.get("campaign_type"))
    products = {}
    requirements = {}
    shorts = {}
    platforms_by_vendor: dict[int, set[str]] = {}
    last_seen: dict[int, str] = {}
    outdated_ids = set()
    need_catalog = any(item in {"never_stock", "never_requirements", "never_shorts", "category"} or item.startswith("inactive_") for item in filters) or audience in {
        "never_stock",
        "never_requirements",
        "inactive",
    }
    if "outdated" in filters or audience == "outdated":
        try:
            from app_update import collect_outdated_targets, load_config

            outdated_ids = {int(item.get("vendor_id") or 0) for item in collect_outdated_targets(load_config(), True)}
        except Exception:
            outdated_ids = set()
    if need_catalog or any(item in {"android", "ios"} for item in filters) or audience in {"android", "ios"}:
        for doc in firestore.client().collection("products").stream():
            row = doc.to_dict() or {}
            vendor_id = int(row.get("vendor_id") or 0)
            products[vendor_id] = products.get(vendor_id, 0) + 1
        for doc in firestore.client().collection("requirements").stream():
            row = doc.to_dict() or {}
            vendor_id = int(row.get("vendor_id") or 0)
            requirements[vendor_id] = requirements.get(vendor_id, 0) + 1
        for doc in firestore.client().collection("shorts").stream():
            row = doc.to_dict() or {}
            vendor_id = int(row.get("vendor_id") or 0)
            shorts[vendor_id] = shorts.get(vendor_id, 0) + 1
        for doc in firestore.client().collection("vendor_push_tokens").stream():
            row = doc.to_dict() or {}
            vendor_id = int(row.get("vendor_id") or 0)
            platforms_by_vendor.setdefault(vendor_id, set()).add(_text(row.get("platform")).lower() or "ios")
            stamp = _text(row.get("updated_at") or row.get("created_at"))
            if stamp > last_seen.get(vendor_id, ""):
                last_seen[vendor_id] = stamp

    from admin_data import date_window, _in_window, _parse
    from datetime import datetime, timedelta, timezone

    now = datetime.now(timezone.utc)

    def inactive_for(vendor: dict, days: int) -> bool:
        stamp = _text(vendor.get("last_login") or vendor.get("last_seen") or vendor.get("last_active"))
        parsed = _parse(stamp)
        if parsed is None:
            return False
        return parsed < now - timedelta(days=days)

    rows = []
    seen = set()
    use_selected = audience in {"individual", "selected"} or (not filters and audience not in {"all", "test"})
    for vendor in _vendor_rows():
        vendor_id = int(vendor.get("id") or 0)
        if vendor_id in seen:
            continue
        status = int(vendor.get("status") or 0)
        gst = int(vendor.get("gst_verified") or 0) == 1
        if use_selected and vendor_id not in selected_ids:
            continue
        if audience == "test" or "test" in filters:
            if vendor_id not in set(_test_account_ids()):
                continue
        elif status != 1 and audience != "inactive":
            continue
        if not _promotional_allowed(vendor, campaign_type):
            continue
        matched = True
        active_filters = filters or ([audience] if audience not in {"individual", "selected", ""} else [])
        for item in active_filters:
            if item in {"all", "individual", "selected", "test"}:
                continue
            if item in {"gst_verified", "verified"} and not gst:
                matched = False
            elif item in {"non_verified", "unverified"} and gst:
                matched = False
            elif item == "never_stock" and products.get(vendor_id):
                matched = False
            elif item == "never_requirements" and requirements.get(vendor_id):
                matched = False
            elif item == "never_shorts" and shorts.get(vendor_id):
                matched = False
            elif item == "inactive" and status == 1:
                matched = False
            elif item == "inactive_7" and not inactive_for(vendor, 7):
                matched = False
            elif item == "inactive_15" and not inactive_for(vendor, 15):
                matched = False
            elif item == "inactive_30" and not inactive_for(vendor, 30):
                matched = False
            elif item in {"android", "ios"} and item not in (platforms_by_vendor.get(vendor_id) or set()):
                matched = False
            elif item == "outdated" and vendor_id not in outdated_ids:
                matched = False
            elif item == "city":
                if not _place_matches(cities, vendor.get("location"), vendor.get("city")):
                    matched = False
            elif item == "state":
                if not _place_matches(states, vendor.get("state"), vendor.get("state_name")):
                    matched = False
            elif item == "category":
                if not category:
                    matched = False
            elif item in {"registered_today", "registered_yesterday", "new"}:
                preset = "today" if item == "registered_today" else ("yesterday" if item == "registered_yesterday" else "last_7")
                start, end = date_window(preset)
                if not _in_window(_created_at(vendor), start, end):
                    matched = False
            elif item == "registered_range":
                start, end = date_window("custom", _text(body.get("registered_start") or body.get("start")), _text(body.get("registered_end") or body.get("end")))
                if not _in_window(_created_at(vendor), start, end):
                    matched = False
            if not matched:
                break
        if not matched:
            continue
        if cities and "city" not in active_filters and not _place_matches(cities, vendor.get("location"), vendor.get("city")):
            continue
        if states and "state" not in active_filters and not _place_matches(states, vendor.get("state"), vendor.get("state_name")):
            continue
        if audience == "city" and "city" not in active_filters and not cities and not states:
            continue
        seen.add(vendor_id)
        rows.append(vendor)
    return rows


def _test_account_ids() -> list[int]:
    snap = firestore.client().collection("settings").document("official_account").get()
    data = snap.to_dict() or {} if snap.exists else {}
    ids = []
    for item in data.get("test_vendor_ids") or []:
        if str(item).isdigit():
            ids.append(int(item))
    return ids


def save_test_accounts(ids) -> tuple[dict, int]:
    cleaned = []
    for item in ids or []:
        if str(item).isdigit():
            cleaned.append(int(item))
    firestore.client().collection("settings").document("official_account").set({"test_vendor_ids": cleaned}, merge=True)
    return {"success": True, "message": "Test accounts saved.", "data": cleaned}, 200


def preview_recipients(body: dict) -> dict:
    rows = resolve_recipients(body)
    needle = _text(body.get("q") or body.get("query")).lower()
    if needle:
        rows = [
            row
            for row in rows
            if needle in " ".join([_text(row.get("shop_name")), _text(row.get("username")), _text(row.get("id")), _text(row.get("location"))]).lower()
        ]
    return {
        "success": True,
        "count": len(rows),
        "data": [
            {
                "id": int(row.get("id") or 0),
                "shop_name": row.get("shop_name"),
                "username": row.get("username"),
                "location": row.get("location"),
                "state": row.get("state"),
            }
            for row in rows
        ],
    }


def _campaign_id() -> str:
    return datetime.now(timezone.utc).strftime("%Y%m%d%H%M%S") + secrets.token_hex(3)


def _idempotency_key(body: dict, admin: dict | None) -> str:
    raw = "|".join(
        [
            _text((admin or {}).get("admin_id")),
            _text(body.get("audience")),
            _text(body.get("body") or body.get("body_en")),
            _text(body.get("title")),
            ",".join(str(item) for item in (body.get("dealer_ids") or [])),
            _text(body.get("schedule_at")),
        ]
    )
    return hashlib.sha256(raw.encode("utf-8")).hexdigest()


def _recent_duplicate(key: str) -> dict | None:
    cutoff = time.time() - 120
    for doc in firestore.client().collection("official_campaigns").where("idempotency_key", "==", key).limit(5).stream():
        row = doc.to_dict() or {}
        created = float(row.get("created_ts") or 0)
        if created >= cutoff and _text(row.get("status")) not in {"cancelled", "failed"}:
            row["id"] = row.get("id") or doc.id
            return row
    return None


CAMPAIGN_WORKER_URL = "https://api-cpdjr5brxa-el.a.run.app/api/internal/campaign-delivery"
CAMPAIGN_WORKER_SA = "260494254228-compute@developer.gserviceaccount.com"
CAMPAIGN_QUEUE = "mlm-listing-notifications"
CAMPAIGN_BATCH_SIZE = 40


def enqueue_campaign_worker(campaign_id: str = "") -> None:
    from google.cloud import tasks_v2

    client = tasks_v2.CloudTasksClient()
    parent = client.queue_path("mylaptopmarket-app", "asia-south1", CAMPAIGN_QUEUE)
    body = {"campaign_id": campaign_id} if campaign_id else {}
    client.create_task(
        parent=parent,
        task={
            "http_request": {
                "http_method": tasks_v2.HttpMethod.POST,
                "url": CAMPAIGN_WORKER_URL,
                "headers": {"Content-Type": "application/json"},
                "body": json.dumps(body).encode("utf-8"),
                "oidc_token": {
                    "service_account_email": CAMPAIGN_WORKER_SA,
                    "audience": CAMPAIGN_WORKER_URL,
                },
            }
        },
    )


def compose(req, admin: dict | None) -> tuple[dict, int]:
    ensure_official_account()
    body = _request_body(req)
    action = _text(body.get("action") or "send")
    audience = _text(body.get("audience") or "individual")
    broadcast_audiences = {
        "all",
        "gst_verified",
        "non_verified",
        "verified",
        "unverified",
        "never_stock",
        "never_requirements",
        "never_shorts",
        "inactive",
        "inactive_7",
        "inactive_15",
        "inactive_30",
        "city",
        "state",
        "android",
        "ios",
        "outdated",
        "registered_today",
        "registered_yesterday",
        "new",
        "registered_range",
        "category",
    }
    filters = body.get("filters") or []
    if isinstance(filters, str):
        filters = [part for part in filters.replace(" ", "").split(",") if part]
    if audience in broadcast_audiences or any(_text(item) in broadcast_audiences for item in filters) or audience == "all":
        if action == "send" and not body.get("confirm_broadcast"):
            return {"success": False, "message": "Confirm this broadcast before sending."}, 422
    recipients = resolve_recipients(body)
    if action != "draft" and not recipients:
        return {"success": False, "message": "Select at least one dealer."}, 422
    text = _text(body.get("body") or body.get("body_en"))
    if action != "draft" and text == "":
        return {"success": False, "message": "Message body is required."}, 422

    key = _text(body.get("idempotency_key")) or _idempotency_key(body, admin)
    existing = _recent_duplicate(key) if action == "send" else None
    if existing:
        if _text(existing.get("status")) in {"queued", "sending"}:
            try:
                enqueue_campaign_worker(_text(existing.get("id")))
            except Exception:
                pass
        return {
            "success": True,
            "duplicate": True,
            "message": "Campaign submitted successfully.",
            "data": existing,
            "recipient_count": int(existing.get("recipient_count") or 0),
        }, 200

    campaign_id = _campaign_id()
    schedule_at = _text(body.get("schedule_at"))
    status = "draft" if action == "draft" else ("scheduled" if action == "schedule" or schedule_at else "queued")
    if action == "test":
        body["audience"] = "test"
        recipients = resolve_recipients(body)
        if not recipients:
            return {"success": False, "message": "Add test accounts before sending a test message."}, 422
        status = "queued"

    attachments = _store_attachments(req)
    campaign = {
        "id": campaign_id,
        "title": _text(body.get("title")),
        "body_en": text,
        "body_hi": _text(body.get("body_hi")),
        "audience": audience if action != "test" else "test",
        "dealer_ids": [int(row.get("id") or 0) for row in recipients],
        "recipient_count": len(recipients),
        "image_url": attachments.get("image_url") or _text(body.get("image_url")),
        "pdf_url": attachments.get("pdf_url") or _text(body.get("pdf_url")),
        "app_link": _text(body.get("app_link")),
        "website_link": _text(body.get("website_link")),
        "banner_url": _text(body.get("banner_url") or body.get("image_url")),
        "action": _text(body.get("cta") or body.get("action_button")),
        "campaign_type": _text(body.get("campaign_type")),
        "internal_name": _text(body.get("internal_name") or body.get("title")),
        "delivery_method": _text(body.get("delivery_method") or ("both" if body.get("send_push", True) else "in_app")),
        "filters": filters if isinstance(filters, list) else [],
        "product_id": int(body.get("product_id") or 0) if str(body.get("product_id") or "").isdigit() else 0,
        "send_push": _text(body.get("delivery_method")) != "in_app" and bool(body.get("send_push", True)),
        "send_in_app": _text(body.get("delivery_method")) != "push",
        "allow_replies": bool(body.get("allow_replies", True)),
        "status": status,
        "schedule_at": schedule_at,
        "created_at": _now(),
        "created_ts": time.time(),
        "admin_id": int((admin or {}).get("admin_id") or 0),
        "admin_username": _text((admin or {}).get("username")),
        "idempotency_key": key,
        "sent": 0,
        "failed": 0,
        "delivered": 0,
        "read": 0,
        "replies": 0,
    }
    firestore.client().collection("official_campaigns").document(campaign_id).set(campaign)
    from moderation import audit

    audit(admin, action, "official_campaign", campaign_id, {"audience": campaign["audience"], "recipients": len(recipients)})
    if status == "queued":
        try:
            enqueue_campaign_worker(campaign_id)
        except Exception:
            campaign["queue_error"] = "Worker enqueue failed; the scheduled worker will retry."
            firestore.client().collection("official_campaigns").document(campaign_id).set(
                {"queue_error": campaign["queue_error"]},
                merge=True,
            )
    return {
        "success": True,
        "message": (
            "Draft saved."
            if status == "draft"
            else ("Message scheduled." if status == "scheduled" else "Campaign submitted successfully.")
        ),
        "data": campaign,
        "recipient_count": len(recipients),
    }, 200


def _request_body(req) -> dict:
    body = {}
    if getattr(req, "form", None):
        body.update({key: req.form.get(key) for key in req.form})
        if "dealer_ids" in req.form:
            body["dealer_ids"] = req.form.getlist("dealer_ids") if hasattr(req.form, "getlist") else req.form.get("dealer_ids")
        body["confirm_broadcast"] = req.form.get("confirm_broadcast") in {"1", "true", "on", "yes"}
        body["send_push"] = req.form.get("send_push") in {"1", "true", "on", "yes", None} or req.form.get("send_push") == "1"
        if "send_push" in req.form:
            body["send_push"] = req.form.get("send_push") in {"1", "true", "on", "yes"}
        if "allow_replies" in req.form:
            body["allow_replies"] = req.form.get("allow_replies") in {"1", "true", "on", "yes"}
        else:
            body["allow_replies"] = True
    json_body = req.get_json(silent=True) if hasattr(req, "get_json") else None
    if isinstance(json_body, dict):
        body.update(json_body)
    return body


def _store_attachments(req) -> dict:
    result = {}
    files = getattr(req, "files", None) or {}
    image = files.get("image") if files else None
    pdf = files.get("pdf") if files else None
    if image and getattr(image, "filename", ""):
        from products_write import _save_image

        url, error = _save_image(image, folder="official")
        if not error:
            result["image_url"] = url
    if pdf and getattr(pdf, "filename", ""):
        url, error = _save_pdf(pdf)
        if not error:
            result["pdf_url"] = url
    return result


def _save_pdf(upload) -> tuple[str | None, str | None]:
    from products_write import _bucket, _file_name

    name = _file_name(upload.filename or "")
    if not name.lower().endswith(".pdf"):
        return None, "Upload a PDF file."
    data = upload.read()
    if len(data) > 8 * 1024 * 1024:
        return None, "PDF must be 8 MB or smaller."
    stored = f"{int(time.time())}_{secrets.token_hex(6)}.pdf"
    blob = _bucket().blob(f"official/{stored}")
    blob.upload_from_string(data, content_type="application/pdf")
    return f"https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/official/{stored}", None


def process_due() -> int:
    processed = 0
    now = _now()
    for doc in firestore.client().collection("official_campaigns").where("status", "==", "scheduled").stream():
        row = doc.to_dict() or {}
        when = _text(row.get("schedule_at")).replace("T", " ")[:19]
        due = False
        if when:
            try:
                from datetime import timedelta

                ist = timezone(timedelta(hours=5, minutes=30))
                scheduled = datetime.strptime(when[:16], "%Y-%m-%d %H:%M").replace(tzinfo=ist)
                due = scheduled <= datetime.now(ist)
            except ValueError:
                due = when <= now
        if due:
            doc.reference.set({"status": "queued", "queued_at": _now()}, merge=True)
            process_campaign(doc.id)
            processed += 1
    for status_name in ("queued", "sending"):
        for doc in firestore.client().collection("official_campaigns").where("status", "==", status_name).stream():
            process_campaign(doc.id)
            processed += 1
    for status_name in ("sent", "partial", "failed"):
        for doc in firestore.client().collection("official_campaigns").where("status", "==", status_name).stream():
            row = doc.to_dict() or {}
            if int(row.get("failed") or 0) <= 0 and status_name != "failed":
                continue
            if int(row.get("retry_count") or 0) >= 3:
                continue
            _retry_failed(doc.id)
            processed += 1
    return processed


def _retry_failed(campaign_id: str) -> None:
    ref = firestore.client().collection("official_campaigns").document(campaign_id)
    campaign = ref.get().to_dict() or {}
    official_id = official_vendor_id()
    retried = 0
    for doc in firestore.client().collection("official_deliveries").where("campaign_id", "==", campaign_id).stream():
        row = doc.to_dict() or {}
        if _text(row.get("status")) != "failed":
            continue
        dealer_id = int(row.get("dealer_id") or 0)
        if _deliver_with_retry(official_id, dealer_id, campaign):
            retried += 1
    failed = 0
    sent = 0
    for doc in firestore.client().collection("official_deliveries").where("campaign_id", "==", campaign_id).stream():
        status = _text((doc.to_dict() or {}).get("status"))
        if status == "failed":
            failed += 1
        elif status in {"sent", "delivered", "read"}:
            sent += 1
    final_status = "sent"
    if failed and sent:
        final_status = "partial"
    elif failed and not sent:
        final_status = "failed"
    ref.update(
        {
            "status": final_status,
            "sent": sent,
            "failed": failed,
            "retry_count": int(campaign.get("retry_count") or 0) + 1,
            "retried_at": _now(),
        }
    )


def _claim_campaign(campaign_id: str) -> dict | None:
    ref = firestore.client().collection("official_campaigns").document(campaign_id)

    @firestore.transactional
    def claim(transaction):
        snap = ref.get(transaction=transaction)
        if not snap.exists:
            return None
        row = snap.to_dict() or {}
        status = _text(row.get("status"))
        if status in {"sent", "partial", "failed", "cancelled", "draft", "scheduled"}:
            return None
        started = float(row.get("worker_started_ts") or 0)
        if status == "sending" and started and time.time() - started < 150:
            return None
        transaction.set(
            ref,
            {"status": "sending", "started_at": row.get("started_at") or _now(), "worker_started_ts": time.time()},
            merge=True,
        )
        row["status"] = "sending"
        return row

    return claim(firestore.client().transaction())


def _delivery_done(campaign_id: str, dealer_id: int) -> bool:
    snap = firestore.client().collection("official_deliveries").document(f"{campaign_id}_{dealer_id}").get()
    return snap.exists and _text((snap.to_dict() or {}).get("status")) in {"sent", "delivered", "read"}


def _deliver_with_retry(official_id: int, dealer_id: int, campaign: dict) -> bool:
    last_error = None
    for attempt in range(3):
        try:
            _deliver_one(official_id, dealer_id, campaign)
            return True
        except Exception as error:
            last_error = error
            time.sleep(0.2 * (attempt + 1))
    firestore.client().collection("official_deliveries").document(f"{campaign.get('id')}_{dealer_id}").set(
        {
            "campaign_id": campaign.get("id"),
            "dealer_id": dealer_id,
            "status": "failed",
            "error": _text(last_error)[:180],
            "updated_at": _now(),
        },
        merge=True,
    )
    return False


def process_campaign(campaign_id: str, limit: int = CAMPAIGN_BATCH_SIZE) -> dict:
    campaign = _claim_campaign(campaign_id)
    if not campaign:
        return {"success": True, "skipped": True}
    official_id = official_vendor_id()
    dealer_ids = [int(item) for item in (campaign.get("dealer_ids") or []) if str(item).isdigit()]
    pending = [dealer_id for dealer_id in dealer_ids if not _delivery_done(campaign_id, dealer_id)]
    batch_ids = pending[: max(1, int(limit or CAMPAIGN_BATCH_SIZE))]
    sent = int(campaign.get("sent") or 0)
    failed = int(campaign.get("failed") or 0)
    if batch_ids:
        with ThreadPoolExecutor(max_workers=min(8, len(batch_ids))) as pool:
            futures = {pool.submit(_deliver_with_retry, official_id, dealer_id, campaign): dealer_id for dealer_id in batch_ids}
            for future in as_completed(futures):
                if future.result():
                    sent += 1
                else:
                    failed += 1
    sent, failed, remaining = _campaign_progress(campaign_id, dealer_ids)
    ref = firestore.client().collection("official_campaigns").document(campaign_id)
    if remaining:
        ref.set(
            {
                "status": "sending",
                "sent": sent,
                "failed": failed,
                "worker_started_ts": 0,
                "updated_at": _now(),
            },
            merge=True,
        )
        try:
            enqueue_campaign_worker(campaign_id)
        except Exception:
            pass
        return {"success": True, "status": "sending", "sent": sent, "failed": failed, "remaining": remaining}
    final_status = "sent"
    if failed and sent:
        final_status = "partial"
    elif failed and not sent:
        final_status = "failed"
    ref.set(
        {
            "status": final_status,
            "sent": sent,
            "failed": failed,
            "finished_at": _now(),
            "updated_at": _now(),
            "worker_started_ts": 0,
        },
        merge=True,
    )
    return {"success": True, "status": final_status, "sent": sent, "failed": failed, "remaining": 0}


def _campaign_progress(campaign_id: str, dealer_ids: list[int]) -> tuple[int, int, int]:
    sent = failed = remaining = 0
    for dealer_id in dealer_ids:
        snap = firestore.client().collection("official_deliveries").document(f"{campaign_id}_{dealer_id}").get()
        status = _text((snap.to_dict() or {}).get("status")) if snap.exists else ""
        if status in {"sent", "delivered", "read"}:
            sent += 1
        elif status == "failed":
            failed += 1
        else:
            remaining += 1
    return sent, failed, remaining


def process_campaign_jobs(campaign_id: str = "") -> dict:
    if campaign_id:
        return process_campaign(campaign_id)
    processed = process_due()
    return {"success": True, "processed": processed}


def _language(vendor: dict) -> str:
    language = _text(vendor.get("app_language")).lower()
    return "hi" if language.startswith("hi") else "en"


def _render_body(campaign: dict, vendor: dict) -> str:
    language = _language(vendor)
    body = _text(campaign.get("body_hi") if language == "hi" and campaign.get("body_hi") else campaign.get("body_en"))
    title = _text(campaign.get("title"))
    values = {
        "dealerName": _text(vendor.get("contact_person") or vendor.get("shop_name")),
        "businessName": _text(vendor.get("shop_name")),
        "city": _text(vendor.get("location") or vendor.get("city")),
        "appVersion": _text(vendor.get("app_version")),
    }
    for key, value in values.items():
        body = body.replace("{" + key + "}", value)
        title = title.replace("{" + key + "}", value)
    parts = []
    if title:
        parts.append(title)
    parts.append(body)
    if campaign.get("action"):
        parts.append(_text(campaign.get("action")))
    if campaign.get("app_link"):
        parts.append(_text(campaign.get("app_link")))
    if campaign.get("website_link"):
        parts.append(_text(campaign.get("website_link")))
    if campaign.get("product_id"):
        parts.append(f"Listing #{int(campaign.get('product_id'))}")
    if campaign.get("image_url"):
        parts.append(_text(campaign.get("image_url")))
    if campaign.get("pdf_url"):
        parts.append(_text(campaign.get("pdf_url")))
    if not campaign.get("allow_replies", True):
        parts.append("This announcement is read-only.")
    return "\n\n".join(part for part in parts if part)


def _deliver_one(official_id: int, dealer_id: int, campaign: dict) -> None:
    delivery_ref = firestore.client().collection("official_deliveries").document(f"{campaign.get('id')}_{dealer_id}")
    existing = delivery_ref.get()
    if existing.exists and _text((existing.to_dict() or {}).get("status")) in {"sent", "delivered", "read"}:
        return
    vendor_snap = firestore.client().collection("vendors").document(str(dealer_id)).get()
    vendor = vendor_snap.to_dict() or {} if vendor_snap.exists else {}
    text = _render_body(campaign, vendor)
    from messages import send_official_message

    send_in_app = campaign.get("send_in_app", True)
    if send_in_app is False or _text(campaign.get("delivery_method")) == "push":
        from notification_engine import deliver, _language, _prefs

        prefs = _prefs(vendor)
        title = _text(campaign.get("title")) or "My Laptop Market"
        body = text
        if not prefs.get("message_previews", True):
            body = "नया संदेश" if _language(vendor) == "hi" else "New message"
        deliver(
            dealer_id,
            "chat",
            title,
            body,
            "campaign",
            {"target_id": _text(campaign.get("app_link") or campaign.get("action")), "target_name": title, "campaign_id": campaign.get("id")},
            event_id=f"campaign-{campaign.get('id')}-{dealer_id}",
            allow_quiet=True,
        )
        delivery_ref.set(
            {
                "campaign_id": campaign.get("id"),
                "dealer_id": dealer_id,
                "status": "sent",
                "push_accepted": True,
                "updated_at": _now(),
            }
        )
        return

    payload, status = send_official_message(
        official_id,
        dealer_id,
        text,
        extra={
            "title": campaign.get("title"),
            "image_url": campaign.get("banner_url") or campaign.get("image_url"),
            "pdf_url": campaign.get("pdf_url"),
            "app_link": campaign.get("app_link"),
            "website_link": campaign.get("website_link"),
            "action": campaign.get("action"),
            "product_id": campaign.get("product_id") or None,
            "campaign_id": campaign.get("id"),
            "allow_replies": bool(campaign.get("allow_replies", True)),
            "official": 1,
        },
        send_push=bool(campaign.get("send_push", True)),
    )
    if status >= 400 or not payload.get("success"):
        raise RuntimeError(payload.get("message") or "send failed")
    set_thread_settings(dealer_id, bool(campaign.get("allow_replies", True)), _text(campaign.get("id")))
    delivery_ref.set(
        {
            "campaign_id": campaign.get("id"),
            "dealer_id": dealer_id,
            "message_id": (payload.get("message") or {}).get("id"),
            "status": "sent",
            "updated_at": _now(),
        }
    )


def send_template_to_dealer(vendor_id: int, template_id: str, values: dict) -> None:
    if vendor_id <= 0:
        return
    ensure_official_account()
    catalog = {item["id"]: item for item in templates().get("data") or []}
    template = catalog.get(template_id) or TEMPLATES.get(template_id) or {}
    body_en = _text(template.get("body_en"))
    body_hi = _text(template.get("body_hi"))
    for key, value in (values or {}).items():
        body_en = body_en.replace("{" + key + "}", _text(value))
        body_hi = body_hi.replace("{" + key + "}", _text(value))
    compose_body = {
        "action": "send",
        "audience": "individual",
        "dealer_ids": [vendor_id],
        "title": template.get("title"),
        "body_en": body_en,
        "body_hi": body_hi,
        "send_push": True,
        "allow_replies": True,
        "confirm_broadcast": True,
    }

    class _Req:
        form = None
        files = None

        def get_json(self, silent=True):
            return compose_body

    compose(_Req(), {"admin_id": 0, "username": "system"})


def list_campaigns(status: str = "") -> dict:
    rows = []
    wanted = _text(status)
    grouped = {
        "queued": {"queued", "sending"},
        "sent": {"sent", "partial", "failed"},
    }
    for doc in firestore.client().collection("official_campaigns").stream():
        row = doc.to_dict() or {}
        current = _text(row.get("status"))
        if wanted and current != wanted and current not in grouped.get(wanted, set()):
            continue
        stats = campaign_stats(doc.id)
        row.update(stats)
        rows.append(row)
    rows.sort(key=lambda item: _text(item.get("created_at")), reverse=True)
    return {"success": True, "data": rows}


def campaign_stats(campaign_id: str) -> dict:
    sent = delivered = read = failed = 0
    for doc in firestore.client().collection("official_deliveries").where("campaign_id", "==", campaign_id).stream():
        row = doc.to_dict() or {}
        status = _text(row.get("status"))
        if status == "failed":
            failed += 1
            continue
        sent += 1
        message_id = row.get("message_id")
        if message_id:
            snap = firestore.client().collection("messages").document(str(message_id)).get()
            message = snap.to_dict() or {} if snap.exists else {}
            if int(message.get("delivered") or 0) == 1 or status in {"delivered", "read"}:
                delivered += 1
            if int(message.get("is_read") or 0) == 1 or status == "read":
                read += 1
    replies = 0
    official_id = official_vendor_id()
    campaign = firestore.client().collection("official_campaigns").document(campaign_id).get().to_dict() or {}
    for dealer_id in campaign.get("dealer_ids") or []:
        for doc in firestore.client().collection("messages").where("sender_id", "==", int(dealer_id)).stream():
            row = doc.to_dict() or {}
            if int(row.get("receiver_id") or 0) == official_id and _text(row.get("campaign_id")) == campaign_id:
                replies += 1
    return {
        "sent": sent,
        "delivered": delivered,
        "read": read,
        "failed": failed,
        "replies": replies,
        "eligible": int(campaign.get("recipient_count") or 0),
        "push_accepted": sent if campaign.get("send_push", True) else 0,
        "confirmed_deliveries": delivered,
        "opens": None,
        "action_clicks": None,
        "opt_outs": None,
        "delivery_note": "Push accepted by the provider is not confirmed device delivery. Opens and action clicks are shown only when tracked.",
    }


def cancel_campaign(campaign_id: str, admin: dict | None) -> tuple[dict, int]:
    ref = firestore.client().collection("official_campaigns").document(campaign_id)
    snap = ref.get()
    if not snap.exists:
        return {"success": False, "message": "Campaign not found"}, 404
    row = snap.to_dict() or {}
    if _text(row.get("status")) not in {"draft", "scheduled", "queued"}:
        return {"success": False, "message": "Only pending campaigns can be cancelled."}, 422
    ref.update({"status": "cancelled", "cancelled_at": _now()})
    from moderation import audit

    audit(admin, "cancel", "official_campaign", campaign_id, {})
    return {"success": True, "message": "Campaign cancelled."}, 200


_INBOX_CACHE: dict = {"at": 0.0, "payload": None}


def inbox() -> dict:
    now = time.time()
    if _INBOX_CACHE["payload"] is not None and now - float(_INBOX_CACHE["at"] or 0) < 8:
        return _INBOX_CACHE["payload"]
    official_id = official_vendor_id()
    from messages import conversations

    data = conversations(official_id)
    payload = {"success": True, "data": data.get("conversations") or [], "official_id": official_id}
    _INBOX_CACHE["at"] = now
    _INBOX_CACHE["payload"] = payload
    return payload


def thread(dealer_id: int, limit: int = 30, before_id: int = 0, mark_read: bool | None = None) -> dict:
    official_id = official_vendor_id()
    from messages import chat

    if mark_read is None:
        mark_read = before_id <= 0
    data = chat(official_id, dealer_id, limit=limit, before_id=before_id, mark_read=mark_read)
    return {
        "success": True,
        "data": data.get("messages") or [],
        "official_id": official_id,
        "dealer_id": dealer_id,
        "has_more": bool(data.get("has_more")),
    }


def reply(dealer_id: int, text: str, admin: dict | None, client_message_id: str = "") -> tuple[dict, int]:
    official_id = official_vendor_id()
    from messages import send_official_message

    payload, status = send_official_message(
        official_id,
        dealer_id,
        text,
        extra={"official": 1, "allow_replies": True, "client_message_id": client_message_id},
        send_push=True,
    )
    if status < 400 and payload.get("success"):
        _INBOX_CACHE["payload"] = None
        try:
            from moderation import audit

            audit(admin, "reply", "official_thread", dealer_id, {"client_message_id": client_message_id})
        except Exception:
            payload["audit_warning"] = "Message stored. Audit log will retry later."
    return payload, status


def reports(filters: dict | None = None) -> dict:
    filters = filters or {}
    campaigns = list_campaigns().get("data") or []
    totals = {
        "total_recipients": 0,
        "messages_sent": 0,
        "messages_delivered": 0,
        "messages_read": 0,
        "failed_deliveries": 0,
        "scheduled_messages": 0,
        "dealer_replies": 0,
    }
    rows = []
    for row in campaigns:
        if filters.get("status") and _text(row.get("status")) != _text(filters.get("status")):
            continue
        if filters.get("audience") and _text(row.get("audience")) != _text(filters.get("audience")):
            continue
        if filters.get("date") and not _text(row.get("created_at")).startswith(_text(filters.get("date"))):
            continue
        if filters.get("recipient"):
            wanted = _text(filters.get("recipient"))
            ids = [str(item) for item in (row.get("dealer_ids") or [])]
            if wanted not in ids:
                continue
        totals["total_recipients"] += int(row.get("recipient_count") or 0)
        totals["messages_sent"] += int(row.get("sent") or 0)
        totals["messages_delivered"] += int(row.get("delivered") or 0)
        totals["messages_read"] += int(row.get("read") or 0)
        totals["failed_deliveries"] += int(row.get("failed") or 0)
        totals["dealer_replies"] += int(row.get("replies") or 0)
        if _text(row.get("status")) == "scheduled":
            totals["scheduled_messages"] += 1
        rows.append(row)
    return {"success": True, "totals": totals, "data": rows, "logo": OFFICIAL_LOGO, "name": OFFICIAL_SHOP_NAME}


def mark_delivered_for_dealer(dealer_id: int) -> None:
    official_id = official_vendor_id()
    if official_id <= 0:
        return
    client = firestore.client()
    for doc in client.collection("messages").where("receiver_id", "==", int(dealer_id)).stream():
        row = doc.to_dict() or {}
        if int(row.get("sender_id") or 0) != official_id:
            continue
        if int(row.get("delivered") or 0) == 1:
            continue
        doc.reference.update({"delivered": 1, "delivered_at": _now()})
        campaign_id = _text(row.get("campaign_id"))
        if campaign_id:
            client.collection("official_deliveries").document(f"{campaign_id}_{dealer_id}").set(
                {"status": "delivered", "updated_at": _now()},
                merge=True,
            )
