from __future__ import annotations

import re


DEFAULT_ANDROID_STORE = "https://play.google.com/store/apps/details?id=com.mylaptopmarket"
DEFAULT_IOS_STORE = "https://apps.apple.com/in/app/my-laptop-market/id6811815946"
DEFAULT_TITLE = "A better experience is here!"
DEFAULT_MESSAGE = (
    "A new version of My Laptop Market is available. "
    "Update now to enjoy the latest features, improvements and bug fixes."
)
VERSION_RE = re.compile(r"^\d+(?:\.\d+){0,3}$")

DEFAULTS = {
    "android_latest_version": "1.1.21",
    "android_minimum_version": "1.0.0",
    "ios_latest_version": "1.1.21",
    "ios_minimum_version": "1.0.0",
    "android_force_update": False,
    "ios_force_update": False,
    "update_popup_enabled": True,
    "update_notification_enabled": False,
    "updates_emergency_disabled": False,
    "update_title": DEFAULT_TITLE,
    "update_message": DEFAULT_MESSAGE,
    "update_changelog": "",
    "update_reminder_hours": 24,
    "android_store_url": DEFAULT_ANDROID_STORE,
    "ios_store_url": DEFAULT_IOS_STORE,
}

BOOL_KEYS = {
    "android_force_update",
    "ios_force_update",
    "update_popup_enabled",
    "update_notification_enabled",
    "updates_emergency_disabled",
}
VERSION_KEYS = {
    "android_latest_version",
    "android_minimum_version",
    "ios_latest_version",
    "ios_minimum_version",
}
TEXT_KEYS = {
    "update_title",
    "update_message",
    "update_changelog",
    "android_store_url",
    "ios_store_url",
}

NOTIFY_EN_TITLE = "🚀 My Laptop Market just got better!"
NOTIFY_EN_BODY = (
    "New features, improved performance and important fixes are available. Tap to update now."
)
NOTIFY_HI_TITLE = "🚀 My Laptop Market और बेहतर हो गया!"
NOTIFY_HI_BODY = (
    "नई सुविधाएँ, बेहतर परफ़ॉर्मेंस और ज़रूरी सुधार उपलब्ध हैं। अपडेट करने के लिए टैप करें।"
)


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _bool(value, fallback: bool) -> bool:
    if isinstance(value, bool):
        return value
    text = _text(value).lower()
    if text in {"1", "true", "yes", "on"}:
        return True
    if text in {"0", "false", "no", "off"}:
        return False
    return fallback


def valid_version(value: str) -> bool:
    return bool(VERSION_RE.fullmatch(_text(value)))


def compare_versions(left: str, right: str) -> int:
    left_parts = [int(part) for part in _text(left).split(".")] if valid_version(left) else []
    right_parts = [int(part) for part in _text(right).split(".")] if valid_version(right) else []
    if not left_parts or not right_parts:
        return 0
    size = max(len(left_parts), len(right_parts))
    for index in range(size):
        left_value = left_parts[index] if index < len(left_parts) else 0
        right_value = right_parts[index] if index < len(right_parts) else 0
        if left_value != right_value:
            return 1 if left_value > right_value else -1
    return 0


def is_outdated(installed: str, latest: str) -> bool:
    return valid_version(installed) and valid_version(latest) and compare_versions(installed, latest) < 0


def decide_update(
    installed: str,
    latest: str,
    minimum: str,
    force_update: bool,
    popup_enabled: bool,
    emergency_disabled: bool,
    store_available: bool,
    store_version: str = "",
) -> str:
    if emergency_disabled or not popup_enabled:
        return "none"
    if not valid_version(installed) or not valid_version(latest) or not valid_version(minimum):
        return "none"
    if compare_versions(installed, latest) >= 0:
        return "none"
    if not store_available:
        return "none"
    if store_version and valid_version(store_version) and compare_versions(store_version, installed) <= 0:
        return "none"
    below_minimum = compare_versions(installed, minimum) < 0
    store_meets_minimum = (not store_version) or (
        valid_version(store_version) and compare_versions(store_version, minimum) >= 0
    )
    if below_minimum and force_update and store_meets_minimum:
        return "mandatory"
    return "optional"


def normalize_config(raw: dict | None) -> dict:
    source = raw if isinstance(raw, dict) else {}
    config = dict(DEFAULTS)
    for key in VERSION_KEYS:
        value = _text(source.get(key))
        if valid_version(value):
            config[key] = value
    for key in BOOL_KEYS:
        if key in source:
            config[key] = _bool(source.get(key), bool(DEFAULTS[key]))
    for key in TEXT_KEYS:
        value = _text(source.get(key))
        if value:
            config[key] = value[:2000] if key == "update_changelog" else value[:500]
    hours = source.get("update_reminder_hours", DEFAULTS["update_reminder_hours"])
    try:
        hours_value = int(hours)
    except (TypeError, ValueError):
        hours_value = 24
    config["update_reminder_hours"] = min(168, max(1, hours_value))
    if not _text(config.get("android_store_url")).startswith("https://"):
        config["android_store_url"] = DEFAULT_ANDROID_STORE
    if not _text(config.get("ios_store_url")).startswith("https://"):
        config["ios_store_url"] = DEFAULT_IOS_STORE
    config["android_force_update"] = bool(config["android_force_update"])
    config["ios_force_update"] = bool(config["ios_force_update"])
    return config


def validate_save(body: dict) -> tuple[dict | None, str]:
    incoming = body if isinstance(body, dict) else {}
    cleaned = {}
    for key in VERSION_KEYS:
        if key not in incoming:
            continue
        value = _text(incoming.get(key))
        if not valid_version(value):
            return None, f"{key} must be a numeric version such as 1.1.22."
        cleaned[key] = value
    for key in BOOL_KEYS:
        if key in incoming:
            cleaned[key] = _bool(incoming.get(key), bool(DEFAULTS[key]))
    for key in TEXT_KEYS:
        if key not in incoming:
            continue
        value = _text(incoming.get(key))
        limit = 2000 if key == "update_changelog" else 500
        if len(value) > limit:
            return None, f"{key} is too long."
        cleaned[key] = value
    if "update_reminder_hours" in incoming:
        try:
            hours = int(incoming.get("update_reminder_hours"))
        except (TypeError, ValueError):
            return None, "update_reminder_hours must be a number of hours."
        if hours < 1 or hours > 168:
            return None, "update_reminder_hours must be between 1 and 168."
        cleaned["update_reminder_hours"] = hours
    latest_android = cleaned.get("android_latest_version")
    minimum_android = cleaned.get("android_minimum_version")
    latest_ios = cleaned.get("ios_latest_version")
    minimum_ios = cleaned.get("ios_minimum_version")
    current = load_config()
    if latest_android and compare_versions(minimum_android or current["android_minimum_version"], latest_android) > 0:
        return None, "Android minimum version cannot be higher than the latest Android version."
    if latest_ios and compare_versions(minimum_ios or current["ios_minimum_version"], latest_ios) > 0:
        return None, "iOS minimum version cannot be higher than the latest iOS version."
    if minimum_android and compare_versions(minimum_android, latest_android or current["android_latest_version"]) > 0:
        return None, "Android minimum version cannot be higher than the latest Android version."
    if minimum_ios and compare_versions(minimum_ios, latest_ios or current["ios_latest_version"]) > 0:
        return None, "iOS minimum version cannot be higher than the latest iOS version."
    return cleaned, ""


def _db():
    from firebase_admin import firestore

    return firestore.client()


def _doc():
    return _db().collection("settings").document("app_update")


def load_config() -> dict:
    try:
        snap = _doc().get()
        raw = snap.to_dict() if snap.exists else {}
    except Exception:
        raw = {}
    return normalize_config(raw)


def public_config() -> tuple[dict, int]:
    config = load_config()
    return {"success": True, "data": config}, 200


def admin_get() -> tuple[dict, int]:
    return {"success": True, "data": load_config()}, 200


def admin_save(req) -> tuple[dict, int]:
    body = req.get_json(silent=True)
    if not isinstance(body, dict):
        body = req.form.to_dict() if req.form else {}
    cleaned, error = validate_save(body)
    if error:
        return {"success": False, "message": error}, 422
    current = load_config()
    current.update(cleaned)
    saved = normalize_config(current)
    saved["android_force_update"] = bool(saved["android_force_update"])
    saved["ios_force_update"] = bool(saved["ios_force_update"])
    _doc().set(saved, merge=True)
    return {"success": True, "message": "App update settings saved.", "data": saved}, 200


def _vendor(vendor_id: int) -> dict:
    doc = _db().collection("vendors").document(str(vendor_id)).get()
    return doc.to_dict() or {} if doc.exists else {}


def _prefs_allow(vendor: dict) -> bool:
    from notification_engine import _prefs

    prefs = _prefs(vendor)
    return bool(prefs.get("all", True) and prefs.get("app_updates", True))


def _language(vendor: dict) -> str:
    from notification_engine import _language as vendor_language

    return vendor_language(vendor)


def collect_outdated_targets(config: dict, allow_production: bool) -> list[dict]:
    latest_by_platform = {
        "android": config["android_latest_version"],
        "ios": config["ios_latest_version"],
    }
    targets = []
    seen = set()
    for doc in _db().collection("vendor_push_tokens").stream():
        row = doc.to_dict() or {}
        platform = _text(row.get("platform")).lower() or "ios"
        if platform not in latest_by_platform:
            continue
        environment = _text(row.get("environment")).lower() or "sandbox"
        if environment == "production" and not allow_production:
            continue
        installed = _text(row.get("app_version"))
        latest = latest_by_platform[platform]
        if not is_outdated(installed, latest):
            continue
        try:
            vendor_id = int(row.get("vendor_id") or 0)
        except (TypeError, ValueError):
            continue
        if vendor_id <= 0:
            continue
        key = (vendor_id, platform, latest)
        if key in seen:
            continue
        vendor = _vendor(vendor_id)
        if int(vendor.get("status") or 0) != 1 or vendor.get("deleted"):
            continue
        if not _prefs_allow(vendor):
            continue
        seen.add(key)
        targets.append(
            {
                "vendor_id": vendor_id,
                "platform": platform,
                "installed": installed,
                "latest": latest,
                "language": _language(vendor),
                "environment": environment,
            }
        )
    return targets


def admin_notify(req) -> tuple[dict, int]:
    body = req.get_json(silent=True)
    if not isinstance(body, dict):
        body = req.form.to_dict() if req.form else {}
    config = load_config()
    if config.get("updates_emergency_disabled") or not config.get("update_notification_enabled"):
        return {"success": False, "message": "Update notifications are disabled."}, 409
    dry_run = _bool(body.get("dry_run"), True)
    confirm_send = _bool(body.get("confirm_send"), False)
    allow_production = _bool(body.get("allow_production"), False)
    if not dry_run and not confirm_send:
        return {
            "success": False,
            "message": "Set confirm_send to true to deliver update notifications.",
        }, 422
    targets = collect_outdated_targets(config, allow_production=allow_production)
    preview = {
        "eligible": len(targets),
        "android": sum(1 for item in targets if item["platform"] == "android"),
        "ios": sum(1 for item in targets if item["platform"] == "ios"),
        "production_included": allow_production,
        "dry_run": dry_run or not confirm_send,
    }
    if dry_run or not confirm_send:
        return {
            "success": True,
            "message": "Dry run only. No notifications were sent.",
            "data": preview,
        }, 200

    from notification_engine import deliver

    sent = 0
    skipped = 0
    for item in targets:
        hindi = item["language"] == "hi"
        title = NOTIFY_HI_TITLE if hindi else NOTIFY_EN_TITLE
        body_text = NOTIFY_HI_BODY if hindi else NOTIFY_EN_BODY
        store_url = config["android_store_url"] if item["platform"] == "android" else config["ios_store_url"]
        delivered = deliver(
            item["vendor_id"],
            "app_update",
            title,
            body_text,
            "app_update",
            {
                "target_id": item["latest"],
                "target_name": store_url,
                "store_url": store_url,
                "platform": item["platform"],
            },
            event_id=f"app_update|{item['vendor_id']}|{item['platform']}|{item['latest']}",
            allow_quiet=True,
        )
        if delivered:
            sent += 1
        else:
            skipped += 1
    preview.update({"sent": sent, "skipped": skipped, "dry_run": False})
    return {
        "success": True,
        "message": f"Update notification sent to {sent} outdated vendors.",
        "data": preview,
    }, 200
