from datetime import datetime, timezone

from firebase_admin import firestore


def _text(value) -> str:
    if value is None:
        return ""
    return str(value)


def _stamp(value) -> str:
    text = _text(value).strip().replace("Z", "").replace("T", " ")
    return text[:19]


def _iso_z(value) -> str:
    stamp = _stamp(value)
    if not stamp:
        return ""
    return stamp.replace(" ", "T") + ".000000Z"


def _iso_offset(value) -> str:
    stamp = _stamp(value)
    if not stamp:
        return ""
    return stamp.replace(" ", "T") + "+00:00"


def _now_stamp() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


def _message_row(data: dict) -> dict:
    return {
        "id": int(data.get("id") or 0),
        "sender_id": int(data.get("sender_id") or 0),
        "receiver_id": int(data.get("receiver_id") or 0),
        "message": _text(data.get("message")),
        "is_read": int(data.get("is_read") or 0),
        "created_at": _iso_z(data.get("created_at")),
        "updated_at": _iso_z(data.get("updated_at") or data.get("created_at")),
        "title": _text(data.get("title")),
        "image_url": _text(data.get("image_url")),
        "pdf_url": _text(data.get("pdf_url")),
        "app_link": _text(data.get("app_link")),
        "product_id": data.get("product_id"),
        "official": int(data.get("official") or 0),
        "allow_replies": bool(data.get("allow_replies", True)),
        "delivered": int(data.get("delivered") or 0),
        "client_message_id": _text(data.get("client_message_id")),
    }


def _vendor(client, vendor_id: int):
    doc = client.collection("vendors").document(str(vendor_id)).get()
    if not doc.exists:
        return None
    return doc.to_dict() or {}


def conversations(vendor_id: int) -> dict:
    try:
        from official_messages import mark_delivered_for_dealer

        mark_delivered_for_dealer(vendor_id)
    except Exception:
        pass
    client = firestore.client()
    rows = []
    for doc in client.collection("messages").where("sender_id", "==", vendor_id).stream():
        rows.append(doc.to_dict() or {})
    for doc in client.collection("messages").where("receiver_id", "==", vendor_id).stream():
        rows.append(doc.to_dict() or {})

    latest = {}
    unread = {}
    for row in rows:
        sender = int(row.get("sender_id") or 0)
        receiver = int(row.get("receiver_id") or 0)
        contact_id = receiver if sender == vendor_id else sender
        stamp = _stamp(row.get("created_at"))
        current = latest.get(contact_id)
        if current is None or stamp > _stamp(current.get("created_at")):
            latest[contact_id] = row
        if sender == contact_id and receiver == vendor_id and int(row.get("is_read") or 0) == 0:
            unread[contact_id] = unread.get(contact_id, 0) + 1

    items = []
    vendors = {}
    refs = [client.collection("vendors").document(str(contact_id)) for contact_id in latest]
    if refs:
        for snap in client.get_all(refs):
            if snap.exists:
                row = snap.to_dict() or {}
                vendors[int(row.get("id") or snap.id)] = row
    for contact_id, last in latest.items():
        vendor = vendors.get(int(contact_id))
        if not vendor:
            continue
        from official_account import official_public_fields, replies_allowed_for

        extra = official_public_fields(vendor)
        items.append(
            {
                "contact_id": int(vendor.get("id") or contact_id),
                "contact_name": vendor.get("shop_name") or vendor.get("username") or "",
                "last_message": _text(last.get("message")),
                "last_message_time": _iso_offset(last.get("created_at")),
                "unread_count": unread.get(contact_id, 0),
                "contact_logo_url": extra.get("contact_logo_url") or vendor.get("logo_url") or vendor.get("logo"),
                "is_official": extra.get("is_official") or 0,
                "official_verified": extra.get("official_verified") or 0,
                "account_type": extra.get("account_type"),
                "account_label": extra.get("account_label"),
                "gst_verified": 0 if extra.get("is_official") else int(vendor.get("gst_verified") or 0),
                "replies_allowed": replies_allowed_for(vendor_id, int(vendor.get("id") or contact_id)),
            }
        )
    items.sort(key=lambda row: row["last_message_time"], reverse=True)
    try:
        from official_account import official_public_fields, official_vendor, official_vendor_id

        official_id = official_vendor_id()
        if official_id and vendor_id != official_id and not any(int(item.get("contact_id") or 0) == official_id for item in items):
            official = official_vendor() or {}
            extra = official_public_fields(official)
            items.insert(
                0,
                {
                    "contact_id": official_id,
                    "contact_name": official.get("shop_name") or "My Laptop Market",
                    "last_message": "Contact support",
                    "last_message_time": "",
                    "unread_count": 0,
                    "contact_logo_url": extra.get("contact_logo_url"),
                    "is_official": 1,
                    "official_verified": 1,
                    "account_type": "official",
                    "account_label": "Official Account",
                    "replies_allowed": True,
                },
            )
        for item in items:
            if int(item.get("is_official") or 0) == 1:
                item["replies_allowed"] = True
    except Exception:
        pass
    return {"success": True, "conversations": items}


def _shop(client, vendor_id: int, cache: dict) -> str:
    if vendor_id in cache:
        return cache[vendor_id]
    vendor = _vendor(client, vendor_id)
    name = ""
    if vendor:
        name = _text(vendor.get("shop_name") or vendor.get("username")).strip()
    cache[vendor_id] = name or f"Vendor {vendor_id}"
    return cache[vendor_id]


def admin_threads() -> list[dict]:
    """Read-only list of vendor-to-vendor chats. Does not mark messages read."""
    client = firestore.client()
    threads: dict[tuple[int, int], dict] = {}
    for doc in client.collection("messages").stream():
        row = doc.to_dict() or {}
        sender = int(row.get("sender_id") or 0)
        receiver = int(row.get("receiver_id") or 0)
        if sender <= 0 or receiver <= 0 or sender == receiver:
            continue
        key = (min(sender, receiver), max(sender, receiver))
        slot = threads.setdefault(
            key,
            {"left_id": key[0], "right_id": key[1], "stamp": "", "preview": "", "count": 0},
        )
        slot["count"] += 1
        stamp = _stamp(row.get("created_at"))
        if stamp >= slot["stamp"]:
            slot["stamp"] = stamp
            slot["preview"] = _text(row.get("message")).strip()
    names: dict[int, str] = {}
    items = []
    for slot in threads.values():
        slot["left_name"] = _shop(client, slot["left_id"], names)
        slot["right_name"] = _shop(client, slot["right_id"], names)
        items.append(slot)
    items.sort(key=lambda row: row["stamp"], reverse=True)
    return items


def admin_thread(left_id: int, right_id: int) -> list[dict]:
    """Read-only transcript. Does not mark messages read."""
    client = firestore.client()
    low, high = (left_id, right_id) if left_id <= right_id else (right_id, left_id)
    rows = []
    for sender, receiver in ((low, high), (high, low)):
        for doc in client.collection("messages").where("sender_id", "==", sender).stream():
            data = doc.to_dict() or {}
            if int(data.get("receiver_id") or 0) != receiver:
                continue
            rows.append(data)
    rows.sort(key=lambda row: (_stamp(row.get("created_at")), int(row.get("id") or 0)))
    names: dict[int, str] = {}
    transcript = []
    for row in rows:
        sender = int(row.get("sender_id") or 0)
        transcript.append(
            {
                "sender_id": sender,
                "sender_name": _shop(client, sender, names),
                "message": _text(row.get("message")).strip(),
                "created_at": _stamp(row.get("created_at")),
            }
        )
    return transcript


def chat(vendor_id: int, contact_id: int, limit: int | None = None, before_id: int = 0, mark_read: bool = True) -> dict:
    try:
        from official_messages import mark_delivered_for_dealer
        from official_account import official_vendor_id

        if int(contact_id) == official_vendor_id():
            mark_delivered_for_dealer(vendor_id)
    except Exception:
        pass
    client = firestore.client()
    batch = client.batch()
    pending = 0
    rows = []
    docs = _conversation_docs(client, vendor_id, contact_id)
    for doc, data in docs:
        sender = int(data.get("sender_id") or 0)
        receiver = int(data.get("receiver_id") or 0)
        if sender == contact_id and receiver == vendor_id and mark_read and int(data.get("is_read") or 0) == 0:
            batch.update(doc.reference, {"is_read": 1, "updated_at": _now_stamp()})
            pending += 1
            data["is_read"] = 1
        rows.append(data)
    if pending:
        batch.commit()

    rows.sort(key=lambda row: (_stamp(row.get("created_at")), int(row.get("id") or 0)))
    if before_id:
        rows = [row for row in rows if int(row.get("id") or 0) < int(before_id)]
    has_more = False
    if limit and len(rows) > int(limit):
        has_more = True
        rows = rows[-int(limit) :]
    return {"success": True, "messages": [_message_row(row) for row in rows], "has_more": has_more}


def _conversation_docs(client, vendor_id: int, contact_id: int):
    found = []
    try:
        for sender, receiver in ((vendor_id, contact_id), (contact_id, vendor_id)):
            for doc in (
                client.collection("messages")
                .where("sender_id", "==", sender)
                .where("receiver_id", "==", receiver)
                .stream()
            ):
                found.append((doc, doc.to_dict() or {}))
        return found
    except Exception:
        found = []
        for doc in client.collection("messages").where("receiver_id", "==", vendor_id).stream():
            data = doc.to_dict() or {}
            if int(data.get("sender_id") or 0) == contact_id:
                found.append((doc, data))
        for doc in client.collection("messages").where("sender_id", "==", vendor_id).stream():
            data = doc.to_dict() or {}
            if int(data.get("receiver_id") or 0) == contact_id:
                found.append((doc, data))
        return found


def _next_id() -> int:
    client = firestore.client()
    ref = client.collection("settings").document("counters")
    transaction = client.transaction()

    @firestore.transactional
    def allocate(transaction):
        snap = ref.get(transaction=transaction)
        current = int((snap.to_dict() or {}).get("messages") or 0)
        nxt = current + 1
        transaction.set(ref, {"messages": nxt}, merge=True)
        return nxt

    return allocate(transaction)


def send_message(sender_id, receiver_id, text) -> tuple[dict, int]:
    try:
        sender_id = int(sender_id)
        receiver_id = int(receiver_id)
    except (TypeError, ValueError):
        return {"success": False, "message": "Cannot message yourself."}, 422
    text = _text(text).strip()
    if sender_id == receiver_id:
        return {"success": False, "message": "Cannot message yourself."}, 422
    if text == "":
        return {"success": False, "message": "Message is required."}, 422

    client = firestore.client()
    if _vendor(client, sender_id) is None or _vendor(client, receiver_id) is None:
        return {"success": False, "message": "Vendor not found."}, 422
    from official_account import is_official_vendor, official_vendor_id, replies_allowed_for

    sender = _vendor(client, sender_id) or {}
    receiver = _vendor(client, receiver_id) or {}
    if is_official_vendor(sender):
        return {"success": False, "message": "Official messages can only be sent by administrators."}, 403
    if is_official_vendor(receiver):
        try:
            from admin_warnings import reopen_thread

            reopen_thread(sender_id)
        except Exception:
            pass

    now = _now_stamp()
    message_id = _next_id()
    row = {
        "id": message_id,
        "sender_id": sender_id,
        "receiver_id": receiver_id,
        "message": text,
        "is_read": 0,
        "created_at": now,
        "updated_at": now,
    }
    client.collection("messages").document(str(message_id)).set(row)
    from alerts import message_sent

    message_sent(sender_id, receiver_id, text, message_id)
    return {"success": True, "message": _message_row(row)}, 200


def _find_client_message(sender_id: int, receiver_id: int, client_message_id: str):
    client_message_id = _text(client_message_id).strip()
    if not client_message_id:
        return None
    client = firestore.client()
    for doc in client.collection("messages").where("client_message_id", "==", client_message_id).limit(8).stream():
        row = doc.to_dict() or {}
        if int(row.get("sender_id") or 0) == int(sender_id) and int(row.get("receiver_id") or 0) == int(receiver_id):
            return row
    return None


def existing_official_message(sender_id: int, receiver_id: int, client_message_id: str):
    return _find_client_message(sender_id, receiver_id, client_message_id)


def official_push_body(
    text: str,
    hide_preview: bool = False,
    language: str = "en",
    warning: bool = False,
    image_url: str = "",
    pdf_url: str = "",
    product_id=None,
    app_link: str = "",
) -> str:
    hindi = str(language or "").lower().startswith("hi")
    if hide_preview:
        if warning:
            return "आधिकारिक सूचना" if hindi else "Official notice"
        return "नया संदेश" if hindi else "New message"
    preview = " ".join(_text(text).split())
    if not preview:
        if _text(image_url):
            return "फ़ोटो" if hindi else "Photo"
        if _text(pdf_url):
            return "PDF"
        if product_id not in {None, "", 0, "0"}:
            return "लिस्टिंग" if hindi else "Listing"
        if _text(app_link):
            return "लिंक" if hindi else "Link"
        return "नया संदेश" if hindi else "New message"
    if len(preview) > 80:
        preview = preview[:77].rstrip() + "..."
    return preview


def send_official_message(sender_id, receiver_id, text, extra: dict | None = None, send_push: bool = True) -> tuple[dict, int]:
    try:
        sender_id = int(sender_id)
        receiver_id = int(receiver_id)
    except (TypeError, ValueError):
        return {"success": False, "message": "Vendor not found."}, 422
    text = _text(text).strip()
    if text == "":
        return {"success": False, "message": "Message is required."}, 422
    client = firestore.client()
    if _vendor(client, sender_id) is None or _vendor(client, receiver_id) is None:
        return {"success": False, "message": "Vendor not found."}, 422
    extra = extra or {}
    client_message_id = _text(extra.get("client_message_id")).strip()
    existing = _find_client_message(sender_id, receiver_id, client_message_id)
    if existing:
        return {"success": True, "duplicate": True, "message": _message_row(existing)}, 200
    now = _now_stamp()
    message_id = _next_id()
    row = {
        "id": message_id,
        "sender_id": sender_id,
        "receiver_id": receiver_id,
        "message": text,
        "is_read": 0,
        "delivered": 0,
        "created_at": now,
        "updated_at": now,
        "title": extra.get("title") or "",
        "image_url": extra.get("image_url") or "",
        "pdf_url": extra.get("pdf_url") or "",
        "app_link": extra.get("app_link") or "",
        "product_id": extra.get("product_id"),
        "campaign_id": extra.get("campaign_id") or "",
        "allow_replies": bool(extra.get("allow_replies", True)),
        "official": 1,
        "client_message_id": client_message_id,
    }
    client.collection("messages").document(str(message_id)).set(row)
    if send_push:
        def _push():
            try:
                from notification_engine import _language, _prefs, _vendor, deliver

                receiver = _vendor(receiver_id)
                prefs = _prefs(receiver)
                body = official_push_body(
                    text,
                    hide_preview=not prefs.get("message_previews", True),
                    language=_language(receiver),
                    warning=bool(extra.get("warning")),
                    image_url=extra.get("image_url") or "",
                    pdf_url=extra.get("pdf_url") or "",
                    product_id=extra.get("product_id"),
                    app_link=extra.get("app_link") or "",
                )
                title = _text(extra.get("title")) or "My Laptop Market"
                deliver(
                    receiver_id,
                    "chat",
                    title,
                    body,
                    "message",
                    {
                        "target_id": str(sender_id),
                        "target_name": "My Laptop Market",
                        "app_link": extra.get("app_link") or "",
                        "action": extra.get("action") or "",
                        "campaign_id": extra.get("campaign_id") or "",
                    },
                    event_id=f"official-{message_id}",
                    allow_quiet=True,
                )
            except Exception:
                pass

        try:
            import threading

            threading.Thread(target=_push, daemon=True).start()
        except Exception:
            _push()
    return {"success": True, "message": _message_row(row)}, 200


def contacts(vendor_id: int) -> dict:
    client = firestore.client()
    items = []
    for doc in client.collection("vendors").stream():
        vendor = doc.to_dict() or {}
        if int(vendor.get("id") or 0) == vendor_id:
            continue
        if int(vendor.get("status") or 0) != 1:
            continue
        from official_account import is_official_vendor, official_public_fields

        if is_official_vendor(vendor):
            continue

        extra = official_public_fields(vendor)
        items.append(
            {
                "id": int(vendor.get("id") or 0),
                "username": _text(vendor.get("username")),
                "shop_name": vendor.get("shop_name"),
                "is_official": extra.get("is_official") or 0,
                "account_label": extra.get("account_label"),
                "logo_url": extra.get("contact_logo_url"),
            }
        )
    items.sort(key=lambda row: _text(row.get("shop_name")).lower())
    return {"success": True, "contacts": items}
