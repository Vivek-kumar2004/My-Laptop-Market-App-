from __future__ import annotations

import html
import json
import urllib.parse

from flask import Response

from admin_content_web import _admin
from admin_data import dealer_by_id, filter_dealers, ist_label
from admin_layout import admin_page
from admin_web import _need, _notice, _redirect, _text
from official_account import OFFICIAL_LOGO, OFFICIAL_SHOP_NAME, OFFICIAL_USERNAME


def notice_text(payload: dict | None) -> str:
    payload = payload or {}
    message = payload.get("message")
    if isinstance(message, dict):
        return "Message sent." if payload.get("success") else "The message could not be sent."
    text = _text(message)
    if text:
        return text
    return "Message sent." if payload.get("success") else "Done"
from admin_warnings import set_thread_status
from official_messages import (
    cancel_campaign,
    compose,
    inbox,
    list_campaigns,
    preview_recipients,
    reply,
    reports,
    save_template,
    save_test_accounts,
    templates,
    thread,
)


def official_home(req, section: str = "compose") -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    if section in {"compose", "inbox", "chat"}:
        dealer_id = int(req.args.get("dealer") or 0) if req.args else 0
        return chat_page(req, dealer_id)
    if section == "broadcast":
        return broadcast_page(req)
    if section == "scheduled":
        return _campaign_page(req, "scheduled", "Scheduled Messages")
    if section == "sent":
        return _campaign_page(req, "sent", "Sent Messages")
    if section == "templates":
        return _templates_page(req)
    if section == "reports":
        return _reports_page(req)
    return chat_page(req, 0)


def _thread_metas() -> dict:
    from firebase_admin import firestore

    metas = {}
    for doc in firestore.client().collection("official_threads").stream():
        metas[int(doc.id) if str(doc.id).isdigit() else 0] = doc.to_dict() or {}
    return metas


def chat_page(req, dealer_id: int = 0) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    filt = _text(req.args.get("filter") if req.args else "") or "all"
    query = _text(req.args.get("q") if req.args else "")
    inbox_payload = inbox()
    rows = inbox_payload.get("data") or []
    known = {int(row.get("contact_id") or 0) for row in rows}
    metas = _thread_metas()
    if dealer_id and dealer_id not in known:
        dealer = dealer_by_id(dealer_id)
        if dealer:
            rows.insert(
                0,
                {
                    "contact_id": dealer_id,
                    "contact_name": dealer.get("shop_name"),
                    "last_message": "Start a conversation",
                    "last_message_time": "",
                    "unread_count": 0,
                    "contact_logo_url": dealer.get("logo"),
                    "gst_verified": dealer.get("gst_verified"),
                },
            )
    items = []
    for row in rows:
        contact_id = int(row.get("contact_id") or 0)
        meta = metas.get(contact_id) or {}
        status = _text(meta.get("status") or "open")
        unread = int(row.get("unread_count") or 0)
        if filt == "unread" and unread <= 0:
            continue
        if filt == "open" and status == "resolved":
            continue
        if filt == "resolved" and status != "resolved":
            continue
        if filt == "flagged" and not meta.get("flagged"):
            continue
        if filt == "awaiting" and unread <= 0:
            continue
        name = _text(row.get("contact_name"))
        if query and query.lower() not in name.lower() and query not in str(contact_id):
            continue
        active = " active" if contact_id == dealer_id else ""
        badge = f'<span class="nav-badge">{unread}</span>' if unread else ""
        tick = " ✓" if int(row.get("gst_verified") or 0) else ""
        items.append(
            f'<a class="chat-row{active}" href="/api/admin/official?dealer={contact_id}">'
            f'<img class="chat-avatar" src="{html.escape(_text(row.get("contact_logo_url")))}" alt="">'
            f'<div class="search-meta"><strong>{html.escape(name)}{tick}</strong>'
            f'<span>{html.escape(_text(row.get("last_message")) or "No messages yet")}</span>'
            f'<span>{html.escape(ist_label(row.get("last_message_time")) if row.get("last_message_time") else "")}</span></div>{badge}</a>'
        )
    empty = '<div class="empty-state">No conversations in this view.</div>' if not items else ""
    dealer = dealer_by_id(dealer_id) if dealer_id else None
    thread_payload = thread(dealer_id, limit=30) if dealer_id else {"data": [], "has_more": False}
    messages = thread_payload.get("data") or []
    official_id = inbox_payload.get("official_id")
    bubbles = []
    for row in messages:
        mine = int(row.get("sender_id") or 0) == int(official_id or 0)
        extras = []
        if row.get("image_url"):
            extras.append(f'<img src="{html.escape(_text(row.get("image_url")))}" alt="" style="max-width:220px;border-radius:10px">')
        if row.get("pdf_url"):
            extras.append(f'<a href="{html.escape(_text(row.get("pdf_url")))}">PDF attachment</a>')
        if row.get("product_id"):
            extras.append(f'Listing #{html.escape(_text(row.get("product_id")))}')
        if row.get("app_link"):
            extras.append(f'<a href="{html.escape(_text(row.get("app_link")))}">Open link</a>')
        read = "Read" if int(row.get("is_read") or 0) else ("Delivered" if int(row.get("delivered") or 0) else "Sent")
        bubbles.append(
            f'<div class="bubble {"mine" if mine else ""}" data-id="{int(row.get("id") or 0)}">{html.escape(_text(row.get("message")))}{"<br>" + "<br>".join(extras) if extras else ""}'
            f'<small>{html.escape(ist_label(row.get("created_at")))} · {read if mine else "Dealer"}</small></div>'
        )
    notes = ""
    if dealer:
        records_notes = []
        try:
            from firebase_admin import firestore

            for doc in firestore.client().collection("admin_notes").where("dealer_id", "==", int(dealer_id)).limit(3).stream():
                records_notes.append(doc.to_dict() or {})
        except Exception:
            records_notes = []
        notes = "".join(f"<p>{html.escape(_text(item.get('body')))}</p>" for item in records_notes[:3]) or "<p class='muted'>No private notes.</p>"
    side = '<div class="empty-state">Select a dealer to see account details.</div>'
    if dealer:
        side = f"""
<div class="chat-side-head"><b>{html.escape(dealer["shop_name"])}</b><div class="muted">@{html.escape(dealer["username"])}</div></div>
<div style="padding:14px">
<p>GST: {"Verified" if dealer["gst_verified"] else "Unverified"}<br>
City: {html.escape(dealer.get("location") or "—")}<br>
Account: {"Active" if dealer["status"]==1 else "Suspended"}<br>
Stock: {dealer["stock_count"]}<br>
Requirements: {dealer["requirements_count"]}<br>
Warnings: {dealer["warning_count"]}</p>
<p><b>Private notes</b></p>
{notes}
<p><a class="btn" href="/api/admin/dealers/{dealer_id}">View Full Profile</a></p>
<p><a class="btn ghost" href="/api/admin/warnings/new?dealer={dealer_id}">Send Warning</a></p>
<form method="post" action="/api/admin/official/inbox/{dealer_id}/status">
<select name="status"><option value="open">Open</option><option value="resolved">Resolved</option><option value="flagged">Flagged</option></select>
<button type="submit">Update status</button>
</form>
</div>
"""
    composer = ""
    if dealer_id:
        composer = f"""
<form class="composer" method="post" action="/api/admin/official/inbox/{dealer_id}" id="chatComposer">
<input type="hidden" name="client_message_id" id="clientMessageId" value="">
<input type="hidden" name="ajax" value="1">
<textarea name="message" id="chatMessage" required placeholder="Write a message"></textarea>
<button type="submit" id="chatSend">Send</button>
<button type="button" class="btn ghost" id="chatRetry" hidden>Retry</button>
</form>
<div class="muted" id="chatSendState" hidden></div>
"""
    start = ""
    if not dealer_id:
        start = """
<div class="empty-state">
<h3>Official support inbox</h3>
<p>Search a dealer, open the conversation, type a message, and send. Broadcasts stay on a separate page.</p>
</div>
"""
    filters = "".join(
        f'<a class="btn ghost" href="/api/admin/official?filter={key}">{label}</a>'
        for key, label in [("all", "All"), ("unread", "Unread"), ("awaiting", "Awaiting reply"), ("open", "Open"), ("resolved", "Resolved"), ("flagged", "Flagged")]
    )
    shell_cls = "chat-shell thread-open" if dealer_id else "chat-shell"
    body = f"""
<div class="page-head">
  <div>
    <h1>Official Chat</h1>
    <p class="official-identity"><img class="chat-avatar" src="{html.escape(OFFICIAL_LOGO)}" alt=""> {html.escape(OFFICIAL_SHOP_NAME)} <span class="blue-tick" title="Official verified">✓</span> Official Account · @{html.escape(OFFICIAL_USERNAME)}</p>
  </div>
  <div class="toolbar">
    <a class="btn" href="/api/admin/official/new">New conversation</a>
    <button class="btn ghost" type="button" onclick="document.getElementById('chatShell').classList.toggle('show-side')">Dealer info</button>
  </div>
</div>
{_notice(req)}
<div class="{shell_cls}" id="chatShell">
  <aside class="chat-list">
    <div class="chat-list-head">
      <form method="get"><input name="q" value="{html.escape(query)}" placeholder="Search dealers"><input type="hidden" name="filter" value="{html.escape(filt)}"></form>
      <div class="toolbar">{filters}</div>
    </div>
    <div class="chat-rows">{''.join(items)}{empty}</div>
  </aside>
  <section class="chat-main">
    <div class="chat-head">{('<b>' + html.escape(dealer["shop_name"]) + '</b> · Official support') if dealer else 'Select a conversation'}</div>
    {'<button class="btn ghost" type="button" id="loadOlder">Load older messages</button>' if thread_payload.get("has_more") else ''}
    <div class="chat-history" id="chatHistory">{''.join(bubbles) or start or '<div class="empty-state">No messages yet. Type a message and click Send.</div>'}</div>
    {composer}
  </section>
  <aside class="chat-side">{side}</aside>
</div>
<script>
(function(){{
  const box = document.getElementById('chatMessage');
  const form = document.getElementById('chatComposer');
  let last = '';
  box && box.addEventListener('keydown', function(e){{
    if(e.key==='Enter' && !e.shiftKey){{ e.preventDefault(); form.requestSubmit(); }}
  }});
  const state = document.getElementById('chatSendState');
  const idField = document.getElementById('clientMessageId');
  const retryBtn = document.getElementById('chatRetry');
  function newId(){{
    return (window.crypto && crypto.randomUUID) ? crypto.randomUUID() : String(Date.now()) + '-' + Math.random().toString(16).slice(2);
  }}
  function sendNow(){{
    const text = (box.value||'').trim();
    if(!text) return;
    if(!idField.value) idField.value = newId();
    const pending = document.createElement('div');
    pending.className = 'bubble mine pending';
    pending.textContent = text;
    const history = document.getElementById('chatHistory');
    history && history.appendChild(pending);
    if(state){{ state.hidden = false; state.textContent = 'Sending…'; }}
    if(retryBtn) retryBtn.hidden = true;
    const body = new FormData(form);
    fetch(form.action, {{method:'POST', body: body, credentials:'same-origin', headers:{{'Accept':'application/json'}}}})
      .then(r=>r.json().then(data=>({{ok:r.ok, data}})))
      .then(function(result){{
        if(!result.ok || !result.data.success){{
          pending.classList.add('failed');
          if(state) state.textContent = (result.data && result.data.message) || 'Send failed. Retry.';
          if(retryBtn) retryBtn.hidden = false;
          return;
        }}
        pending.remove();
        box.value = '';
        idField.value = '';
        last = '';
        if(state) state.textContent = 'Sent';
        poll(true);
      }}).catch(function(){{
        pending.classList.add('failed');
        if(state) state.textContent = 'Send status unknown. Retry uses the same message id.';
        if(retryBtn) retryBtn.hidden = false;
      }});
  }}
  form && form.addEventListener('submit', function(e){{
    e.preventDefault();
    sendNow();
  }});
  retryBtn && retryBtn.addEventListener('click', sendNow);
  const dealer = {int(dealer_id or 0)};
  let since = 0;
  function poll(force){{
    if(!dealer) return;
    const adminBase = location.pathname.indexOf('/api/admin') === 0 ? '/api/admin' : '/admin';
    fetch(adminBase+'/official/poll?dealer='+dealer+'&since='+since, {{credentials:'same-origin'}})
      .then(r=>r.json()).then(function(data){{
        if(!data.success) return;
        const history = document.getElementById('chatHistory');
        if(!history) return;
        if(force || data.changed){{
          history.innerHTML = data.html || history.innerHTML;
          history.scrollTop = history.scrollHeight;
        }}
        if(data.latest_id) since = data.latest_id;
      }}).catch(function(){{}});
  }}
  if(dealer){{
    poll(true);
    setInterval(function(){{ if(!document.hidden) poll(false); }}, 8000);
    const older = document.getElementById('loadOlder');
    older && older.addEventListener('click', function(){{
      const history = document.getElementById('chatHistory');
      const first = history && history.querySelector('[data-id]');
      const before = first ? first.getAttribute('data-id') : '';
      const adminBase = location.pathname.indexOf('/api/admin') === 0 ? '/api/admin' : '/admin';
      fetch(adminBase+'/official/poll?dealer='+dealer+'&before='+before, {{credentials:'same-origin'}})
        .then(r=>r.json()).then(function(data){{
          if(!data.success || !history || !data.html) return;
          history.insertAdjacentHTML('afterbegin', data.html);
          if(!data.has_more) older.hidden = true;
        }});
    }});
  }}
}})();
</script>
"""
    return admin_page("Official Chat", body, "official")


def new_conversation_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    query = _text(req.args.get("q") if req.args else "")
    rows = filter_dealers({"q": query})[:30]
    items = "".join(
        f'<a class="chat-row" href="/api/admin/official?dealer={row["id"]}"><img src="{html.escape(row["logo"])}" alt=""><div class="search-meta"><strong>{html.escape(row["shop_name"])}</strong><span>@{html.escape(row["username"])} · #{row["id"]}</span></div></a>'
        for row in rows
    ) or '<div class="empty-state">No dealers found.</div>'
    body = f"""
<div class="page-head"><div><h1>New conversation</h1><p>Search for a dealer, open the thread, and send. No campaign fields are required.</p></div></div>
<form class="toolbar" method="get"><input name="q" value="{html.escape(query)}" placeholder="Business name, username, dealer ID, mobile"><button type="submit">Search</button></form>
<div class="card">{items}</div>
"""
    return admin_page("New conversation", body, "official")


def official_poll(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return Response(json.dumps({"success": False}), status=401, mimetype="application/json")
    dealer_id = int(req.args.get("dealer") or 0) if req.args else 0
    before_id = int(req.args.get("before") or 0) if req.args else 0
    since_id = int(req.args.get("since") or 0) if req.args else 0
    payload = thread(dealer_id, limit=30, before_id=before_id, mark_read=before_id <= 0)
    messages = payload.get("data") or []
    official_id = payload.get("official_id")
    latest_id = max([int(row.get("id") or 0) for row in messages] or [0])
    changed = before_id > 0 or since_id <= 0 or latest_id > since_id
    bubbles = []
    for row in messages:
        mine = int(row.get("sender_id") or 0) == int(official_id or 0)
        read = "Read" if int(row.get("is_read") or 0) else ("Delivered" if int(row.get("delivered") or 0) else "Sent")
        bubbles.append(
            f'<div class="bubble {"mine" if mine else ""}" data-id="{int(row.get("id") or 0)}">{html.escape(_text(row.get("message")))}'
            f'<small>{html.escape(ist_label(row.get("created_at")))} · {read if mine else "Dealer"}</small></div>'
        )
    return Response(
        json.dumps({"success": True, "html": "".join(bubbles), "latest_id": latest_id, "changed": changed, "has_more": payload.get("has_more")}),
        mimetype="application/json",
    )


def official_thread_status(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    status = _text(req.form.get("status") if req.form else "open")
    if status == "flagged":
        from firebase_admin import firestore

        firestore.client().collection("official_threads").document(str(dealer_id)).set({"flagged": True, "status": "open"}, merge=True)
    else:
        set_thread_status(dealer_id, status, _admin(req))
    return _redirect(f"/api/admin/official?dealer={dealer_id}&notice=" + urllib.parse.quote("Conversation updated."))


def official_send(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    action = _text(req.form.get("action") if req.form else "") or "send"
    body = {key: req.form.get(key) for key in (req.form or {})}
    if req.form:
        body["dealer_ids"] = req.form.getlist("dealer_ids")
        body["confirm_broadcast"] = req.form.get("confirm_broadcast") in {"1", "on", "true"}
        body["send_push"] = req.form.get("send_push") in {"1", "on", "true"}
        body["allow_replies"] = req.form.get("allow_replies") in {"1", "on", "true"}
        body["action"] = action
    if action == "preview":
        preview = preview_recipients(body)
        return _redirect("/api/admin/official/broadcast?notice=" + urllib.parse.quote(f"{preview.get('count') or 0} recipients selected."))

    class _Req:
        form = req.form
        files = req.files

        def get_json(self, silent=True):
            return body

    payload, status = compose(_Req(), _admin(req))
    key = "notice" if status < 400 and payload.get("success") else "error"
    extra = ""
    if payload.get("recipient_count") is not None:
        extra = f" Recipients: {payload.get('recipient_count')}."
    target = "/api/admin/official/scheduled" if action == "schedule" else "/api/admin/official/broadcast"
    return _redirect(target + "?" + key + "=" + urllib.parse.quote((payload.get("message") or "Done") + extra))


def official_thread_page(req, dealer_id: int) -> Response:
    return chat_page(req, dealer_id)


def official_thread_reply(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        if "application/json" in _text(req.headers.get("Accept") if req.headers else ""):
            return Response(json.dumps({"success": False, "message": "Admin login required."}), status=401, mimetype="application/json")
        return guest
    form = req.form or {}
    text = _text(form.get("message"))
    client_message_id = _text(form.get("client_message_id"))
    payload, status = reply(dealer_id, text, _admin(req), client_message_id=client_message_id)
    wants_json = "application/json" in _text(req.headers.get("Accept") if req.headers else "") or _text(form.get("ajax")) == "1"
    if wants_json:
        body = {
            "success": bool(payload.get("success")) and status < 400,
            "message": notice_text(payload),
            "data": payload.get("message") if isinstance(payload.get("message"), dict) else None,
            "duplicate": bool(payload.get("duplicate")),
        }
        return Response(json.dumps(body), status=200 if body["success"] else status, mimetype="application/json")
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect(f"/api/admin/official?dealer={dealer_id}&" + key + "=" + urllib.parse.quote(notice_text(payload)))


def broadcast_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    step = int(req.args.get("step") or 1) if req.args else 1
    dealers = filter_dealers({"q": _text(req.args.get("q") if req.args else "")})[:80]
    options = "".join(f'<option value="{row["id"]}">{html.escape(row["shop_name"])} (@{html.escape(row["username"])} · #{row["id"]})</option>' for row in dealers)
    template_rows = templates().get("data") or []
    template_options = "".join(f'<option value="{html.escape(_text(item.get("id")))}">{html.escape(_text(item.get("title") or item.get("id")))}</option>' for item in template_rows)
    steps = "".join(f'<span class="{"active" if i==step else ""}">{i}. {label}</span>' for i, label in enumerate(["Audience", "Type", "Compose", "Preview", "Send"], start=1))
    body = f"""
<div class="page-head"><div><h1>Broadcast Messages</h1><p>Step-by-step composer. Individual chats stay in Official Chat.</p></div></div>
{_notice(req)}
<div class="wizard-steps">{steps}</div>
<form method="post" action="/api/admin/official/send" enctype="multipart/form-data" class="card" id="broadcastForm">
<div class="wizard-pane" data-step="1">
<label>Audience</label>
<select name="audience" id="audience">
<option value="all">All eligible dealers</option>
<option value="individual">Individual dealers</option>
<option value="selected">Selected dealers</option>
<option value="gst_verified">Verified dealers</option>
<option value="non_verified">Unverified dealers</option>
<option value="never_stock">Dealers without stock</option>
<option value="never_requirements">Dealers without requirements</option>
<option value="inactive">Inactive dealers</option>
<option value="city">Location-based audience</option>
<option value="android">Android users</option>
<option value="ios">iOS users</option>
<option value="outdated">Outdated app users</option>
<option value="test">Test accounts only</option>
</select>
<label>Dealers</label>
<select name="dealer_ids" multiple size="6">{options}</select>
<label>City</label><input name="city">
<label>State</label><input name="state">
</div>
<div class="wizard-pane" data-step="2" hidden>
<label>Message type</label>
<select name="message_type">
<option>General announcement</option>
<option>New feature</option>
<option>Application update</option>
<option>Maintenance</option>
<option>Promotional message</option>
<option>Stock reminder</option>
<option>Welcome message</option>
<option>Important notice</option>
</select>
</div>
<div class="wizard-pane" data-step="3" hidden>
<label>Template</label>
<select name="template_id" id="template_id"><option value="">None</option>{template_options}</select>
<label>Title</label><input name="title" id="title">
<label>English message</label><textarea name="body_en" id="body_en"></textarea>
<label>Hindi message</label><textarea name="body_hi" id="body_hi"></textarea>
<label>Image attachment</label><input type="file" name="image" accept="image/*">
<label>PDF attachment</label><input type="file" name="pdf" accept="application/pdf">
<label>Application link</label><input name="app_link" id="app_link">
<label>Action button / listing ID</label><input name="product_id">
<label><input type="checkbox" name="send_push" value="1" checked> Send push notification</label>
<label><input type="checkbox" name="allow_replies" value="1"> Allow replies</label>
</div>
<div class="wizard-pane" data-step="4" hidden>
<div class="phone-preview" id="phonePreview">Preview appears here.</div>
<p class="muted" id="recipient_count">Recipient count is calculated before send.</p>
<button type="submit" name="action" value="preview">Show recipient count</button>
<button type="button" class="btn ghost" onclick="previewBroadcast()">Preview</button>
</div>
<div class="wizard-pane" data-step="5" hidden>
<label>Schedule date and time (IST)</label><input type="datetime-local" name="schedule_at">
<label><input type="checkbox" name="confirm_broadcast" value="1"> I confirm this broadcast and the recipient count</label>
<div class="toolbar">
<button type="submit" name="action" value="draft" class="btn ghost">Save draft</button>
<button type="submit" name="action" value="test">Send test message</button>
<button type="submit" name="action" value="schedule">Schedule</button>
<button type="submit" name="action" value="send" data-confirm="Send this broadcast now? All-dealer sends need the confirmation box checked." data-confirm-title="Send broadcast">Send now</button>
</div>
</div>
<div class="toolbar">
<button type="button" class="btn ghost" id="wizardBack">Back</button>
<button type="button" id="wizardNext">Next</button>
</div>
</form>
<script>
let wizardStep = 1;
function showWizard(step){{
  wizardStep = Math.max(1, Math.min(5, step));
  document.querySelectorAll('.wizard-pane').forEach(function(pane){{ pane.hidden = Number(pane.dataset.step) !== wizardStep; }});
  document.querySelectorAll('.wizard-steps span').forEach(function(el, idx){{ el.classList.toggle('active', idx+1 === wizardStep); }});
  document.getElementById('wizardBack').style.visibility = wizardStep === 1 ? 'hidden' : 'visible';
  document.getElementById('wizardNext').style.display = wizardStep === 5 ? 'none' : 'inline-flex';
  if(wizardStep === 4) previewBroadcast();
}}
function previewBroadcast(){{
  const title = document.getElementById('title').value;
  const body = document.getElementById('body_en').value;
  document.getElementById('phonePreview').innerHTML = '<b>My Laptop Market ✓</b><p>'+ (title?('<strong>'+title+'</strong><br>'):'') + (body||'Nothing to preview yet.') + '</p>';
}}
document.getElementById('wizardNext').onclick = function(){{ showWizard(wizardStep+1); }};
document.getElementById('wizardBack').onclick = function(){{ showWizard(wizardStep-1); }};
showWizard(1);
</script>
"""
    return admin_page("Broadcast Messages", body, "broadcast")


def _campaign_page(req, status: str, title: str) -> Response:
    rows = [row for row in (list_campaigns().get("data") or []) if _text(row.get("status")) == status or (status == "sent" and _text(row.get("status")) in {"sent", "sending"})]
    items = []
    for row in rows:
        cid = html.escape(_text(row.get("id")))
        cancel = ""
        if status == "scheduled":
            cancel = f'<form method="post" action="/api/admin/official/campaigns/{cid}/cancel"><button type="submit">Cancel</button></form>'
        items.append(
            "<tr>"
            f"<td>{cid}</td>"
            f"<td>{html.escape(_text(row.get('title') or row.get('body_en')))}</td>"
            f"<td>{html.escape(_text(row.get('audience')))}</td>"
            f"<td>{int(row.get('recipient_count') or 0)}</td>"
            f"<td>{html.escape(_text(row.get('status')))}</td>"
            f"<td>{int(row.get('sent') or 0)} / {int(row.get('read') or 0)} read</td>"
            f"<td>{cancel}</td>"
            "</tr>"
        )
    empty = f'<tr><td colspan="7">No {html.escape(title.lower())}</td></tr>' if not items else ""
    body = f"""
<div class="page-head"><div><h1>{html.escape(title)}</h1><p>Times are stored in UTC and shown in IST on this console.</p></div></div>
{_notice(req)}
<div class="card table-card">
<table class="admin-table">
<thead><tr><th>ID</th><th>Message</th><th>Audience</th><th>Recipients</th><th>Status</th><th>Delivery</th><th></th></tr></thead>
<tbody>{''.join(items)}{empty}</tbody>
</table>
</div>
"""
    active = "scheduled" if status == "scheduled" else "official"
    return admin_page(title, body, active)


def official_cancel(req, campaign_id: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = cancel_campaign(campaign_id, _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/official/scheduled?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))


def _templates_page(req) -> Response:
    cards = []
    for item in templates().get("data") or []:
        tid = html.escape(_text(item.get("id")))
        cards.append(
            f'<form method="post" action="/api/admin/official/templates/{tid}" class="card" style="margin-bottom:12px">'
            f"<h3>{html.escape(_text(item.get('title') or tid))}</h3>"
            f'<label>Title</label><input name="title" value="{html.escape(_text(item.get("title")))}">'
            f'<label>English</label><textarea name="body_en">{html.escape(_text(item.get("body_en")))}</textarea>'
            f'<label>Hindi</label><textarea name="body_hi">{html.escape(_text(item.get("body_hi")))}</textarea>'
            "<p class='muted'>Variables: {dealerName} {businessName} {productName} {listingId} {reason} {appVersion}</p>"
            "<button type=\"submit\">Save template</button></form>"
        )
    body = f'<div class="page-head"><div><h1>Message Templates</h1><p>English and Hindi templates for support, warnings, and broadcasts.</p></div></div>{_notice(req)}{"".join(cards)}'
    return admin_page("Message Templates", body, "templates")


def official_template_save(req, template_id: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = save_template(
        template_id,
        {
            "title": req.form.get("title") if req.form else "",
            "body_en": req.form.get("body_en") if req.form else "",
            "body_hi": req.form.get("body_hi") if req.form else "",
        },
    )
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/official/templates?" + key + "=" + urllib.parse.quote(payload.get("message") or "Saved"))


def _reports_page(req) -> Response:
    data = reports(
        {
            "status": req.args.get("status") if req.args else "",
            "audience": req.args.get("audience") if req.args else "",
            "date": req.args.get("date") if req.args else "",
            "recipient": req.args.get("recipient") if req.args else "",
        }
    )
    totals = data.get("totals") or {}
    stats = "".join(
        f'<div class="stat-card"><b>{html.escape(str(totals.get(key) or 0))}</b><span>{html.escape(label)}</span></div>'
        for key, label in [
            ("total_recipients", "Intended recipients"),
            ("messages_sent", "Successfully sent"),
            ("messages_delivered", "Inbox delivered"),
            ("messages_read", "Read"),
            ("failed_deliveries", "Failed"),
            ("dealer_replies", "Replies"),
            ("scheduled_messages", "Scheduled"),
        ]
    )
    rows = []
    for row in data.get("data") or []:
        rows.append(
            "<tr>"
            f"<td>{html.escape(_text(row.get('id')))}</td>"
            f"<td>{html.escape(ist_label(row.get('created_at')))}</td>"
            f"<td>{html.escape(_text(row.get('audience')))}</td>"
            f"<td>{html.escape(_text(row.get('status')))}</td>"
            f"<td>{int(row.get('sent') or 0)}</td>"
            f"<td>{int(row.get('delivered') or 0)}</td>"
            f"<td>{int(row.get('read') or 0)}</td>"
            f"<td>{int(row.get('failed') or 0)}</td>"
            "</tr>"
        )
    body = f"""
<div class="page-head"><div><h1>Delivery Reports</h1><p>Inbox delivery is counted separately from push notification delivery. Missing receipts stay at zero.</p></div></div>
{_notice(req)}
<div class="stat-grid">{stats}</div>
<form class="card filters" method="get">
<input name="status" value="{html.escape(_text(req.args.get("status") if req.args else ""))}" placeholder="Status">
<input name="audience" value="{html.escape(_text(req.args.get("audience") if req.args else ""))}" placeholder="Campaign audience">
<input name="date" value="{html.escape(_text(req.args.get("date") if req.args else ""))}" placeholder="Date YYYY-MM-DD">
<input name="recipient" value="{html.escape(_text(req.args.get("recipient") if req.args else ""))}" placeholder="Dealer ID">
<button type="submit">Filter</button>
</form>
<div class="card table-card">
<table class="admin-table">
<thead><tr><th>Campaign</th><th>Date</th><th>Audience</th><th>Status</th><th>Sent</th><th>Delivered</th><th>Read</th><th>Failed</th></tr></thead>
<tbody>{''.join(rows)}</tbody>
</table>
</div>
<form method="post" action="/api/admin/official/test-accounts" class="card">
<label>Test account dealer IDs, comma separated</label>
<input name="ids">
<button type="submit">Save test accounts</button>
</form>
"""
    return admin_page("Delivery Reports", body, "official")


def official_test_accounts(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    raw = _text(req.form.get("ids") if req.form else "")
    ids = [part.strip() for part in raw.split(",") if part.strip()]
    payload, status = save_test_accounts(ids)
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/official/reports?" + key + "=" + urllib.parse.quote(payload.get("message") or "Saved"))
