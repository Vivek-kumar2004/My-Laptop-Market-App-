from __future__ import annotations

from firebase_admin import firestore

ACCESS_DOC = "admin_access"


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _int(value) -> int:
    try:
        return int(value or 0)
    except (TypeError, ValueError):
        return 0


def _access_ref():
    return firestore.client().collection("settings").document(ACCESS_DOC)


def access_config() -> dict:
    snap = _access_ref().get()
    row = snap.to_dict() if snap.exists else {}
    links = []
    for item in row.get("links") or []:
        vendor_id = _int(item.get("vendor_id"))
        admin_id = _int(item.get("admin_id"))
        if vendor_id > 0 and admin_id > 0:
            links.append({"vendor_id": vendor_id, "admin_id": admin_id})
    vendor_ids = sorted({_int(value) for value in (row.get("vendor_ids") or []) if _int(value) > 0} | {item["vendor_id"] for item in links})
    return {"vendor_ids": vendor_ids, "links": links}


def vendor_is_admin(vendor_id: int) -> bool:
    vendor_id = _int(vendor_id)
    if vendor_id <= 0:
        return False
    return vendor_id in set(access_config()["vendor_ids"])


def vendor_admin_access(vendor_id, username: str = "") -> tuple[dict, int]:
    vendor_id = _int(vendor_id)
    username = _text(username)
    if vendor_id <= 0:
        return {"success": False, "eligible": False, "message": "Vendor not found."}, 422
    snap = firestore.client().collection("vendors").document(str(vendor_id)).get()
    if not snap.exists:
        return {"success": False, "eligible": False, "message": "Vendor not found."}, 404
    vendor = snap.to_dict() or {}
    stored = _text(vendor.get("username"))
    if username and stored and username.lower() != stored.lower():
        return {"success": True, "eligible": False}
    eligible = vendor_is_admin(vendor_id)
    return {"success": True, "eligible": eligible}


def lookup_vendor(vendor_id=None, query: str = "") -> dict:
    vendor_id = _int(vendor_id)
    query = _text(query).lower()
    matches = []
    if vendor_id > 0:
        snap = firestore.client().collection("vendors").document(str(vendor_id)).get()
        if snap.exists:
            row = snap.to_dict() or {}
            matches.append(_public_vendor(vendor_id, row))
        return {"success": True, "matches": matches}
    if query == "":
        return {"success": True, "matches": []}
    for doc in firestore.client().collection("vendors").stream():
        row = doc.to_dict() or {}
        haystack = " ".join(
            [
                _text(row.get("shop_name")),
                _text(row.get("username")),
                _text(row.get("contact_person")),
                _text(row.get("name")),
                str(row.get("id") or doc.id),
            ]
        ).lower()
        if query in haystack:
            matches.append(_public_vendor(_int(row.get("id") or doc.id), row))
        if len(matches) >= 20:
            break
    return {"success": True, "matches": matches}


def _public_vendor(vendor_id: int, row: dict) -> dict:
    return {
        "vendor_id": vendor_id,
        "shop_name": _text(row.get("shop_name")) or _text(row.get("username")) or f"Dealer #{vendor_id}",
        "username": _text(row.get("username")),
        "contact_person": _text(row.get("contact_person") or row.get("name")),
        "city": _text(row.get("city") or row.get("location")),
        "status": _int(row.get("status")),
    }


def list_access() -> dict:
    config = access_config()
    grants = []
    for vendor_id in config["vendor_ids"]:
        snap = firestore.client().collection("vendors").document(str(vendor_id)).get()
        row = snap.to_dict() if snap.exists else {}
        public = _public_vendor(vendor_id, row or {})
        link = next((item for item in config["links"] if item["vendor_id"] == vendor_id), {})
        public["admin_id"] = _int(link.get("admin_id"))
        grants.append(public)
    return {"success": True, "vendor_ids": config["vendor_ids"], "links": config["links"], "grants": grants}


def save_access(body: dict, admin: dict | None = None) -> tuple[dict, int]:
    vendor_id = _int(body.get("vendor_id"))
    admin_id = _int(body.get("admin_id") or (admin or {}).get("admin_id"))
    action = _text(body.get("action") or "grant").lower()
    if vendor_id <= 0:
        return {"success": False, "message": "Vendor id is required."}, 422
    vendor = firestore.client().collection("vendors").document(str(vendor_id)).get()
    if not vendor.exists:
        return {"success": False, "message": "Vendor not found."}, 404
    config = access_config()
    links = [item for item in config["links"] if item["vendor_id"] != vendor_id]
    vendor_ids = [item for item in config["vendor_ids"] if item != vendor_id]
    if action != "revoke":
        if admin_id <= 0:
            return {"success": False, "message": "Administrator id is required."}, 422
        links.append({"vendor_id": vendor_id, "admin_id": admin_id})
        vendor_ids.append(vendor_id)
    _access_ref().set({"vendor_ids": sorted(set(vendor_ids)), "links": links}, merge=True)
    from moderation import audit

    audit(admin, action if action == "revoke" else "grant", "admin_access", vendor_id, {"admin_id": admin_id})
    return list_access(), 200
