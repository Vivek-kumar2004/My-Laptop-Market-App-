"""Live GSTIN registry checks. Format-only numbers are never treated as verified.

The GSTN taxpayer APIs on API Setu require an authorised key (HTTP 401 without
one). This module uses Razorpay's public GSTIN search, which returns the same
public taxpayer fields as the GST portal Search Taxpayer tool. A failed or
inconclusive lookup never sets gst_verified.
"""

from __future__ import annotations

import hashlib
import json
import re
import time
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone

GST_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
SUCCESS_TITLE = "GST Verified Successfully!"
SUCCESS_BODY = "Your business is now GST verified on My Laptop Market."
SUCCESS_MESSAGE = f"{SUCCESS_TITLE}\n\n{SUCCESS_BODY}"
UNAVAILABLE_MESSAGE = "GST verification is temporarily unavailable. We'll retry automatically."
INVALID_MESSAGE = "This GSTIN is incorrect or inactive."
REVIEW_MESSAGE = "GST registration is active, but the business details do not match this dealer profile. An administrator will review it."
DUPLICATE_MESSAGE = "This GSTIN is already used by another dealer account."
FORMAT_MESSAGE = "Enter a valid 15-character GSTIN."

STATE_BY_CODE = {
    "01": "Jammu and Kashmir",
    "02": "Himachal Pradesh",
    "03": "Punjab",
    "04": "Chandigarh",
    "05": "Uttarakhand",
    "06": "Haryana",
    "07": "Delhi",
    "08": "Rajasthan",
    "09": "Uttar Pradesh",
    "10": "Bihar",
    "11": "Sikkim",
    "12": "Arunachal Pradesh",
    "13": "Nagaland",
    "14": "Manipur",
    "15": "Mizoram",
    "16": "Tripura",
    "17": "Meghalaya",
    "18": "Assam",
    "19": "West Bengal",
    "20": "Jharkhand",
    "21": "Odisha",
    "22": "Chhattisgarh",
    "23": "Madhya Pradesh",
    "24": "Gujarat",
    "26": "Dadra and Nagar Haveli and Daman and Diu",
    "27": "Maharashtra",
    "29": "Karnataka",
    "30": "Goa",
    "31": "Lakshadweep",
    "32": "Kerala",
    "33": "Tamil Nadu",
    "34": "Puducherry",
    "35": "Andaman and Nicobar Islands",
    "36": "Telangana",
    "37": "Andhra Pradesh",
    "38": "Ladakh",
}

_NAME_STOP = {
    "pvt",
    "pvt.",
    "ltd",
    "ltd.",
    "llp",
    "llc",
    "private",
    "limited",
    "co",
    "company",
    "and",
    "the",
    "of",
    "india",
}

_HEADERS = {
    "Accept": "application/json, text/plain, */*",
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
        "(KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    ),
    "Referer": "https://razorpay.com/gst-number-search/",
    "Accept-Language": "en-IN,en;q=0.9",
}


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def normalize_gstin(value: str) -> str:
    return re.sub(r"[^0-9A-Za-z]", "", _text(value)).upper()


def gst_checksum(first14: str) -> str:
    total = 0
    for index, char in enumerate(first14):
        code = GST_CHARS.find(char)
        if code < 0:
            return ""
        product = code * (1 if index % 2 == 0 else 2)
        total += product // 36 + (product % 36)
    return GST_CHARS[(36 - (total % 36)) % 36]


def valid_gstin(gstin: str) -> bool:
    if not re.fullmatch(r"[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]", gstin):
        return False
    state = int(gstin[:2])
    if state < 1 or state > 38:
        return False
    return gstin[14] == gst_checksum(gstin[:14])


def state_from_gstin(gstin: str) -> str:
    return STATE_BY_CODE.get(gstin[:2], "")


def _tokens(value: str) -> list[str]:
    folded = re.sub(r"[^a-z0-9]+", " ", _text(value).lower())
    return [part for part in folded.split() if part not in _NAME_STOP and len(part) > 1]


def names_match(shop_name: str, legal_name: str, trade_name: str) -> bool:
    shop = _tokens(shop_name)
    if not shop:
        return False
    shop_set = set(shop)
    for candidate in (legal_name, trade_name):
        tokens = _tokens(candidate)
        if not tokens:
            continue
        other = set(tokens)
        if shop_set == other or shop_set <= other or other <= shop_set:
            return True
        union = shop_set | other
        if union and len(shop_set & other) / len(union) >= 0.6:
            return True
    return False


def states_match(dealer_state: str, gstin: str, details: dict | None = None) -> bool:
    expected = state_from_gstin(gstin)
    listed = _text(dealer_state)
    if listed == "":
        return True
    if expected and listed.lower() == expected.lower():
        return True
    jurisdiction = _text((details or {}).get("state_jurisdiction")).lower()
    if expected and expected.lower() in jurisdiction:
        return True
    return listed.lower() == expected.lower()


def _http_get(url: str, json_accept: bool, timeout: int = 15) -> tuple[int, str]:
    headers = dict(_HEADERS)
    if not json_accept:
        headers["Accept"] = "text/html,application/xhtml+xml"
    request = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return int(response.status), response.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as error:
        body = error.read().decode("utf-8", "replace") if error.fp else ""
        return int(error.code), body
    except Exception:
        return 0, ""


def _field(raw: dict, key: str) -> str:
    value = raw.get(key) or ""
    if isinstance(value, dict):
        value = value.get("value") or ""
    return _text(value)


def _pack(gstin: str, raw: dict) -> dict | None:
    details = {
        "gstin": _field(raw, "gstin") or gstin,
        "legal_name": _field(raw, "legal_name"),
        "trade_name": _field(raw, "trade_name"),
        "status": _field(raw, "status"),
        "constitution": _field(raw, "constitution"),
        "taxpayer_type": _field(raw, "tax_payer_type") or _field(raw, "taxpayer_type"),
        "registration_date": _field(raw, "registration_date"),
        "state_jurisdiction": _field(raw, "state_jurisdiction"),
        "central_jurisdiction": _field(raw, "central_jurisdiction"),
        "address": _field(raw, "primary_address") or _field(raw, "address"),
        "state": state_from_gstin(gstin),
    }
    if details["legal_name"] == "" and details["status"] == "":
        return None
    return details


def _parse_api(gstin: str, body: str) -> dict | None:
    try:
        payload = json.loads(body)
    except json.JSONDecodeError:
        return None
    raw = (((payload or {}).get("enrichment_details") or {}).get("online_provider") or {}).get("details")
    if not isinstance(raw, dict):
        blob = body.lower()
        if "not able to fetch" in blob or "invalid gstin" in blob:
            return {"missing": True}
        return None
    details = _pack(gstin, raw)
    return {"details": details} if details else {"missing": True}


def _parse_page(gstin: str, body: str) -> dict | None:
    if "gst-number-search" not in body and "Razorpay" not in body:
        return None
    pattern = r"\{[^{}]*\"gstin\":\"" + re.escape(gstin) + r"\"[^{}]*\}"
    match = re.search(pattern, body)
    if not match:
        return {"missing": True}
    try:
        raw = json.loads(match.group(0))
    except json.JSONDecodeError:
        return None
    details = _pack(gstin, raw)
    return {"details": details} if details else {"missing": True}


def _fill_trade_name(gstin: str, details: dict, http_get=_http_get) -> dict:
    if _text(details.get("trade_name")):
        return details
    status, body = http_get("https://gst.jamku.app/gstin/" + urllib.parse.quote(gstin), False)
    if status != 200 or not body:
        return details
    trade = ""
    pattern = r'"vatID":"' + re.escape(gstin) + r'","legalName":"(?:\\.|[^"])*","name":"((?:\\.|[^"])*)"'
    match = re.search(pattern, body)
    if match:
        try:
            trade = json.loads('"' + match.group(1) + '"')
        except json.JSONDecodeError:
            trade = match.group(1).replace('\\"', '"')
    if not trade:
        title = re.search(r"<title>\s*(.*?)\s+" + re.escape(gstin) + r"\s+GST Details\s*</title>", body, re.I)
        if title:
            trade = re.sub(r"<[^>]+>", "", title.group(1)).strip()
    if _text(trade):
        details["trade_name"] = _text(trade)
    return details


def lookup_gstin(gstin: str, *, retries: int = 2, http_get=_http_get) -> dict:
    last = {"ok": False, "found": False, "unavailable": True, "message": UNAVAILABLE_MESSAGE}
    for attempt in range(max(1, retries + 1)):
        status, body = http_get("https://razorpay.com/api/gstin/" + urllib.parse.quote(gstin), True)
        parsed = _parse_api(gstin, body) if body else None
        if parsed and parsed.get("details"):
            details = _fill_trade_name(gstin, parsed["details"], http_get)
            return {"ok": True, "found": True, "unavailable": False, "message": "", "details": details}
        if parsed and parsed.get("missing"):
            return {"ok": True, "found": False, "unavailable": False, "message": "This GSTIN is not registered.", "details": None}
        page_status, page_body = http_get(
            "https://razorpay.com/gst-number-search/" + urllib.parse.quote(gstin) + "/",
            False,
        )
        page = _parse_page(gstin, page_body) if page_body else None
        if page and page.get("details"):
            details = _fill_trade_name(gstin, page["details"], http_get)
            return {"ok": True, "found": True, "unavailable": False, "message": "", "details": details}
        if page and page.get("missing"):
            return {"ok": True, "found": False, "unavailable": False, "message": "This GSTIN is not registered.", "details": None}
        last = {
            "ok": False,
            "found": False,
            "unavailable": True,
            "message": UNAVAILABLE_MESSAGE,
            "http_status": status or page_status,
        }
        if attempt < retries:
            time.sleep(0.35 * (attempt + 1))
    return last


def classify(gstin: str, shop_name: str = "", dealer_state: str = "", contact_person: str = "", *, lookup=None) -> dict:
    gstin = normalize_gstin(gstin)
    if gstin == "":
        return {"ok": True, "empty": True, "state": "", "verified": False, "message": ""}
    if not valid_gstin(gstin):
        return {
            "ok": False,
            "empty": False,
            "state": "invalid",
            "verified": False,
            "gstin": gstin,
            "message": FORMAT_MESSAGE,
        }
    lookup = lookup or lookup_gstin
    result = lookup(gstin)
    if result.get("unavailable") or not result.get("ok"):
        return {
            "ok": True,
            "empty": False,
            "state": "unavailable",
            "verified": False,
            "gstin": gstin,
            "message": UNAVAILABLE_MESSAGE,
            "details": None,
        }
    if not result.get("found"):
        return {
            "ok": False,
            "empty": False,
            "state": "invalid",
            "verified": False,
            "gstin": gstin,
            "message": result.get("message") or INVALID_MESSAGE,
            "details": None,
        }
    details = result.get("details") or {}
    status = _text(details.get("status")).lower()
    if status != "active":
        return {
            "ok": True,
            "empty": False,
            "state": "invalid",
            "verified": False,
            "gstin": gstin,
            "details": details,
            "message": f"This GSTIN is {_text(details.get('status')) or 'inactive'}.",
        }
    legal = details.get("legal_name") or ""
    trade = details.get("trade_name") or ""
    name_ok = names_match(shop_name, legal, trade) or names_match(contact_person, legal, trade)
    state_ok = states_match(dealer_state, gstin, details)
    if not name_ok or not state_ok:
        notes = []
        if not name_ok:
            notes.append("business name")
        if not state_ok:
            notes.append("state")
        return {
            "ok": True,
            "empty": False,
            "state": "needs_review",
            "verified": False,
            "gstin": gstin,
            "details": details,
            "match_notes": notes,
            "message": REVIEW_MESSAGE,
        }
    return {
        "ok": True,
        "empty": False,
        "state": "verified",
        "verified": True,
        "gstin": gstin,
        "details": details,
        "message": SUCCESS_MESSAGE,
    }


def check_gstin(
    gstin_raw: str,
    shop_name: str = "",
    dealer_state: str = "",
    contact_person: str = "",
    *,
    lookup=None,
    vendor_id: int = 0,
    taken_fn=None,
) -> dict:
    result = classify(gstin_raw, shop_name, dealer_state, contact_person, lookup=lookup)
    payload = {
        "ok": bool(result.get("ok")),
        "empty": bool(result.get("empty")),
        "verified": bool(result.get("verified")),
        "gstin": result.get("gstin") or "",
        "details": result.get("details"),
        "verification_state": result.get("state") or "",
        "message": result.get("message") or "",
    }
    if result.get("empty"):
        payload["ok"] = True
        return payload
    gstin = payload.get("gstin") or ""
    checker = taken_fn if taken_fn is not None else gstin_taken
    if gstin and checker(gstin, vendor_id):
        payload["ok"] = False
        payload["verified"] = False
        payload["verification_state"] = "invalid"
        payload["message"] = DUPLICATE_MESSAGE
    return payload


def _unique_ref(kind: str, key: str):
    from firebase_admin import firestore

    digest = hashlib.sha256(f"{kind}\n{key}".encode("utf-8")).hexdigest()[:40]
    return firestore.client().collection("vendor_uniques").document(f"{kind}_{digest}")


def gstin_taken(gstin: str, ignore_id: int = 0) -> bool:
    gstin = normalize_gstin(gstin)
    if gstin == "":
        return False
    ref = _unique_ref("gstin", gstin)
    snap = ref.get()
    if snap.exists:
        owner = int((snap.to_dict() or {}).get("vendor_id") or 0)
        return owner not in {0, int(ignore_id)}
    from firebase_admin import firestore

    for doc in firestore.client().collection("vendors").stream():
        row = doc.to_dict() or {}
        if int(row.get("id") or 0) == int(ignore_id):
            continue
        if normalize_gstin(_text(row.get("gstin"))) == gstin:
            return True
    return False


def claim_gstin(gstin: str, vendor_id: int) -> str:
    from google.api_core.exceptions import AlreadyExists

    gstin = normalize_gstin(gstin)
    if gstin == "" or vendor_id <= 0:
        return "ok"
    if gstin_taken(gstin, vendor_id):
        return "taken"
    ref = _unique_ref("gstin", gstin)
    try:
        ref.create({"vendor_id": int(vendor_id), "kind": "gstin", "gstin": gstin})
        return "created"
    except AlreadyExists:
        owner = int((ref.get().to_dict() or {}).get("vendor_id") or 0)
        return "mine" if owner == int(vendor_id) else "taken"


def release_gstin(gstin: str, vendor_id: int) -> None:
    gstin = normalize_gstin(gstin)
    if gstin == "":
        return
    ref = _unique_ref("gstin", gstin)
    snap = ref.get()
    if snap.exists and int((snap.to_dict() or {}).get("vendor_id") or 0) == int(vendor_id):
        ref.delete()


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def _retry_at(count: int) -> str:
    minutes = min(60, 2 ** max(0, int(count)))
    return (datetime.now(timezone.utc) + timedelta(minutes=minutes)).strftime("%Y-%m-%d %H:%M:%S")


def _history_entry(result: dict) -> dict:
    return {
        "at": _now(),
        "state": result.get("state") or "",
        "gstin": result.get("gstin") or "",
        "message": (result.get("message") or "")[:240],
        "legal_name": _text((result.get("details") or {}).get("legal_name")),
        "trade_name": _text((result.get("details") or {}).get("trade_name")),
    }


def apply_gst(vendor: dict, gstin_raw: str, *, force: bool = False, lookup=None, claim_fn=None, release_fn=None) -> str | None:
    raw = _text(gstin_raw)
    vendor_id = int(vendor.get("id") or 0)
    previous = normalize_gstin(_text(vendor.get("gstin")))
    claim = claim_fn or claim_gstin
    release = release_fn or release_gstin
    if raw == "":
        if previous:
            release(previous, vendor_id)
        vendor["gstin"] = ""
        vendor["gst_verified"] = 0
        vendor["gst_verified_at"] = ""
        vendor["gst_details"] = None
        vendor["gst_status"] = ""
        vendor["gst_verification_state"] = ""
        vendor["gst_match_notes"] = []
        return None
    gstin = normalize_gstin(raw)
    if not valid_gstin(gstin):
        return FORMAT_MESSAGE
    claimed = claim(gstin, vendor_id) if vendor_id else "ok"
    if claimed == "taken":
        return DUPLICATE_MESSAGE
    if previous and previous != gstin:
        release(previous, vendor_id)
    same = previous == gstin and int(vendor.get("gst_verified") or 0) == 1 and not force
    if same and isinstance(vendor.get("gst_details"), dict) and _text((vendor.get("gst_details") or {}).get("legal_name")):
        vendor["gst_verification_state"] = "verified"
        return None
    result = classify(
        gstin,
        _text(vendor.get("shop_name")),
        _text(vendor.get("state")),
        _text(vendor.get("contact_person")),
        lookup=lookup,
    )
    if result.get("state") == "invalid" and result.get("ok") is False and result.get("message") == FORMAT_MESSAGE:
        if previous != gstin:
            release(gstin, vendor_id)
        return FORMAT_MESSAGE
    _store_result(vendor, result, force_retry=result.get("state") == "unavailable")
    return None


def _store_result(vendor: dict, result: dict, *, force_retry: bool = False) -> None:
    state = result.get("state") or ""
    details = result.get("details") if isinstance(result.get("details"), dict) else {}
    vendor["gstin"] = result.get("gstin") or vendor.get("gstin") or ""
    vendor["gst_details"] = details or None
    vendor["gst_status"] = _text(details.get("status"))
    vendor["gst_verification_state"] = state
    vendor["gst_match_notes"] = result.get("match_notes") or []
    vendor["gst_failure_reason"] = "" if state == "verified" else (result.get("message") or "")
    vendor["gst_last_checked_at"] = _now()
    log = list(vendor.get("gst_verification_log") or [])
    log.append(_history_entry(result))
    vendor["gst_verification_log"] = log[-20:]
    if state == "verified":
        vendor["gst_verified"] = 1
        vendor["gst_verified_at"] = _now()
        vendor["gst_rejection_reason"] = ""
        vendor["gst_retry_count"] = 0
        vendor["gst_retry_at"] = ""
    else:
        vendor["gst_verified"] = 0
        if state != "verified":
            vendor["gst_verified_at"] = vendor.get("gst_verified_at") if state == "needs_review" else ""
        if force_retry:
            count = int(vendor.get("gst_retry_count") or 0) + 1
            vendor["gst_retry_count"] = count
            vendor["gst_retry_at"] = _retry_at(count)
        elif state != "unavailable":
            vendor["gst_retry_count"] = 0
            vendor["gst_retry_at"] = ""


def public_message(vendor: dict) -> str:
    state = _text(vendor.get("gst_verification_state"))
    if int(vendor.get("gst_verified") or 0) == 1 or state == "verified":
        return SUCCESS_MESSAGE
    if state == "needs_review":
        return REVIEW_MESSAGE
    if state == "unavailable":
        return UNAVAILABLE_MESSAGE
    if state == "invalid":
        details = vendor.get("gst_details") if isinstance(vendor.get("gst_details"), dict) else {}
        status = _text(details.get("status"))
        if status and status.lower() != "active":
            return f"This GSTIN is {status}."
        return INVALID_MESSAGE
    if _text(vendor.get("gstin")):
        return "GST details are saved. Verification is not complete yet."
    return "Saved. Add GST details to get the verified stamp."


def apply_result_to_vendor(vendor: dict, result: dict) -> None:
    _store_result(vendor, result, force_retry=result.get("state") == "unavailable")


def pending_for_batch(row: dict) -> bool:
    gstin = normalize_gstin(_text(row.get("gstin")))
    if gstin == "":
        return False
    return int(row.get("gst_verified") or 0) != 1


def due_for_retry(row: dict, now: datetime | None = None) -> bool:
    if int(row.get("gst_verified") or 0) == 1:
        return False
    if _text(row.get("gst_verification_state")) != "unavailable":
        return False
    stamp = _text(row.get("gst_retry_at"))
    if stamp == "":
        return True
    moment = now or datetime.now(timezone.utc)
    try:
        due = datetime.strptime(stamp[:19], "%Y-%m-%d %H:%M:%S").replace(tzinfo=timezone.utc)
    except ValueError:
        return True
    return due <= moment


def batch_verify(rows: list[dict], *, lookup=None, limit: int = 40, retries_only: bool = False) -> dict:
    approved = []
    review = []
    invalid = []
    unavailable = []
    skipped = 0
    processed = 0
    for row in rows:
        if processed >= limit:
            skipped += 1
            continue
        if retries_only and not due_for_retry(row):
            continue
        if not pending_for_batch(row) and not retries_only:
            continue
        gstin = normalize_gstin(_text(row.get("gstin")))
        result = classify(
            gstin,
            _text(row.get("shop_name")),
            _text(row.get("state")),
            _text(row.get("contact_person")),
            lookup=lookup,
        )
        apply_result_to_vendor(row, result)
        processed += 1
        bucket = result.get("state")
        item = {"id": int(row.get("id") or 0), "gstin": gstin, "shop_name": _text(row.get("shop_name")), "state": bucket}
        if bucket == "verified":
            approved.append(item)
        elif bucket == "needs_review":
            review.append(item)
        elif bucket == "invalid":
            invalid.append(item)
        else:
            unavailable.append(item)
    return {
        "success": True,
        "processed": processed,
        "approved": approved,
        "needs_review": review,
        "invalid": invalid,
        "unavailable": unavailable,
        "skipped": skipped,
        "message": (
            f"Checked {processed} GSTIN(s). "
            f"{len(approved)} auto-verified, {len(review)} need review, "
            f"{len(invalid)} invalid, {len(unavailable)} unavailable."
        ),
    }


def retry_vendor_id(dealer_id: int, *, lookup=None) -> dict:
    from firebase_admin import firestore

    snap = firestore.client().collection("vendors").document(str(int(dealer_id))).get()
    if not snap.exists:
        return {"success": False, "message": "Dealer not found."}
    row = snap.to_dict() or {}
    row["_ref"] = snap.reference
    gstin = normalize_gstin(_text(row.get("gstin")))
    if gstin == "":
        return {"success": False, "message": "This dealer has no GSTIN on file."}
    error = apply_gst(row, gstin, force=True, lookup=lookup)
    if error:
        return {"success": False, "message": error}
    persist_vendor(row)
    return {
        "success": True,
        "message": public_message(row),
        "verification_state": row.get("gst_verification_state") or "",
        "verified": int(row.get("gst_verified") or 0) == 1,
        "id": int(row.get("id") or dealer_id),
    }


def persist_vendor(row: dict) -> None:
    ref = row.get("_ref")
    if ref is None:
        from firebase_admin import firestore

        vendor_id = int(row.get("id") or 0)
        if vendor_id <= 0:
            return
        ref = firestore.client().collection("vendors").document(str(vendor_id))
    payload = {key: value for key, value in row.items() if key != "_ref"}
    ref.set(payload, merge=True)


def run_batch_from_firestore(*, retries_only: bool = False, limit: int = 40, lookup=None) -> dict:
    from firebase_admin import firestore

    rows = []
    for doc in firestore.client().collection("vendors").stream():
        row = doc.to_dict() or {}
        row["_ref"] = doc.reference
        rows.append(row)
    summary = batch_verify(rows, lookup=lookup, limit=limit, retries_only=retries_only)
    touched = {item["id"] for group in ("approved", "needs_review", "invalid", "unavailable") for item in summary[group]}
    for row in rows:
        if int(row.get("id") or 0) in touched:
            persist_vendor(row)
    return summary
