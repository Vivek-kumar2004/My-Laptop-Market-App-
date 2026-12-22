from __future__ import annotations

from firebase_admin import firestore

from admin_data import analytics, date_window, dealer_by_id, dealer_records, filter_dealers, global_search, ist_label


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _int(value) -> int:
    try:
        return int(value or 0)
    except (TypeError, ValueError):
        return 0


def _public_dealer(row: dict) -> dict:
    status = _int(row.get("status"))
    application = _text(row.get("application_status"))
    if not application:
        application = "approved" if status == 1 else "pending"
    return {
        "id": _int(row.get("id")),
        "shop_name": _text(row.get("shop_name")),
        "username": _text(row.get("username")),
        "contact_person": _text(row.get("contact_person")),
        "mobile": _text(row.get("mobile")),
        "email": _text(row.get("email")),
        "location": _text(row.get("location") or row.get("city")),
        "state": _text(row.get("state")),
        "gstin": _text(row.get("gstin")),
        "gst_verified": bool(row.get("gst_verified")),
        "gst_details": row.get("gst_details") or {},
        "logo_url": _text(row.get("logo_url") or row.get("logo")),
        "shop_photo_url": _text(row.get("shop_photo_url") or row.get("shop_photo")),
        "billing_address": _text(row.get("billing_address")),
        "status": status,
        "application_status": application,
        "created_at": _text(row.get("created_at")),
        "created_label": ist_label(row.get("created_at")),
        "admin_warning": _text(row.get("admin_warning")),
        "subscription_end": _text(row.get("subscription_end")),
    }


def analytics_payload(preset: str = "last_30", start: str = "", end: str = "") -> dict:
    payload = analytics(preset, start, end)
    dealers = filter_dealers({})
    pending = [row for row in dealers if _int(row.get("status")) != 1 and _text(row.get("application_status")) not in {"rejected", "suspended"}]
    window_start, window_end = date_window(preset, start, end)
    period_new = 0
    if window_start and window_end:
        from admin_data import _in_window

        period_new = sum(1 for row in dealers if _in_window(row.get("created_at"), window_start, window_end))
    cards = dict(payload.get("cards") or {})
    cards["pending_approvals"] = len(pending)
    cards["enabled_accounts"] = cards.get("active_accounts")
    cards["disabled_accounts"] = cards.get("inactive_accounts")
    cards["pending_corrections"] = cards.get("reported_listings") or 0
    payload["cards"] = cards
    payload["pending_dealers"] = [_public_dealer(row) for row in pending[:12]]
    payload["period"] = {"new_registrations": period_new, "preset": preset}
    payload["timezone"] = "Asia/Kolkata"
    return payload


def dealers_payload(args: dict | None = None) -> dict:
    args = args or {}
    tab = _text(args.get("tab") or args.get("status") or "all").lower()
    rows = filter_dealers(args)
    mapped = [_public_dealer(row) for row in rows]
    if tab in {"pending", "pending_approval"}:
        mapped = [row for row in mapped if row["application_status"] in {"pending", ""} and row["status"] != 1]
    elif tab == "approved":
        mapped = [row for row in mapped if row["status"] == 1]
    elif tab == "rejected":
        mapped = [row for row in mapped if row["application_status"] == "rejected"]
    elif tab in {"information_requested", "info"}:
        mapped = [row for row in mapped if row["application_status"] == "information_requested"]
    elif tab == "suspended":
        mapped = [row for row in mapped if row["application_status"] == "suspended" or (row["status"] != 1 and row["application_status"] not in {"pending", "rejected", "information_requested"})]
    page = max(1, _int(args.get("page") or 1))
    size = min(50, max(10, _int(args.get("size") or 25)))
    start = (page - 1) * size
    return {"success": True, "dealers": mapped[start : start + size], "total": len(mapped), "page": page}


def dealer_profile(dealer_id: int) -> tuple[dict, int]:
    dealer = dealer_by_id(dealer_id)
    if dealer is None:
        return {"success": False, "message": "Dealer not found."}, 404
    records = dealer_records(dealer_id)
    notes = []
    for doc in firestore.client().collection("admin_notes").where("dealer_id", "==", int(dealer_id)).stream():
        row = doc.to_dict() or {}
        notes.append({"id": doc.id, "note": _text(row.get("note")), "created_at": _text(row.get("created_at"))})
    return {
        "success": True,
        "dealer": _public_dealer(dealer),
        "records": {
            "products": records.get("products") or [],
            "requirements": records.get("requirements") or [],
            "shorts": records.get("shorts") or [],
            "invoices": records.get("invoices") or [],
            "warnings": records.get("warnings") or [],
            "timeline": records.get("timeline") or [],
            "official": records.get("official") or [],
        },
        "notes": notes,
    }, 200


def search_payload(query: str) -> dict:
    return global_search(query)


def _send_status_message(dealer_id: int, title: str, body: str, event_key: str) -> None:
    from official_account import official_vendor_id
    from messages import send_official_message

    send_official_message(
        official_vendor_id(),
        dealer_id,
        body,
        extra={"official": 1, "allow_replies": True, "title": title, "client_message_id": event_key},
        send_push=True,
    )


def approve_dealer(dealer_id: int, admin: dict | None = None) -> tuple[dict, int]:
    from admin_api import activate
    from moderation import audit

    dealer = dealer_by_id(dealer_id)
    if dealer is None:
        return {"success": False, "message": "Dealer not found."}, 404
    if _int(dealer.get("status")) == 1:
        return {"success": True, "duplicate": True, "message": "Dealer is already approved.", "dealer": _public_dealer(dealer)}, 200
    payload, status = activate(dealer_id)
    if status >= 400:
        return payload, status
    firestore.client().collection("vendors").document(str(dealer_id)).set(
        {"application_status": "approved", "rejection_reason": "", "info_request": ""},
        merge=True,
    )
    name = _text(dealer.get("shop_name")) or "Dealer"
    _send_status_message(
        dealer_id,
        "Your account has been approved! 🎉",
        (
            f"Hello {name},\n\nWelcome to My Laptop Market!\n\n"
            "Your account has been approved. You can now explore available stock, upload products and connect with dealers.\n\n"
            "Team My Laptop Market"
        ),
        f"approval-{dealer_id}",
    )
    audit(admin, "approve", "dealer", dealer_id, {})
    fresh = dealer_by_id(dealer_id) or dealer
    return {"success": True, "message": "Dealer approved.", "dealer": _public_dealer(fresh)}, 200


def reject_dealer(dealer_id: int, reason: str, admin: dict | None = None) -> tuple[dict, int]:
    from moderation import audit

    dealer = dealer_by_id(dealer_id)
    if dealer is None:
        return {"success": False, "message": "Dealer not found."}, 404
    reason = _text(reason)
    if reason == "":
        return {"success": False, "message": "A rejection reason is required."}, 422
    if _text(dealer.get("application_status")) == "rejected" and _int(dealer.get("status")) != 1:
        return {"success": True, "duplicate": True, "message": "Application is already rejected."}, 200
    firestore.client().collection("vendors").document(str(dealer_id)).set(
        {"status": 0, "application_status": "rejected", "rejection_reason": reason[:500]},
        merge=True,
    )
    name = _text(dealer.get("shop_name")) or "Dealer"
    _send_status_message(
        dealer_id,
        "Application update",
        f"Hello {name},\n\nYour My Laptop Market application was not approved.\n\n{reason}\n\nYou can contact support if you need help.\n\nTeam My Laptop Market",
        f"reject-{dealer_id}-{reason[:24]}",
    )
    audit(admin, "reject", "dealer", dealer_id, {"reason": reason[:120]})
    return {"success": True, "message": "Application rejected."}, 200


def request_information(dealer_id: int, instructions: str, admin: dict | None = None) -> tuple[dict, int]:
    from moderation import audit

    dealer = dealer_by_id(dealer_id)
    if dealer is None:
        return {"success": False, "message": "Dealer not found."}, 404
    instructions = _text(instructions)
    if instructions == "":
        return {"success": False, "message": "Instructions are required."}, 422
    firestore.client().collection("vendors").document(str(dealer_id)).set(
        {"application_status": "information_requested", "info_request": instructions[:800]},
        merge=True,
    )
    name = _text(dealer.get("shop_name")) or "Dealer"
    _send_status_message(
        dealer_id,
        "Additional Information Required",
        (
            f"Hello {name},\n\nWe need some additional information to complete your account verification.\n\n"
            f"{instructions}\n\nPlease update your information or contact our support team.\n\nTeam My Laptop Market"
        ),
        f"info-{dealer_id}-{instructions[:24]}",
    )
    audit(admin, "request_info", "dealer", dealer_id, {})
    return {"success": True, "message": "Information requested."}, 200


def audit_payload(limit: int = 50) -> dict:
    rows = []
    query = firestore.client().collection("admin_audit").limit(max(1, min(limit, 100)))
    for doc in query.stream():
        row = doc.to_dict() or {}
        rows.append(
            {
                "id": doc.id,
                "action": _text(row.get("action")),
                "target": _text(row.get("target") or row.get("entity")),
                "target_id": _text(row.get("target_id") or row.get("id")),
                "admin": _text(row.get("admin_username") or row.get("username")),
                "created_at": _text(row.get("created_at")),
            }
        )
    rows.sort(key=lambda item: item.get("created_at") or "", reverse=True)
    return {"success": True, "events": rows}


def gst_queue() -> dict:
    pending = []
    verified = []
    for row in filter_dealers({}):
        item = _public_dealer(row)
        if item["gstin"] and not item["gst_verified"]:
            pending.append(item)
        elif item["gst_verified"]:
            verified.append(item)
    return {"success": True, "pending": pending[:80], "verified": verified[:80]}


def warnings_payload() -> dict:
    from admin_warnings import list_warnings

    return {"success": True, "warnings": list_warnings()}
