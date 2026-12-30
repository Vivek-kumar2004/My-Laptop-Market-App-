from __future__ import annotations

import re
from datetime import datetime, timezone

import bcrypt
from firebase_admin import firestore

from admin_data import dealer_records, invalidate, ist_label
from admin_api import _password_matches, activate, deactivate, delete_vendor
from moderation import audit

SECRET_KEYS = {
    "password",
    "password_plain",
    "pwd",
    "token",
    "tokens",
    "fcm_token",
    "refresh_token",
    "private_key",
    "otp_hash",
}

EDITABLE = [
    "contact_person",
    "username",
    "mobile",
    "alt_mobile",
    "whatsapp",
    "email",
    "app_language",
    "shop_name",
    "description",
    "business_type",
    "billing_address",
    "location",
    "state",
    "state_code",
    "pin_code",
    "website",
    "categories",
    "social_links",
    "logo_url",
    "shop_photo",
    "gstin",
]

SENSITIVE = {"username", "mobile", "email", "gstin", "password", "status"}


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _int(value) -> int:
    try:
        return int(value or 0)
    except (TypeError, ValueError):
        return 0


def _shown(value) -> str:
    text = _text(value)
    return text if text else "Not recorded"


def _vendor(dealer_id: int) -> dict | None:
    snap = firestore.client().collection("vendors").document(str(int(dealer_id))).get()
    if not snap.exists:
        return None
    row = snap.to_dict() or {}
    if _int(row.get("is_official")) == 1:
        return None
    row["id"] = _int(row.get("id") or dealer_id)
    row["_ref"] = snap.reference
    return row


def _safe_vendor(vendor: dict) -> dict:
    return {key: value for key, value in vendor.items() if key not in SECRET_KEYS and key != "_ref"}


def _tokens(dealer_id: int) -> list[dict]:
    rows = []
    for doc in firestore.client().collection("vendor_push_tokens").where("vendor_id", "==", int(dealer_id)).stream():
        row = doc.to_dict() or {}
        rows.append(
            {
                "platform": _text(row.get("platform")) or "ios",
                "app_version": _text(row.get("app_version")),
                "updated_at": _text(row.get("updated_at") or row.get("created_at")),
            }
        )
    return rows


def _history(dealer_id: int) -> list[dict]:
    rows = []
    try:
        stream = firestore.client().collection("admin_audit").where("target_id", "==", str(int(dealer_id))).stream()
    except Exception:
        stream = []
    for doc in stream:
        row = doc.to_dict() or {}
        rows.append(
            {
                "admin_username": _text(row.get("admin_username")),
                "action": _text(row.get("action")),
                "details": row.get("details") or {},
                "created_at": _text(row.get("created_at")),
                "created_label": ist_label(row.get("created_at")),
            }
        )
    rows.sort(key=lambda item: item.get("created_at") or "", reverse=True)
    return rows[:80]


def _record_item(row: dict, title_keys: tuple[str, ...]) -> dict:
    title = ""
    for key in title_keys:
        title = _text(row.get(key))
        if title:
            break
    return {
        "id": _text(row.get("id")),
        "title": title or "Record",
        "status": _text(row.get("moderation_status") or row.get("status") or row.get("level") or row.get("application_status")),
        "extra": _text(row.get("price") or row.get("amount") or row.get("created_at") or row.get("category")),
    }


def complete_profile(dealer_id: int) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    records = dealer_records(dealer_id)
    tokens = _tokens(dealer_id)
    gst = vendor.get("gst_details") if isinstance(vendor.get("gst_details"), dict) else {}
    platforms = sorted({_text(row.get("platform")) for row in tokens if _text(row.get("platform"))})
    versions = [_text(row.get("app_version")) for row in tokens if _text(row.get("app_version"))]
    status = _int(vendor.get("status"))
    application = _text(vendor.get("application_status")) or ("approved" if status == 1 else "pending")
    profile = {
        "id": _int(vendor.get("id")),
        "contact_person": _shown(vendor.get("contact_person")),
        "username": _shown(vendor.get("username")),
        "mobile": _shown(vendor.get("mobile")),
        "alt_mobile": _shown(vendor.get("alt_mobile") or vendor.get("alternate_mobile")),
        "whatsapp": _shown(vendor.get("whatsapp") or vendor.get("whatsapp_number")),
        "email": _shown(vendor.get("email")),
        "app_language": _shown(vendor.get("app_language")),
        "shop_name": _shown(vendor.get("shop_name")),
        "description": _shown(vendor.get("description") or vendor.get("business_description") or vendor.get("about")),
        "business_type": _shown(vendor.get("business_type")),
        "billing_address": _shown(vendor.get("billing_address") or vendor.get("address")),
        "location": _shown(vendor.get("location") or vendor.get("city")),
        "state": _shown(vendor.get("state")),
        "state_code": _shown(vendor.get("state_code")),
        "pin_code": _shown(vendor.get("pin_code") or vendor.get("pincode")),
        "website": _shown(vendor.get("website")),
        "categories": _shown(vendor.get("categories") or vendor.get("business_categories")),
        "social_links": _shown(vendor.get("social_links") or vendor.get("social")),
        "logo_url": _text(vendor.get("logo_url") or vendor.get("logo")),
        "shop_photo": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
        "shop_photo_url": _text(vendor.get("shop_photo") or vendor.get("shop_photo_url")),
        "gstin": _shown(vendor.get("gstin")),
        "gst_legal_name": _shown(gst.get("legal_name") or gst.get("lgnm") or vendor.get("gst_legal_name")),
        "gst_status": _shown(gst.get("status") or vendor.get("gst_status")),
        "gst_verified": _int(vendor.get("gst_verified")) == 1,
        "gst_details": gst,
        "gst_documents": vendor.get("gst_documents") or vendor.get("verification_documents") or [],
        "gst_verified_at": _shown(vendor.get("gst_verified_at")),
        "gst_rejection_reason": _shown(vendor.get("gst_rejection_reason") or vendor.get("rejection_reason")),
        "gst_verification_state": _shown(vendor.get("gst_verification_state")),
        "gst_match_notes": vendor.get("gst_match_notes") or [],
        "gst_verification_log": vendor.get("gst_verification_log") or [],
        "gst_pending": bool(
            _text(vendor.get("gstin"))
            and _int(vendor.get("gst_verified")) != 1
            and _text(vendor.get("gst_verification_state")) in {"", "needs_review", "unavailable"}
        ),
        "created_at": _shown(vendor.get("created_at")),
        "created_label": ist_label(vendor.get("created_at")) if vendor.get("created_at") else "Not recorded",
        "last_login": _shown(vendor.get("last_login") or vendor.get("last_seen")),
        "last_login_label": ist_label(vendor.get("last_login") or vendor.get("last_seen")) if (vendor.get("last_login") or vendor.get("last_seen")) else "Not recorded",
        "last_active": _shown((records.get("dealer") or {}).get("last_active") or vendor.get("last_active")),
        "last_active_label": ist_label((records.get("dealer") or {}).get("last_active") or vendor.get("last_active")) if ((records.get("dealer") or {}).get("last_active") or vendor.get("last_active")) else "Not recorded",
        "status": status,
        "account_status": "Enabled" if status == 1 else "Disabled",
        "application_status": application,
        "suspension_status": "Suspended" if application == "suspended" or (status != 1 and application not in {"pending", "rejected", "information_requested"}) else "Not suspended",
        "app_version": _shown(versions[0] if versions else vendor.get("app_version")),
        "platforms": platforms,
        "operating_system": ", ".join(platforms) if platforms else "Not recorded",
        "notification_registered": bool(tokens),
        "subscription_end": _shown(vendor.get("subscription_end")),
        "admin_warning": _text(vendor.get("admin_warning")),
        "password_plain": "",
        "password_available": False,
        "raw": {
            key: _text(vendor.get(key))
            for key in EDITABLE
        },
    }
    profile["raw"]["logo_url"] = _text(vendor.get("logo_url") or vendor.get("logo"))
    profile["raw"]["shop_photo"] = _text(vendor.get("shop_photo") or vendor.get("shop_photo_url"))
    profile["raw"]["alt_mobile"] = _text(vendor.get("alt_mobile") or vendor.get("alternate_mobile"))
    profile["raw"]["whatsapp"] = _text(vendor.get("whatsapp") or vendor.get("whatsapp_number"))
    profile["raw"]["description"] = _text(vendor.get("description") or vendor.get("business_description") or vendor.get("about"))
    profile["raw"]["pin_code"] = _text(vendor.get("pin_code") or vendor.get("pincode"))
    profile["raw"]["categories"] = _text(vendor.get("categories") or vendor.get("business_categories"))
    profile["raw"]["social_links"] = _text(vendor.get("social_links") or vendor.get("social"))
    return {
        "success": True,
        "dealer": profile,
        "records": {
            "products": [_record_item(row, ("product_name", "title")) for row in (records.get("products") or [])],
            "requirements": [_record_item(row, ("title", "product_name", "requirement")) for row in (records.get("requirements") or [])],
            "shorts": [_record_item(row, ("title", "caption")) for row in (records.get("shorts") or [])],
            "invoices": [_record_item(row, ("invoice_number", "id")) for row in (records.get("invoices") or [])],
            "warnings": [_record_item(row, ("category", "level", "reason")) for row in (records.get("warnings") or [])],
            "corrections": [
                _record_item(row, ("product_name", "title"))
                for row in (records.get("products") or [])
                if _text(row.get("moderation_status")).lower() in {"reported", "flagged"} or row.get("reported")
            ],
            "timeline": records.get("timeline") or [],
            "official": [_record_item(row, ("message", "title")) for row in (records.get("official") or [])],
            "notes": records.get("notes") or [],
            "history": _history(dealer_id),
        },
        "full_records": records,
    }, 200


def _taken(field: str, value: str, dealer_id: int) -> bool:
    if not value:
        return False
    for doc in firestore.client().collection("vendors").where(field, "==", value).limit(3).stream():
        row = doc.to_dict() or {}
        if _int(row.get("id") or doc.id) != int(dealer_id) and _int(row.get("is_official")) != 1:
            return True
    return False


def _admin_reauth(admin: dict | None, password: str) -> bool:
    admin_id = _int((admin or {}).get("admin_id") or (admin or {}).get("id"))
    if admin_id <= 0 or not password:
        return False
    snap = firestore.client().collection("admins").document(str(admin_id)).get()
    if not snap.exists:
        matches = firestore.client().collection("admins").where("username", "==", _text((admin or {}).get("username"))).limit(1).stream()
        row = None
        for doc in matches:
            row = doc.to_dict() or {}
        if not row:
            return False
        return _password_matches(password, _text(row.get("pwd")))
    return _password_matches(password, _text((snap.to_dict() or {}).get("pwd")))


def preview_update(dealer_id: int, body: dict) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    changes = []
    for key in EDITABLE:
        if key not in body:
            continue
        new = _text(body.get(key))
        old = _text(vendor.get(key))
        if key == "logo_url":
            old = _text(vendor.get("logo_url") or vendor.get("logo"))
        if key == "shop_photo":
            old = _text(vendor.get("shop_photo") or vendor.get("shop_photo_url"))
        if new != old:
            changes.append({"field": key, "previous": old or "Not recorded", "updated": new or "Not recorded"})
    return {"success": True, "changes": changes, "sensitive": any(item["field"] in SENSITIVE for item in changes)}, 200


def apply_media(dealer_id: int, req, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    files = getattr(req, "files", None) or {}
    updates = {}
    from products_write import _save_image

    logo = files.get("logo") if files else None
    photo = files.get("shop_photo") if files else None
    if logo and getattr(logo, "filename", ""):
        url, error = _save_image(logo, "vendors")
        if error:
            return {"success": False, "message": error}, 422
        updates["logo"] = url
        updates["logo_url"] = url
    if photo and getattr(photo, "filename", ""):
        url, error = _save_image(photo, "vendors")
        if error:
            return {"success": False, "message": error}, 422
        updates["shop_photo"] = url
        updates["shop_photo_url"] = url
    if not updates:
        return {"success": True, "message": "No media changes."}, 200
    vendor["_ref"].set(updates, merge=True)
    invalidate()
    audit(admin, "update_media", "dealer", dealer_id, {"fields": list(updates)})
    return {"success": True, "message": "Dealer images updated."}, 200


def update_profile(dealer_id: int, body: dict, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    preview, status = preview_update(dealer_id, body)
    if status >= 400:
        return preview, status
    changes = preview.get("changes") or []
    if not changes:
        return {"success": True, "message": "No changes to save.", "changes": []}, 200
    if not body.get("confirm"):
        return {"success": False, "message": "Confirm the changed fields before saving.", "changes": changes}, 422
    sensitive = any(item["field"] in SENSITIVE for item in changes)
    if sensitive and not _admin_reauth(admin, _text(body.get("admin_password"))):
        return {"success": False, "message": "Re-enter your administrator password to save sensitive changes."}, 403
    updates = {}
    for item in changes:
        key = item["field"]
        value = _text(body.get(key))
        if key == "username" and _taken("username", value, dealer_id):
            return {"success": False, "message": "That username is already used by another dealer."}, 422
        if key == "mobile":
            digits = "".join(ch for ch in value if ch.isdigit())
            if len(digits) < 10:
                return {"success": False, "message": "Enter a valid mobile number."}, 422
            if _taken("mobile", value, dealer_id) or _taken("mobile", digits, dealer_id):
                return {"success": False, "message": "That mobile number is already used by another dealer."}, 422
            value = digits[-10:] if len(digits) >= 10 else value
        if key == "email" and value:
            if not re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", value):
                return {"success": False, "message": "Enter a valid email address."}, 422
            if _taken("email", value, dealer_id):
                return {"success": False, "message": "That email is already used by another dealer."}, 422
        if key == "shop_name" and _taken("shop_name", value, dealer_id):
            return {"success": False, "message": "That business name is already registered."}, 422
        updates[key] = value
        if key == "logo_url":
            updates["logo"] = value
        if key == "shop_photo":
            updates["shop_photo_url"] = value
    gst_changed = "gstin" in updates and updates["gstin"] != _text(vendor.get("gstin"))
    if gst_changed:
        from gst_verify import apply_gst

        merged = dict(vendor)
        merged.update(updates)
        error = apply_gst(merged, updates.get("gstin") or "", force=True)
        if error:
            return {"success": False, "message": error}, 422
        for key in (
            "gstin",
            "gst_verified",
            "gst_verified_at",
            "gst_details",
            "gst_status",
            "gst_verification_state",
            "gst_match_notes",
            "gst_verification_log",
            "gst_retry_at",
            "gst_retry_count",
            "gst_last_checked_at",
        ):
            if key in merged:
                updates[key] = merged.get(key)
    vendor["_ref"].set(updates, merge=True)
    invalidate()
    notified = False
    if sensitive:
        try:
            from admin_mobile import _send_status_message

            _send_status_message(
                dealer_id,
                "Account details updated",
                "My Laptop Market support updated sensitive account details on your dealer profile. Contact support if you did not request this change.",
                f"profile-sensitive-{dealer_id}-{int(datetime.now(timezone.utc).timestamp())}",
            )
            notified = True
        except Exception:
            notified = False
    audit(
        admin,
        "update_profile",
        "dealer",
        dealer_id,
        {"changes": changes, "reason": _text(body.get("reason")), "notified": notified},
    )
    payload, _ = complete_profile(dealer_id)
    payload["message"] = "Dealer profile updated."
    payload["changes"] = changes
    return payload, 200


def set_password(dealer_id: int, body: dict, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    password = str(body.get("password") or "")
    if len(password) < 6:
        return {"success": False, "message": "Password must be at least 6 characters."}, 422
    if not body.get("confirm"):
        return {"success": False, "message": "Confirm the password change before saving."}, 422
    if not _admin_reauth(admin, _text(body.get("admin_password"))):
        return {"success": False, "message": "Re-enter your administrator password to change a dealer password."}, 403
    hashed = bcrypt.hashpw(password.encode(), bcrypt.gensalt()).decode()
    vendor["_ref"].set({"password": hashed, "password_plain": ""}, merge=True)
    notified = False
    try:
        from admin_mobile import _send_status_message

        _send_status_message(
            dealer_id,
            "Password updated",
            "Your My Laptop Market password was updated by support. If you did not request this, contact support immediately.",
            f"password-set-{dealer_id}-{int(datetime.now(timezone.utc).timestamp())}",
        )
        notified = True
    except Exception:
        notified = False
    audit(admin, "set_password", "dealer", dealer_id, {"reason": _text(body.get("reason")), "notified": notified})
    return {"success": True, "message": "Dealer password updated."}, 200


def send_password_reset(dealer_id: int, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    email = _text(vendor.get("email"))
    if not email:
        return {"success": False, "message": "This dealer has no registered email for a password reset."}, 422
    from password_reset import forgot_password

    result, status = forgot_password({"email": email})
    audit(admin, "password_reset", "dealer", dealer_id, {"email": email, "ok": bool(result.get("success"))})
    if status < 400 and result.get("success"):
        return {"success": True, "message": result.get("message") or "Password reset sent."}, 200
    return {"success": False, "message": result.get("message") or "Could not send password reset."}, 422


def gst_action(dealer_id: int, action: str, body: dict, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    gstin = _text(body.get("gstin") or vendor.get("gstin"))
    if action == "recheck":
        from gst_verify import apply_gst, public_message

        error = apply_gst(vendor, gstin, force=True)
        if error:
            return {"success": False, "message": error}, 422
        vendor["_ref"].set({key: vendor.get(key) for key in vendor if key != "_ref"}, merge=True)
        audit(
            admin,
            "gst_recheck",
            "dealer",
            dealer_id,
            {"verified": int(vendor.get("gst_verified") or 0) == 1, "state": vendor.get("gst_verification_state")},
        )
        invalidate()
        return {
            "success": True,
            "message": public_message(vendor),
            "verified": int(vendor.get("gst_verified") or 0) == 1,
            "verification_state": vendor.get("gst_verification_state") or "",
        }, 200
    if action == "approve":
        from gst_verify import apply_gst, classify

        error = apply_gst(vendor, gstin, force=True)
        if error:
            return {"success": False, "message": error}, 422
        if int(vendor.get("gst_verified") or 0) == 1:
            vendor["_ref"].set({key: vendor.get(key) for key in vendor if key != "_ref"}, merge=True)
            audit(admin, "gst_approve", "dealer", dealer_id, {"gstin": gstin, "auto": True})
            invalidate()
            return {"success": True, "message": "GST verification approved after successful validation."}, 200
        result = classify(gstin, _text(vendor.get("shop_name")), _text(vendor.get("state")), _text(vendor.get("contact_person")))
        status = _text((result.get("details") or {}).get("status")).lower()
        if result.get("state") == "unavailable":
            return {"success": False, "message": result.get("message") or "GST verification is temporarily unavailable."}, 422
        if status != "active":
            vendor["_ref"].set(
                {
                    "gst_verified": 0,
                    "gst_details": result.get("details") or {},
                    "gst_verification_state": "invalid",
                },
                merge=True,
            )
            return {"success": False, "message": result.get("message") or "GST validation did not succeed. The verified badge was not issued."}, 422
        now = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
        vendor["_ref"].set(
            {
                "gstin": gstin,
                "gst_verified": 1,
                "gst_verified_at": now,
                "gst_details": result.get("details") or {},
                "gst_verification_state": "verified",
                "gst_rejection_reason": "",
            },
            merge=True,
        )
        audit(admin, "gst_approve_exception", "dealer", dealer_id, {"gstin": gstin, "notes": result.get("match_notes")})
        invalidate()
        return {"success": True, "message": "Exception reviewed. GST verification approved after an active registry check."}, 200
    if action == "reject":
        reason = _text(body.get("reason"))
        if not reason:
            return {"success": False, "message": "A rejection reason is required."}, 422
        vendor["_ref"].set({"gst_verified": 0, "gst_rejection_reason": reason[:500]}, merge=True)
        audit(admin, "gst_reject", "dealer", dealer_id, {"reason": reason[:120]})
        invalidate()
        return {"success": True, "message": "GST verification rejected."}, 200
    if action == "revoke":
        vendor["_ref"].set({"gst_verified": 0, "gst_verified_at": ""}, merge=True)
        audit(admin, "gst_revoke", "dealer", dealer_id, {})
        invalidate()
        return {"success": True, "message": "GST verification revoked."}, 200
    if action == "request_docs":
        note = _text(body.get("reason") or "Please upload updated GST documents.")
        vendor["_ref"].set({"gst_docs_requested": note, "application_status": "information_requested"}, merge=True)
        audit(admin, "gst_request_docs", "dealer", dealer_id, {"reason": note[:120]})
        return {"success": True, "message": "Updated GST documents requested."}, 200
    return {"success": False, "message": "Unknown GST action."}, 422


def account_action(dealer_id: int, action: str, body: dict, admin: dict | None) -> tuple[dict, int]:
    vendor = _vendor(dealer_id)
    if vendor is None:
        return {"success": False, "message": "Dealer not found."}, 404
    if action in {"suspend", "deactivate", "delete", "revoke_sessions", "restore", "activate"} and not body.get("confirm"):
        return {"success": False, "message": "Confirm this account action before continuing."}, 422
    if action in {"delete", "revoke_sessions"} and not _admin_reauth(admin, _text(body.get("admin_password"))):
        return {"success": False, "message": "Re-enter your administrator password for this sensitive action."}, 403
    if action in {"activate", "restore", "approve"}:
        payload, status = activate(dealer_id)
        firestore.client().collection("vendors").document(str(dealer_id)).set({"application_status": "approved"}, merge=True)
        audit(admin, action, "dealer", dealer_id, {})
        invalidate()
        return payload, status
    if action in {"deactivate", "suspend"}:
        payload, status = deactivate(dealer_id)
        firestore.client().collection("vendors").document(str(dealer_id)).set(
            {"application_status": "suspended" if action == "suspend" else "deactivated"},
            merge=True,
        )
        audit(admin, action, "dealer", dealer_id, {"reason": _text(body.get("reason"))})
        invalidate()
        return payload, status
    if action == "revoke_sessions":
        vendor["_ref"].set({"session_revoked_at": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")}, merge=True)
        audit(admin, "revoke_sessions", "dealer", dealer_id, {})
        return {"success": True, "message": "Active dealer sessions were marked revoked."}, 200
    if action == "delete":
        if _text(body.get("confirm_text")) != "DELETE":
            return {"success": False, "message": "Type DELETE to permanently remove this dealer account."}, 422
        payload, status = delete_vendor(dealer_id)
        audit(admin, "delete", "dealer", dealer_id, {"reason": _text(body.get("reason"))})
        invalidate()
        return payload, status
    return {"success": False, "message": "Unknown account action."}, 422
