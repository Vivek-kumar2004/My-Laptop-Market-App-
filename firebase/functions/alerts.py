import re

from firebase_admin import firestore


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _shop(vendor_id: int) -> str:
    doc = firestore.client().collection("vendors").document(str(vendor_id)).get()
    if not doc.exists:
        return "A vendor"
    row = doc.to_dict() or {}
    name = _text(row.get("shop_name")) or _text(row.get("username"))
    return name or "A vendor"


def _others(vendor_id: int) -> list[int]:
    ids = []
    for doc in firestore.client().collection("vendors").stream():
        row = doc.to_dict() or {}
        other = int(row.get("id") or 0)
        if other != vendor_id and int(row.get("status") or 0) == 1:
            ids.append(other)
    return ids


def product_posted(vendor_id: int, product_name: str, product_id: int, status: int) -> None:
    try:
        if int(status) != 1:
            return
        from notification_engine import notify_new_lot

        doc = firestore.client().collection("products").document(str(product_id)).get()
        product = doc.to_dict() or {
            "id": product_id,
            "vendor_id": vendor_id,
            "product_name": product_name,
            "status": status,
        }
        notify_new_lot(product)
    except Exception:
        return


def message_sent(sender_id: int, receiver_id: int, text: str, message_id: int = 0) -> None:
    try:
        from notification_engine import notify_chat

        notify_chat(sender_id, receiver_id, text, message_id)
    except Exception:
        preview = re.sub(r"\s+", " ", _text(text))
        if len(preview) > 80:
            preview = preview[:77] + "..."
        return
