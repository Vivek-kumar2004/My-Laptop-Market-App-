from __future__ import annotations

from official_messages import (
    cancel_campaign,
    compose,
    list_campaigns,
    preview_recipients,
    save_template,
    templates,
)
from official_account import OFFICIAL_LOGO, OFFICIAL_SHOP_NAME

CAMPAIGN_TYPES = [
    ("general", "General Announcement"),
    ("promotional", "Promotional Offer"),
    ("new_feature", "New Feature"),
    ("app_update", "App Update"),
    ("stock_reminder", "Stock Upload Reminder"),
    ("requirement_reminder", "Requirement Reminder"),
    ("inactive_dealer", "Inactive Dealer Reminder"),
    ("welcome", "Welcome Message"),
    ("festival", "Festival Greetings"),
    ("maintenance", "Maintenance Notice"),
    ("custom", "Custom Message"),
]

DELIVERY_METHODS = [
    ("push", "Push Notification Only"),
    ("in_app", "Official In-App Message Only"),
    ("both", "Both Push and In-App Message"),
]

AUDIENCE_FILTERS = [
    ("all", "All eligible dealers"),
    ("individual", "Individual dealer"),
    ("selected", "Multiple selected dealers"),
    ("new", "Newly registered dealers"),
    ("registered_today", "Dealers registered today"),
    ("registered_yesterday", "Dealers registered yesterday"),
    ("registered_range", "Dealers registered within a custom date range"),
    ("verified", "Verified dealers"),
    ("unverified", "Unverified dealers"),
    ("never_stock", "Dealers who never uploaded stock"),
    ("never_requirements", "Dealers who never posted requirements"),
    ("never_shorts", "Dealers who never uploaded Shorts"),
    ("inactive_7", "Inactive for 7 days"),
    ("inactive_15", "Inactive for 15 days"),
    ("inactive_30", "Inactive for 30 days"),
    ("city", "Specific city"),
    ("state", "Specific state"),
    ("category", "Specific product category"),
    ("android", "Android users"),
    ("ios", "iOS users"),
    ("outdated", "Users with outdated application versions"),
]

ACTION_BUTTONS = {
    "Update Now": "mylaptopmarket://update",
    "Upload Stock": "mylaptopmarket://sell",
    "Post Requirement": "mylaptopmarket://requirement",
    "Explore Market": "mylaptopmarket://market",
    "Watch Shorts": "mylaptopmarket://shorts",
    "Complete Profile": "mylaptopmarket://profile",
    "Submit GST": "mylaptopmarket://gst",
    "Contact Support": "mylaptopmarket://support",
    "View Product": "mylaptopmarket://product",
    "Learn More": "https://mylaptopmarket.com",
    "Explore Now": "mylaptopmarket://market",
    "Upload Short": "mylaptopmarket://shorts",
}

PLAY_STORE = "https://play.google.com/store/apps/details?id=com.mylaptopmarket"
APP_STORE = "https://apps.apple.com/in/app/my-laptop-market/id6811815946"


def catalog() -> dict:
    return {
        "success": True,
        "types": [{"id": key, "label": label} for key, label in CAMPAIGN_TYPES],
        "delivery_methods": [{"id": key, "label": label} for key, label in DELIVERY_METHODS],
        "audiences": [{"id": key, "label": label} for key, label in AUDIENCE_FILTERS],
        "actions": [{"label": label, "link": link} for label, link in ACTION_BUTTONS.items()],
        "official": {
            "name": OFFICIAL_SHOP_NAME,
            "logo": OFFICIAL_LOGO,
            "verified": True,
            "label": "Official Account",
        },
        "stores": {"android": PLAY_STORE, "ios": APP_STORE},
        "timezone": "Asia/Kolkata",
    }


def preview(body: dict) -> dict:
    payload = preview_recipients(body)
    payload["official"] = catalog()["official"]
    return payload


def save(req, admin: dict | None) -> tuple[dict, int]:
    return compose(req, admin)


def campaigns(status: str = "") -> dict:
    payload = list_campaigns(status)
    rows = payload.get("data") or []
    if status == "draft":
        rows = [row for row in rows if row.get("status") == "draft"]
    elif status == "scheduled":
        rows = [row for row in rows if row.get("status") == "scheduled"]
    elif status == "queued":
        rows = [row for row in rows if row.get("status") in {"queued", "sending"}]
    elif status == "sent":
        rows = [row for row in rows if row.get("status") in {"sent", "partial", "failed"}]
    payload["data"] = rows
    return payload


def analytics(range_preset: str = "last_30", start: str = "", end: str = "") -> dict:
    from admin_data import date_window, _in_window

    payload = list_campaigns("")
    window_start, window_end = date_window(range_preset, start, end)
    rows = []
    totals = {
        "eligible": 0,
        "sent": 0,
        "push_accepted": 0,
        "confirmed_deliveries": 0,
        "read": 0,
        "replies": 0,
        "failed": 0,
        "opens": None,
        "action_clicks": None,
        "opt_outs": None,
    }
    for row in payload.get("data") or []:
        if range_preset and range_preset != "all_time" and not _in_window(row.get("created_at"), window_start, window_end):
            continue
        rows.append(row)
        totals["eligible"] += int(row.get("eligible") or row.get("recipient_count") or 0)
        totals["sent"] += int(row.get("sent") or 0)
        totals["push_accepted"] += int(row.get("push_accepted") or 0)
        totals["confirmed_deliveries"] += int(row.get("confirmed_deliveries") or row.get("delivered") or 0)
        totals["read"] += int(row.get("read") or 0)
        totals["replies"] += int(row.get("replies") or 0)
        totals["failed"] += int(row.get("failed") or 0)
    return {
        "success": True,
        "data": rows,
        "totals": totals,
        "note": "Push requests accepted by the provider are not confirmed device deliveries. Opens, action clicks and opt-outs stay unavailable until those events are recorded.",
        "timezone": "Asia/Kolkata",
    }


def duplicate(campaign_id: str, admin: dict | None) -> tuple[dict, int]:
    from firebase_admin import firestore

    snap = firestore.client().collection("official_campaigns").document(campaign_id).get()
    if not snap.exists:
        return {"success": False, "message": "Campaign not found"}, 404
    row = snap.to_dict() or {}

    class _Req:
        form = None
        files = None

        def get_json(self, silent=True):
            return {
                "action": "draft",
                "audience": row.get("audience") or "selected",
                "dealer_ids": row.get("dealer_ids") or [],
                "filters": row.get("filters") or [],
                "title": row.get("title"),
                "internal_name": f"Copy of {row.get('internal_name') or row.get('title') or campaign_id}",
                "body_en": row.get("body_en"),
                "body_hi": row.get("body_hi"),
                "campaign_type": row.get("campaign_type"),
                "delivery_method": row.get("delivery_method") or "both",
                "image_url": row.get("image_url"),
                "banner_url": row.get("banner_url"),
                "pdf_url": row.get("pdf_url"),
                "app_link": row.get("app_link"),
                "website_link": row.get("website_link"),
                "cta": row.get("action"),
                "product_id": row.get("product_id"),
                "allow_replies": row.get("allow_replies", True),
                "send_push": row.get("send_push", True),
            }

    return compose(_Req(), admin)


def cancel(campaign_id: str, admin: dict | None) -> tuple[dict, int]:
    return cancel_campaign(campaign_id, admin)


def marketing_templates() -> dict:
    return templates()


def store_template(template_id: str, body: dict) -> tuple[dict, int]:
    return save_template(template_id, body)
