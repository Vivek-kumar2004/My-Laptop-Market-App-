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


def dealer_display_name(row: dict) -> str:
    for key in ("shop_name", "contact_person", "username", "email", "mobile"):
        value = _text(row.get(key))
        if value:
            return value
    dealer_id = _int(row.get("id"))
    return f"Dealer #{dealer_id}" if dealer_id else "Incomplete registration"


def _public_dealer(row: dict) -> dict:
    status = _int(row.get("status"))
    application = _text(row.get("application_status"))
    if not application:
        application = "approved" if status == 1 else "pending"
    display = dealer_display_name(row)
    last_active = _text(row.get("last_active"))
    return {
        "id": _int(row.get("id")),
        "shop_name": _text(row.get("shop_name")) or display,
        "display_name": display,
        "username": _text(row.get("username")),
        "contact_person": _text(row.get("contact_person")),
        "mobile": _text(row.get("mobile")),
        "email": _text(row.get("email")),
        "location": _text(row.get("location") or row.get("city")),
        "city": _text(row.get("city") or row.get("location")),
        "state": _text(row.get("state") or row.get("state_name")),
        "logo": _text(row.get("logo") or row.get("logo_url")),
        "gstin": _text(row.get("gstin")),
        "gst_verified": bool(row.get("gst_verified")),
        "gst_verification_state": _text(row.get("gst_verification_state")),
        "gst_status": _text(row.get("gst_status")),
        "gst_legal_name": _text(row.get("gst_legal_name")),
        "gst_failure_reason": _text(row.get("gst_failure_reason")),
        "gst_last_checked_at": _text(row.get("gst_last_checked_at")),
        "gst_retry_label": _text(row.get("gst_retry_label")),
        "gst_details": row.get("gst_details") or {},
        "logo_url": _text(row.get("logo_url") or row.get("logo")),
        "shop_photo_url": _text(row.get("shop_photo_url") or row.get("shop_photo")),
        "billing_address": _text(row.get("billing_address")),
        "status": status,
        "account_status": "Enabled" if status == 1 else "Disabled",
        "application_status": application,
        "created_at": _text(row.get("created_at")),
        "created_label": ist_label(row.get("created_at")),
        "last_active": last_active,
        "last_active_label": ist_label(last_active) if last_active else "",
        "admin_warning": _text(row.get("admin_warning")),
        "subscription_end": _text(row.get("subscription_end")),
        "subscription_status": "Active" if _text(row.get("subscription_end")) else "",
        "app_version": _text(row.get("app_version")),
    }


def analytics_payload(preset: str = "last_30", start: str = "", end: str = "") -> dict:
    payload = analytics(preset, start, end)
    dealers = filter_dealers({})
    pending = [row for row in dealers if _int(row.get("status")) != 1 and _text(row.get("application_status")) not in {"rejected", "suspended"}]
    cards = dict(payload.get("cards") or {})
    cards["pending_approvals"] = len(pending)
    cards["enabled_accounts"] = cards.get("active_accounts")
    cards["disabled_accounts"] = cards.get("inactive_accounts")
    cards["pending_corrections"] = cards.get("reported_listings") or 0
    payload["cards"] = cards
    overall = dict(payload.get("overall") or {})
    overall["pending_approvals"] = len(pending)
    payload["overall"] = overall
    payload["pending_dealers"] = [_public_dealer(row) for row in pending[:12]]
    recent = [row for row in dealers if _text(row.get("last_active"))]
    recent.sort(key=lambda row: _text(row.get("last_active")), reverse=True)
    payload["recently_active_dealers"] = [_public_dealer(row) for row in recent[:8]]
    period = dict(payload.get("period") or {})
    period["preset"] = preset
    payload["period"] = period
    payload["timezone"] = "Asia/Kolkata"
    cards = dict(payload.get("cards") or {})
    cards["buyer_requirements"] = cards.get("active_requirements")
    cards["published_shorts"] = cards.get("total_shorts")
    cards["unread_official_messages"] = cards.get("unread_support")
    payload["cards"] = cards
    overall = dict(payload.get("overall") or {})
    overall["new_registrations_today"] = cards.get("new_registrations_today")
    overall["buyer_requirements"] = cards.get("active_requirements")
    overall["published_shorts"] = cards.get("total_shorts")
    overall["unread_official_messages"] = cards.get("unread_support")
    overall["recently_active"] = cards.get("recently_active_7d")
    payload["overall"] = overall
    return payload


def _apply_tab(mapped: list[dict], tab: str) -> list[dict]:
    if tab in {"pending", "pending_approval"}:
        return [row for row in mapped if row["application_status"] in {"pending", ""} and row["status"] != 1]
    if tab == "approved":
        return [row for row in mapped if row["status"] == 1]
    if tab == "rejected":
        return [row for row in mapped if row["application_status"] == "rejected"]
    if tab in {"information_requested", "info"}:
        return [row for row in mapped if row["application_status"] == "information_requested"]
    if tab == "suspended":
        return [row for row in mapped if row["application_status"] == "suspended" or (row["status"] != 1 and row["application_status"] not in {"pending", "rejected", "information_requested"})]
    if tab in {"gst_verified", "verified"}:
        return [row for row in mapped if row["gst_verified"]]
    if tab in {"gst_unverified", "unverified"}:
        return [row for row in mapped if not row["gst_verified"]]
    return mapped


def dealers_payload(args: dict | None = None) -> dict:
    args = dict(args or {})
    tab = _text(args.get("tab") or "all").lower() or "all"
    if tab in {"gst_verified", "verified"}:
        args["gst"] = "verified"
    elif tab in {"gst_unverified", "unverified"}:
        args["gst"] = "unverified"
    elif tab in {"android", "ios"}:
        args["platform"] = tab
    elif tab in {"recently_active", "recent_active"}:
        args["filter"] = "recently_active"
    elif tab == "inactive":
        args["filter"] = "inactive"
    sort = _text(args.get("sort"))
    if sort in {"newest", "created_desc"}:
        args["sort"] = "created_at"
        args["dir"] = "desc"
    elif sort in {"oldest", "created_asc"}:
        args["sort"] = "created_at"
        args["dir"] = "asc"
    rows = filter_dealers(args)
    mapped = _apply_tab([_public_dealer(row) for row in rows], tab)
    page = max(1, _int(args.get("page") or 1))
    size = min(50, max(10, _int(args.get("size") or 25)))
    start = (page - 1) * size
    pages = max(1, (len(mapped) + size - 1) // size)
    query_only = {"q": args.get("q") or ""}
    pool = [_public_dealer(row) for row in filter_dealers(query_only)]
    counts = {
        "all": len(pool),
        "pending": len(_apply_tab(pool, "pending")),
        "approved": len(_apply_tab(pool, "approved")),
        "rejected": len(_apply_tab(pool, "rejected")),
        "suspended": len(_apply_tab(pool, "suspended")),
        "gst_verified": sum(1 for row in pool if row["gst_verified"]),
        "gst_unverified": sum(1 for row in pool if not row["gst_verified"]),
        "recently_active": len(filter_dealers({**query_only, "filter": "recently_active"})),
        "inactive": len(filter_dealers({**query_only, "filter": "inactive"})),
        "android": len(filter_dealers({**query_only, "platform": "android"})),
        "ios": len(filter_dealers({**query_only, "platform": "ios"})),
    }
    return {
        "success": True,
        "dealers": mapped[start : start + size],
        "total": len(mapped),
        "page": page,
        "size": size,
        "pages": pages,
        "counts": counts,
    }


def dealer_profile(dealer_id: int) -> tuple[dict, int]:
    from admin_dealer_manage import complete_profile

    payload, status = complete_profile(dealer_id)
    if status >= 400:
        return payload, status
    dealer = dealer_by_id(dealer_id) or {}
    public = _public_dealer(dealer) if dealer else {}
    public.update(payload.get("dealer") or {})
    payload["dealer"] = public
    payload["notes"] = (payload.get("records") or {}).get("notes") or []
    payload.pop("full_records", None)
    return payload, 200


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
    invalid = []
    review = []
    unavailable = []
    for row in filter_dealers({}):
        item = _public_dealer(row)
        if not item["gstin"]:
            continue
        state = _text(item.get("gst_verification_state"))
        if item["gst_verified"] or state == "verified":
            verified.append(item)
        elif state == "invalid":
            invalid.append(item)
        elif state == "unavailable":
            unavailable.append(item)
        elif state == "needs_review":
            review.append(item)
        else:
            pending.append(item)
    return {
        "success": True,
        "pending": (review + unavailable + pending)[:80],
        "needs_review": review[:80],
        "invalid": invalid[:80],
        "unavailable": unavailable[:80],
        "verified": verified[:80],
        "unresolved": (review + unavailable + pending)[:80],
    }


def warnings_payload() -> dict:
    from admin_warnings import list_warnings

    return {"success": True, "warnings": list_warnings()}
