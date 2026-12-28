from __future__ import annotations

import time

from firebase_admin import firestore

_OFFICIAL_ID = {"id": 0, "at": 0.0}
_ENSURED_AT = 0.0

OFFICIAL_USERNAME = "mylaptopmarket"
OFFICIAL_SHOP_NAME = "My Laptop Market"
OFFICIAL_LOGO = "https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png"
RESERVED_USERNAMES = {
    "mylaptopmarket",
    "mylaptopmarket_official",
    "my_laptop_market",
    "official",
    "admin",
    "support",
}
SETTINGS_DOC = "official_account"


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _dealer_logo(vendor: dict | None) -> str:
    from auth import uploaded_dealer_logo_url

    vendor = vendor or {}
    return uploaded_dealer_logo_url(vendor.get("logo_url") or vendor.get("logo"))


def reserved_username(username: str) -> bool:
    return _text(username).lower().lstrip("@") in RESERVED_USERNAMES


def is_official_vendor(vendor: dict | None) -> bool:
    if not isinstance(vendor, dict):
        return False
    return int(vendor.get("is_official") or 0) == 1


def official_public_fields(vendor: dict | None) -> dict:
    official = is_official_vendor(vendor)
    return {
        "is_official": 1 if official else 0,
        "official_verified": 1 if official else 0,
        "account_type": "official" if official else "dealer",
        "account_label": "Official Account" if official else "",
        "contact_logo_url": OFFICIAL_LOGO if official else _dealer_logo(vendor),
    }


def _settings_ref():
    return firestore.client().collection("settings").document(SETTINGS_DOC)


def official_vendor_id() -> int:
    now = time.time()
    cached = int(_OFFICIAL_ID.get("id") or 0)
    if cached > 0 and now - float(_OFFICIAL_ID.get("at") or 0) < 60:
        return cached
    snap = _settings_ref().get()
    data = snap.to_dict() or {} if snap.exists else {}
    try:
        vendor_id = int(data.get("vendor_id") or 0)
    except (TypeError, ValueError):
        vendor_id = 0
    if vendor_id > 0:
        doc = firestore.client().collection("vendors").document(str(vendor_id)).get()
        if doc.exists and is_official_vendor(doc.to_dict() or {}):
            _OFFICIAL_ID["id"] = vendor_id
            _OFFICIAL_ID["at"] = now
            return vendor_id
    vendor_id = ensure_official_account()
    _OFFICIAL_ID["id"] = vendor_id
    _OFFICIAL_ID["at"] = time.time()
    return vendor_id


def official_vendor() -> dict | None:
    vendor_id = official_vendor_id()
    if vendor_id <= 0:
        return None
    doc = firestore.client().collection("vendors").document(str(vendor_id)).get()
    if not doc.exists:
        return None
    row = doc.to_dict() or {}
    row["id"] = int(row.get("id") or vendor_id)
    return row


def ensure_official_account() -> int:
    global _ENSURED_AT
    now = time.time()
    cached = int(_OFFICIAL_ID.get("id") or 0)
    if cached > 0 and now - _ENSURED_AT < 300:
        return cached
    client = firestore.client()
    settings = _settings_ref().get()
    existing_id = 0
    if settings.exists:
        try:
            existing_id = int((settings.to_dict() or {}).get("vendor_id") or 0)
        except (TypeError, ValueError):
            existing_id = 0
    if existing_id > 0:
        ref = client.collection("vendors").document(str(existing_id))
        snap = ref.get()
        if snap.exists:
            _protect_official(ref, snap.to_dict() or {}, existing_id)
            _OFFICIAL_ID["id"] = existing_id
            _OFFICIAL_ID["at"] = now
            _ENSURED_AT = now
            return existing_id

    for doc in client.collection("vendors").stream():
        row = doc.to_dict() or {}
        if is_official_vendor(row) or _text(row.get("username")).lower() == OFFICIAL_USERNAME:
            vendor_id = int(row.get("id") or doc.id or 0)
            if vendor_id > 0:
                _protect_official(doc.reference, row, vendor_id)
                _settings_ref().set({"vendor_id": vendor_id, "username": OFFICIAL_USERNAME}, merge=True)
                return vendor_id

    from accounts import _next_vendor_id, hold_vendor_keys

    vendor_id = _next_vendor_id()
    hold_vendor_keys(vendor_id, OFFICIAL_USERNAME, "", "", OFFICIAL_SHOP_NAME)
    row = {
        "id": vendor_id,
        "username": OFFICIAL_USERNAME,
        "shop_name": OFFICIAL_SHOP_NAME,
        "password": "",
        "email": "support@mylaptopmarket.com",
        "mobile": "",
        "location": "India",
        "state": "",
        "status": 1,
        "logo": OFFICIAL_LOGO,
        "logo_url": OFFICIAL_LOGO,
        "gstin": "",
        "gst_verified": 0,
        "gst_details": None,
        "shop_photo": None,
        "admin_warning": "",
        "is_official": 1,
        "account_type": "official",
        "official_verified": 1,
        "login_disabled": 1,
        "subscription_start": None,
        "subscription_end": None,
    }
    client.collection("vendors").document(str(vendor_id)).set(row)
    _settings_ref().set(
        {
            "vendor_id": vendor_id,
            "username": OFFICIAL_USERNAME,
            "shop_name": OFFICIAL_SHOP_NAME,
        },
        merge=True,
    )
    return vendor_id


def _protect_official(ref, row: dict, vendor_id: int) -> None:
    wanted = {
        "id": vendor_id,
        "username": OFFICIAL_USERNAME,
        "shop_name": OFFICIAL_SHOP_NAME,
        "logo": OFFICIAL_LOGO,
        "logo_url": OFFICIAL_LOGO,
        "status": 1,
        "is_official": 1,
        "account_type": "official",
        "official_verified": 1,
        "gst_verified": 0,
        "login_disabled": 1,
        "password": "",
    }
    if all(row.get(key) == value for key, value in wanted.items()):
        return
    ref.set(wanted, merge=True)


def thread_settings(dealer_id: int) -> dict:
    snap = firestore.client().collection("official_threads").document(str(int(dealer_id))).get()
    if not snap.exists:
        return {"replies_allowed": True, "last_campaign_id": ""}
    data = snap.to_dict() or {}
    return {
        "replies_allowed": bool(data.get("replies_allowed", True)),
        "last_campaign_id": _text(data.get("last_campaign_id")),
    }


def set_thread_settings(dealer_id: int, replies_allowed: bool, campaign_id: str = "") -> None:
    firestore.client().collection("official_threads").document(str(int(dealer_id))).set(
        {
            "dealer_id": int(dealer_id),
            "replies_allowed": bool(replies_allowed),
            "last_campaign_id": campaign_id,
        },
        merge=True,
    )


def replies_allowed_for(dealer_id: int, contact_id: int) -> bool:
    # Dealers can always contact official support. Announcement copy stays labelled official.
    return True
