from __future__ import annotations

import html
import urllib.parse

from flask import Response

from admin_content_web import _admin, _page_wrap
from admin_web import _need, _notice, _redirect, _text
from official_account import OFFICIAL_LOGO, OFFICIAL_SHOP_NAME, OFFICIAL_USERNAME, ensure_official_account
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
    search_dealers,
    templates,
    thread,
)


SECTIONS = [
    ("compose", "Compose Message"),
    ("broadcast", "Broadcast Messages"),
    ("inbox", "Inbox"),
    ("scheduled", "Scheduled Messages"),
    ("sent", "Sent Messages"),
    ("templates", "Message Templates"),
    ("reports", "Delivery Reports"),
]


def _subnav(active: str) -> str:
    links = []
    for key, label in SECTIONS:
        href = "/api/admin/official" if key == "compose" else f"/api/admin/official/{key}"
        cls = "btn" if key == active else "btn"
        links.append(f'<a class="{cls}" href="{href}" style="display:inline-block;width:auto;margin:4px">{html.escape(label)}</a>')
    return "<p>" + "".join(links) + "</p>"


def official_home(req, section: str = "compose") -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    ensure_official_account()
    if section == "inbox":
        return _inbox_page(req)
    if section == "scheduled":
        return _campaign_page(req, "scheduled", "Scheduled Messages")
    if section == "sent":
        return _campaign_page(req, "sent", "Sent Messages")
    if section == "templates":
        return _templates_page(req)
    if section == "reports":
        return _reports_page(req)
    return _compose_page(req, broadcast=(section == "broadcast"))


def _compose_page(req, broadcast: bool = False) -> Response:
    dealers = search_dealers(_text(req.args.get("q") if req.args else "")).get("data") or []
    options = "".join(
        f'<option value="{int(row.get("id") or 0)}">{html.escape(_text(row.get("shop_name")))} (@{html.escape(_text(row.get("username")))} · #{int(row.get("id") or 0)})</option>'
        for row in dealers
    )
    template_rows = templates().get("data") or []
    template_options = "".join(
        f'<option value="{html.escape(_text(item.get("id")))}">{html.escape(_text(item.get("title") or item.get("id")))}</option>'
        for item in template_rows
    )
    template_json = (
        __import__("json")
        .dumps(
            {
                _text(item.get("id")): {
                    "title": _text(item.get("title")),
                    "body_en": _text(item.get("body_en")),
                    "body_hi": _text(item.get("body_hi")),
                }
                for item in template_rows
            }
        )
        .replace("<", "\\u003c")
    )
    audience = """
<label>Audience</label>
<select name="audience">
<option value="individual">Individual dealer</option>
<option value="selected">Multiple selected dealers</option>
<option value="all">All eligible dealers</option>
<option value="gst_verified">GST verified dealers</option>
<option value="non_verified">Non-verified dealers</option>
<option value="never_stock">Dealers who have never uploaded stock</option>
<option value="never_requirements">Dealers who have never posted requirements</option>
<option value="inactive">Inactive dealers</option>
<option value="city">Dealers from a selected city or state</option>
<option value="test">Test accounts only</option>
</select>
""" if broadcast else """
<input type="hidden" name="audience" value="selected">
"""
    body = f"""
<h2>Official Messages</h2>
<p><img src="{html.escape(OFFICIAL_LOGO)}" alt="" style="max-height:42px;vertical-align:middle"> <b>{html.escape(OFFICIAL_SHOP_NAME)}</b> · @{html.escape(OFFICIAL_USERNAME)} · Official Account ✓</p>
{_notice(req)}
{_subnav("broadcast" if broadcast else "compose")}
<form method="get" action="/api/admin/official{"/broadcast" if broadcast else ""}">
<label>Search dealers by business name, username, dealer ID, mobile or email</label>
<input name="q" value="{html.escape(_text(req.args.get("q") if req.args else ""))}">
<button type="submit">Search</button>
</form>
<form method="post" action="/api/admin/official/send" enctype="multipart/form-data">
{audience}
<label>Dealers</label>
<select name="dealer_ids" multiple size="8">{options}</select>
<label>City</label><input name="city">
<label>State</label><input name="state">
<label>Template</label>
<select name="template_id" id="template_id"><option value="">None</option>{template_options}</select>
<label>Message title (optional)</label><input name="title" id="title">
<label>Message body (English)</label><textarea name="body_en" id="body_en"></textarea>
<label>Hindi variant (optional)</label><textarea name="body_hi" id="body_hi"></textarea>
<label>Image attachment</label><input type="file" name="image" accept="image/*">
<label>PDF attachment</label><input type="file" name="pdf" accept="application/pdf">
<label>Application link</label><input name="app_link" id="app_link" placeholder="https://">
<label>Product listing ID</label><input name="product_id" id="product_id">
<label><input type="checkbox" name="send_push" value="1" checked> Send push notification</label>
<label><input type="checkbox" name="allow_replies" value="1" checked> Allow dealer replies</label>
<label>Schedule for later (UTC)</label><input type="datetime-local" name="schedule_at">
<label><input type="checkbox" name="confirm_broadcast" value="1"> I confirm this official message and the recipient count</label>
<p class="muted" id="recipient_count">Recipient count is calculated before send. Broadcasts require confirmation.</p>
<div id="message_preview" class="muted" style="white-space:pre-wrap;border:1px solid #ddd;padding:12px;border-radius:8px;margin:8px 0"></div>
<button type="button" onclick="previewOfficialMessage()">Preview message</button>
<button type="submit" name="action" value="preview">Show recipient count</button>
<button type="submit" name="action" value="draft">Save draft</button>
<button type="submit" name="action" value="test">Send test message</button>
<button type="submit" name="action" value="schedule">Schedule for later</button>
<button type="submit" name="action" value="send" onclick="return confirmOfficialSend()">Send now</button>
</form>
<script type="application/json" id="official-templates">{template_json}</script>
<script>
const officialTemplates = JSON.parse(document.getElementById('official-templates').textContent);
document.getElementById('template_id').addEventListener('change', function() {{
  const item = officialTemplates[this.value];
  if (!item) return;
  if (!document.getElementById('title').value) document.getElementById('title').value = item.title || '';
  document.getElementById('body_en').value = item.body_en || '';
  document.getElementById('body_hi').value = item.body_hi || '';
}});
function previewOfficialMessage() {{
  const title = document.getElementById('title').value;
  const body = document.getElementById('body_en').value;
  const hindi = document.getElementById('body_hi').value;
  const link = document.getElementById('app_link').value;
  const product = document.getElementById('product_id').value;
  document.getElementById('message_preview').textContent =
    [title, body, hindi ? ('Hindi: ' + hindi) : '', link, product ? ('Listing #' + product) : ''].filter(Boolean).join('\\n\\n') || 'Nothing to preview yet.';
}}
function confirmOfficialSend() {{
  const audience = document.querySelector('[name=audience]');
  const selected = document.querySelector('[name=dealer_ids]');
  const count = selected ? selected.selectedOptions.length : 0;
  document.getElementById('recipient_count').textContent = 'Selected dealers: ' + count + '. Use Show recipient count for audience totals.';
  if (audience && ['all','gst_verified','non_verified','never_stock','never_requirements','inactive','city'].includes(audience.value)) {{
    return confirm('Send this official broadcast? Confirm the recipient count first.');
  }}
  return confirm('Send this official message now?');
}}
</script>
"""
    return _page_wrap("Official Messages", body, "official")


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
        if not body.get("body_en") and body.get("template_id"):
            chosen = next((item for item in (templates().get("data") or []) if item.get("id") == body.get("template_id")), None)
            if chosen:
                body["body_en"] = chosen.get("body_en")
                body["body_hi"] = chosen.get("body_hi")
                body["title"] = body.get("title") or chosen.get("title")
    if action == "preview":
        preview = preview_recipients(body)
        return _redirect("/api/admin/official?notice=" + urllib.parse.quote(f"{preview.get('count') or 0} recipients selected."))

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
    return _redirect("/api/admin/official?" + key + "=" + urllib.parse.quote((payload.get("message") or "Done") + extra))


def _inbox_page(req) -> Response:
    rows = inbox().get("data") or []
    items = []
    for row in rows:
        dealer_id = int(row.get("contact_id") or 0)
        items.append(
            "<tr>"
            f"<td>{html.escape(_text(row.get('contact_name')))}</td>"
            f"<td>{html.escape(_text(row.get('last_message')))}</td>"
            f"<td>{html.escape(_text(row.get('last_message_time')))}</td>"
            f"<td>{int(row.get('unread_count') or 0)}</td>"
            f'<td><a class="btn" href="/api/admin/official/inbox/{dealer_id}">Open</a></td>'
            "</tr>"
        )
    empty = '<tr><td colspan="5">No official conversations yet</td></tr>' if not items else ""
    body = f"""
<h2>Official inbox</h2>
{_notice(req)}
{_subnav("inbox")}
<table class="admin-table">
<thead><tr><th>Dealer</th><th>Latest</th><th>Time</th><th>Unread</th><th></th></tr></thead>
<tbody>{''.join(items)}{empty}</tbody>
</table>
"""
    return _page_wrap("Official inbox", body, "official")


def official_thread_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    messages = thread(dealer_id).get("data") or []
    bubbles = []
    official_id = inbox().get("official_id")
    for row in messages:
        mine = int(row.get("sender_id") or 0) == int(official_id or 0)
        bubbles.append(
            f'<p style="background:{"#dbeafe" if mine else "#f1f5f9"};padding:8px;border-radius:8px">'
            f'<b>{"My Laptop Market" if mine else "Dealer"}</b><br>{html.escape(_text(row.get("message")))}'
            f'<br><small>{html.escape(_text(row.get("created_at")))} · {"Read" if int(row.get("is_read") or 0) else "Unread"}</small></p>'
        )
    body = f"""
<h2>Conversation with dealer #{dealer_id}</h2>
{_notice(req)}
{_subnav("inbox")}
{''.join(bubbles) or '<p class="muted">No messages yet</p>'}
<form method="post" action="/api/admin/official/inbox/{dealer_id}">
<label>Reply as My Laptop Market</label>
<textarea name="message" required></textarea>
<button type="submit">Send reply</button>
</form>
"""
    return _page_wrap("Official conversation", body, "official")


def official_thread_reply(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = reply(dealer_id, _text(req.form.get("message") if req.form else ""), _admin(req))
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect(f"/api/admin/official/inbox/{dealer_id}?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))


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
<h2>{html.escape(title)}</h2>
{_notice(req)}
{_subnav("scheduled" if status == "scheduled" else "sent")}
<table class="admin-table">
<thead><tr><th>ID</th><th>Message</th><th>Audience</th><th>Recipients</th><th>Status</th><th>Delivery</th><th></th></tr></thead>
<tbody>{''.join(items)}{empty}</tbody>
</table>
"""
    return _page_wrap(title, body, "official")


def official_cancel(req, campaign_id: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = cancel_campaign(campaign_id, _admin(req))
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect("/api/admin/official/scheduled?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))


def _templates_page(req) -> Response:
    cards = []
    for item in templates().get("data") or []:
        tid = html.escape(_text(item.get("id")))
        cards.append(
            f'<form method="post" action="/api/admin/official/templates/{tid}">'
            f"<h3>{html.escape(_text(item.get('title') or tid))}</h3>"
            f'<label>Title</label><input name="title" value="{html.escape(_text(item.get("title")))}">'
            f'<label>English</label><textarea name="body_en">{html.escape(_text(item.get("body_en")))}</textarea>'
            f'<label>Hindi</label><textarea name="body_hi">{html.escape(_text(item.get("body_hi")))}</textarea>'
            "<button type=\"submit\">Save template</button></form>"
        )
    body = f"<h2>Message Templates</h2>{_notice(req)}{_subnav('templates')}{''.join(cards)}"
    return _page_wrap("Message Templates", body, "official")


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
        f'<div class="stat"><b>{html.escape(str(totals.get(key) or 0))}</b>{html.escape(label)}</div>'
        for key, label in [
            ("total_recipients", "Total recipients"),
            ("messages_sent", "Messages sent"),
            ("messages_delivered", "Messages delivered"),
            ("messages_read", "Messages read"),
            ("failed_deliveries", "Failed deliveries"),
            ("scheduled_messages", "Scheduled messages"),
            ("dealer_replies", "Dealer replies"),
        ]
    )
    rows = []
    for row in data.get("data") or []:
        rows.append(
            "<tr>"
            f"<td>{html.escape(_text(row.get('id')))}</td>"
            f"<td>{html.escape(_text(row.get('created_at')))}</td>"
            f"<td>{html.escape(_text(row.get('audience')))}</td>"
            f"<td>{html.escape(_text(row.get('status')))}</td>"
            f"<td>{int(row.get('sent') or 0)}</td>"
            f"<td>{int(row.get('delivered') or 0)}</td>"
            f"<td>{int(row.get('read') or 0)}</td>"
            f"<td>{int(row.get('failed') or 0)}</td>"
            "</tr>"
        )
    body = f"""
<h2>Delivery Reports</h2>
{_notice(req)}
{_subnav("reports")}
<p class="muted">Delivered and read counts come from dealer inbox fetches and read receipts. Missing values stay at zero.</p>
<div class="stats">{stats}</div>
<form method="get">
<label>Status</label><input name="status" value="{html.escape(_text(req.args.get("status") if req.args else ""))}">
<label>Audience</label><input name="audience" value="{html.escape(_text(req.args.get("audience") if req.args else ""))}">
<label>Date (YYYY-MM-DD)</label><input name="date" value="{html.escape(_text(req.args.get("date") if req.args else ""))}">
<label>Recipient dealer ID</label><input name="recipient" value="{html.escape(_text(req.args.get("recipient") if req.args else ""))}">
<button type="submit">Filter</button>
</form>
<table class="admin-table">
<thead><tr><th>Campaign</th><th>Date</th><th>Audience</th><th>Status</th><th>Sent</th><th>Delivered</th><th>Read</th><th>Failed</th></tr></thead>
<tbody>{''.join(rows)}</tbody>
</table>
<form method="post" action="/api/admin/official/test-accounts">
<label>Test account dealer IDs, comma separated</label>
<input name="ids">
<button type="submit">Save test accounts</button>
</form>
"""
    return _page_wrap("Delivery Reports", body, "official")


def official_test_accounts(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    raw = _text(req.form.get("ids") if req.form else "")
    ids = [part.strip() for part in raw.split(",") if part.strip()]
    payload, status = save_test_accounts(ids)
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/official/reports?" + key + "=" + urllib.parse.quote(payload.get("message") or "Saved"))
