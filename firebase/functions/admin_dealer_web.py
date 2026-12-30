from __future__ import annotations

import html
import json
import urllib.parse

from flask import Response

from admin_data import ist_label
from admin_dealer_manage import (
    EDITABLE,
    SENSITIVE,
    account_action,
    apply_media,
    complete_profile,
    gst_action,
    preview_update,
    send_password_reset,
    set_password,
    update_profile,
)
from admin_layout import admin_page
from admin_web import _need, _notice, _redirect, _text, admin_session
from admin_warnings import save_note

TABS = [
    ("overview", "Overview"),
    ("personal", "Personal Information"),
    ("business", "Business Information"),
    ("gst", "GST and Documents"),
    ("stock", "Uploaded Stock"),
    ("requirements", "Requirements"),
    ("shorts", "Shorts"),
    ("official", "Official Messages"),
    ("invoices", "Invoices"),
    ("warnings", "Warnings"),
    ("corrections", "Correction Requests"),
    ("activity", "Activity History"),
    ("notes", "Internal Admin Notes"),
    ("history", "Administrative Change History"),
]

PERSONAL = [
    ("id", "Dealer ID"),
    ("contact_person", "Owner name"),
    ("username", "Username"),
    ("mobile", "Registered mobile number"),
    ("alt_mobile", "Alternate mobile number"),
    ("whatsapp", "WhatsApp number"),
    ("email", "Registered email"),
    ("app_language", "Preferred language"),
]
BUSINESS = [
    ("shop_name", "Business name"),
    ("description", "Business description"),
    ("business_type", "Business type"),
    ("billing_address", "Business address"),
    ("location", "City"),
    ("state", "State"),
    ("pin_code", "PIN code"),
    ("website", "Website"),
    ("categories", "Business categories"),
    ("social_links", "Social media links"),
]
ACCOUNT = [
    ("created_label", "Registration date and time"),
    ("last_login_label", "Last login"),
    ("last_active_label", "Last tracked activity"),
    ("account_status", "Account status"),
    ("application_status", "Approval status"),
    ("suspension_status", "Suspension status"),
    ("app_version", "Application version"),
    ("operating_system", "Operating system"),
    ("notification_registered", "Notification registration status"),
]


def _admin(req):
    session = admin_session(req) or {}
    return {"admin_id": session.get("admin_id"), "username": session.get("username")}


def _e(value) -> str:
    return html.escape(_text(value))


def _form_body(req) -> dict:
    body = {}
    if req.form:
        body.update(req.form.to_dict())
    confirm = _text(body.get("confirm")).lower()
    body["confirm"] = confirm in {"1", "true", "on", "yes"}
    return body


def _password_block(dealer: dict) -> str:
    password = _text(dealer.get("password_plain"))
    if not password:
        return '<p><b>Dealer password</b><br>Not stored in a viewable form. Set a new password to view it.</p>'
    return f'''<p><b>Dealer password</b><br>
<span class="dealer-password" data-password="{_e(password)}">••••••••</span>
<button type="button" class="btn ghost" onclick="const el=this.previousElementSibling; const show=el.textContent==='••••••••'; el.textContent=show?el.dataset.password:'••••••••'; this.textContent=show?'Hide':'Show';">Show</button></p>'''


def _info(dealer: dict, fields: list[tuple[str, str]]) -> str:
    rows = []
    for key, label in fields:
        value = dealer.get(key)
        if key == "notification_registered":
            value = "Registered" if value else "Not recorded"
        elif key == "id":
            value = dealer.get("id")
        rows.append(f"<p><b>{_e(label)}</b><br>{_e(value if value not in (None, '') else 'Not recorded')}</p>")
    return '<div class="card info-list">' + "".join(rows) + "</div>"


def _table(headers: list[str], rows: list[list[str]], empty: str) -> str:
    head = "".join(f"<th>{_e(item)}</th>" for item in headers)
    body = "".join("<tr>" + "".join(f"<td>{cell}</td>" for cell in row) + "</tr>" for row in rows)
    if not rows:
        body = f'<tr><td colspan="{len(headers)}">{_e(empty)}</td></tr>'
    return f'<div class="card table-card"><table class="admin-table"><thead><tr>{head}</tr></thead><tbody>{body}</tbody></table></div>'


def dealer_profile_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = complete_profile(dealer_id)
    if status >= 400:
        return _redirect("/api/admin/vendor_list?error=" + urllib.parse.quote(payload.get("message") or "Dealer not found"))
    dealer = payload["dealer"]
    records = payload.get("full_records") or {}
    api_records = payload.get("records") or {}
    tab = _text(req.args.get("tab") if req.args else "") or "overview"
    tab_html = "".join(
        f'<a class="{"active" if key == tab else ""}" href="/api/admin/dealers/{dealer_id}?tab={key}">{label}</a>'
        for key, label in TABS
    )
    cover = f'style="background-image:url({html.escape(dealer.get("shop_photo") or "")})"' if dealer.get("shop_photo") else ""
    gst_badge = "GST verified" if dealer.get("gst_verified") else "GST unverified"
    status_label = dealer.get("account_status") or "Disabled"
    content = _tab_content(tab, dealer_id, dealer, records, api_records)
    more = f"""
<details class="card more-actions">
  <summary><b>More Actions</b></summary>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="approve"><input type="hidden" name="confirm" value="1"><button type="submit">Approve Account</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="reject"><label>Rejection reason</label><input name="reason" required><input type="hidden" name="confirm" value="1"><button class="danger" type="submit">Reject Application</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="request_info"><label>Information requested</label><input name="reason" required><button type="submit">Request Information</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="activate"><input type="hidden" name="confirm" value="1"><button type="submit">Activate Account</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="deactivate"><input type="hidden" name="confirm" value="1"><button type="submit" data-confirm="Deactivate this account? Listings stay stored and the account can be restored.">Deactivate Account</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="suspend"><input type="hidden" name="confirm" value="1"><button class="danger" type="submit" data-confirm="Suspend this dealer account? Listings stay stored.">Suspend Account</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="restore"><input type="hidden" name="confirm" value="1"><button type="submit">Restore Account</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/password-reset"><button type="submit" data-confirm="Send a password reset to the registered email?">Send Password Reset</button></form>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account"><input type="hidden" name="action" value="revoke_sessions"><label>Administrator password</label><input type="password" name="admin_password" required><input type="hidden" name="confirm" value="1"><button class="danger" type="submit">Revoke Active Sessions</button></form>
  <a class="btn" href="/api/admin/official?dealer={dealer_id}">Send Official Message</a>
  <a class="btn ghost" href="/api/admin/warnings/new?dealer={dealer_id}">Send Warning</a>
  <a class="btn ghost" href="/api/admin/dealers/{dealer_id}?tab=activity">View Activity History</a>
  <a class="btn ghost" href="/api/admin/dealers/{dealer_id}?tab=notes">Add Internal Note</a>
  <form method="post" action="/api/admin/dealers/{dealer_id}/account">
    <input type="hidden" name="action" value="delete">
    <p>Permanent deletion removes the dealer account and stored listings. Type DELETE to confirm.</p>
    <input name="confirm_text" placeholder="DELETE" required>
    <label>Administrator password</label>
    <input type="password" name="admin_password" required>
    <input type="hidden" name="confirm" value="1">
    <button class="danger" type="submit">Delete Account</button>
  </form>
</details>
"""
    body = f"""
{_notice(req)}
<div class="card profile-hero">
  <div class="profile-cover" {cover}></div>
  <div class="profile-body">
    <img class="logo" src="{_e(dealer.get("logo_url"))}" alt="">
    <div>
      <h1>{_e(dealer.get("shop_name"))}</h1>
      <p>@{_e(dealer.get("username"))} · Dealer #{dealer_id} · <span class="badge blue">{gst_badge}</span> · <span class="badge">{_e(status_label)}</span></p>
      <p class="muted">Registered {_e(dealer.get("created_label"))} · Last active {_e(dealer.get("last_active_label"))}</p>
      {_password_block(dealer)}
    </div>
  </div>
</div>
<div class="quick-actions">
  <a class="btn" href="/api/admin/dealers/{dealer_id}/edit">Edit Profile</a>
  <a class="btn ghost" href="/api/admin/official?dealer={dealer_id}">Send Message</a>
  <a class="btn ghost" href="/api/admin/warnings/new?dealer={dealer_id}">Send Warning</a>
  <a class="btn ghost" href="/api/admin/dealers/{dealer_id}?tab=stock">View Listings</a>
</div>
{more}
<div class="tabs">{tab_html}</div>
{content}
"""
    return admin_page(dealer.get("shop_name") or "Dealer", body, "vendor_list")


def _tab_content(tab: str, dealer_id: int, dealer: dict, records: dict, api_records: dict) -> str:
    if tab == "personal":
        return _info(dealer, PERSONAL) + f'<div class="card">{_password_block(dealer)}</div>'
    if tab == "business":
        logo = f'<p><img class="logo" src="{_e(dealer.get("logo_url"))}" alt="Business logo"></p>' if dealer.get("logo_url") else "<p>Business logo: Not recorded</p>"
        photo = f'<p><img src="{_e(dealer.get("shop_photo"))}" alt="Shop photograph" style="max-width:280px;border-radius:12px"></p>' if dealer.get("shop_photo") else "<p>Shop photograph: Not recorded</p>"
        return _info(dealer, BUSINESS) + f'<div class="card">{logo}{photo}</div>'
    if tab == "gst":
        docs = dealer.get("gst_documents") or []
        doc_html = "".join(f'<p><a href="{_e(item if isinstance(item, str) else item.get("url"))}">{_e(item if isinstance(item, str) else item.get("name") or "Document")}</a></p>' for item in docs) or "<p>Submitted verification documents: Not recorded</p>"
        details = dealer.get("gst_details") or {}
        detail_html = "".join(f"<p><b>{_e(key)}</b><br>{_e(value)}</p>" for key, value in details.items()) or "<p>GST registration details: Not recorded</p>"
        history = dealer.get("gst_verification_log") or []
        history_html = "".join(
            f"<p>{_e(item.get('at'))} · {_e(item.get('state'))} · {_e(item.get('message'))}</p>"
            for item in history[-12:]
        ) or "<p>No verification history yet.</p>"
        approve_form = ""
        if not dealer.get("gst_verified") and dealer.get("gst_verification_state") == "needs_review":
            approve_form = (
                f'<form method="post" action="/api/admin/dealers/{dealer_id}/gst">'
                '<input type="hidden" name="action" value="approve">'
                '<button type="submit">Review exception and approve</button></form>'
            )
        return f"""
<div class="card info-list">
<p><b>GSTIN</b><br>{_e(dealer.get("gstin"))}</p>
<p><b>Legal business name</b><br>{_e(dealer.get("gst_legal_name"))}</p>
<p><b>GST status</b><br>{_e(dealer.get("gst_status"))}</p>
<p><b>Verification status</b><br>{_e(dealer.get("gst_verification_state") or ("GST verified" if dealer.get("gst_verified") else "GST unverified"))}</p>
<p><b>Verification date</b><br>{_e(dealer.get("gst_verified_at"))}</p>
<p><b>Rejection reason</b><br>{_e(dealer.get("gst_rejection_reason"))}</p>
<p><b>Pending verification</b><br>{"Pending" if dealer.get("gst_pending") else "Not pending"}</p>
{detail_html}
<p><b>Verification history</b></p>
{history_html}
{doc_html}
</div>
<div class="card">
<form method="post" action="/api/admin/dealers/{dealer_id}/gst"><input type="hidden" name="action" value="recheck"><label>GSTIN</label><input name="gstin" value="{_e('' if dealer.get('gstin')=='Not recorded' else dealer.get('gstin'))}"><button type="submit">Recheck GST registration</button></form>
{approve_form}
<form method="post" action="/api/admin/dealers/{dealer_id}/gst"><input type="hidden" name="action" value="reject"><label>Rejection reason</label><input name="reason" required><button class="danger" type="submit">Reject verification</button></form>
<form method="post" action="/api/admin/dealers/{dealer_id}/gst"><input type="hidden" name="action" value="revoke"><button class="danger" type="submit" data-confirm="Revoke GST verification?">Revoke business verification</button></form>
<form method="post" action="/api/admin/dealers/{dealer_id}/gst"><input type="hidden" name="action" value="request_docs"><label>Document request</label><input name="reason" value="Please upload updated GST documents."><button type="submit">Request updated documents</button></form>
</div>
"""
    if tab == "stock":
        rows = [
            [str(int(row.get("id") or 0)), _e(row.get("product_name")), _e(row.get("price")), f'<a href="/api/admin/products/{int(row.get("id") or 0)}">View</a>']
            for row in (records.get("products") or [])
        ]
        return _table(["ID", "Listing", "Price", ""], rows, "No stock uploaded.")
    if tab == "requirements":
        rows = [[_e(row.get("id")), _e(row.get("title") or row.get("product_name") or row.get("requirement")), _e(row.get("status"))] for row in (records.get("requirements") or [])]
        return _table(["ID", "Requirement", "Status"], rows, "No requirements.")
    if tab == "shorts":
        rows = [[_e(row.get("id")), _e(row.get("title") or row.get("caption")), _e(row.get("moderation_status") or row.get("status"))] for row in (records.get("shorts") or [])]
        return _table(["ID", "Short", "Status"], rows, "No Shorts.")
    if tab == "official":
        bubbles = "".join(
            f'<div class="bubble {"mine" if int(row.get("sender_id") or 0) != dealer_id else ""}">{_e(row.get("message"))}<small>{_e(ist_label(row.get("created_at")))}</small></div>'
            for row in (records.get("official") or [])
        ) or '<div class="empty-state">No official messages yet.</div>'
        return f'<div class="card"><div class="chat-history">{bubbles}</div><a class="btn" href="/api/admin/official?dealer={dealer_id}">Open live chat</a></div>'
    if tab == "invoices":
        rows = [[_e(row.get("invoice_number") or row.get("id")), _e(row.get("created_at")), _e(row.get("amount"))] for row in (records.get("invoices") or [])]
        return _table(["Invoice", "Date", "Amount"], rows, "No invoices.")
    if tab == "warnings":
        rows = [[_e(ist_label(row.get("created_at"))), _e(row.get("level")), _e(row.get("category")), _e(row.get("status"))] for row in (records.get("warnings") or [])]
        return _table(["Date", "Level", "Category", "Status"], rows, "No warnings recorded.")
    if tab == "corrections":
        rows = [[_e(row.get("id")), _e(row.get("title")), _e(row.get("status")), f'<a href="/api/admin/products/{_e(row.get("id"))}">Review</a>'] for row in (api_records.get("corrections") or [])]
        return _table(["ID", "Listing", "Status", ""], rows, "No correction requests.")
    if tab == "activity":
        items = "".join(f'<p><b>{_e(ist_label(item.get("at")))}</b><br>{_e(item.get("label"))}</p>' for item in (records.get("timeline") or [])) or '<div class="empty-state">No activity recorded yet.</div>'
        return f'<div class="card">{items}</div>'
    if tab == "notes":
        notes = "".join(f'<p><b>{_e(row.get("admin_username") or "Admin")}</b> · {_e(ist_label(row.get("created_at")))}<br>{_e(row.get("body"))}</p>' for row in (records.get("notes") or [])) or '<p class="muted">No private notes yet.</p>'
        return f"""
<div class="card">
<p class="muted">These notes are never visible to dealers.</p>
{notes}
<form method="post" action="/api/admin/dealers/{dealer_id}/notes">
<label>Add private note</label>
<textarea name="body" required></textarea>
<button type="submit">Save note</button>
</form>
</div>
"""
    if tab == "history":
        rows = []
        for row in api_records.get("history") or []:
            details = row.get("details") or {}
            rows.append([
                _e(row.get("created_label")),
                _e(row.get("admin_username")),
                _e(row.get("action")),
                _e(json.dumps(details, default=str)[:240]),
            ])
        return _table(["Date and time (IST)", "Administrator", "Action", "Details"], rows, "No administrative changes recorded.")
    return (
        _info(dealer, PERSONAL[:4] + BUSINESS[:4] + ACCOUNT)
        + '<p class="muted">Open the other tabs for the complete authorised record. Missing values are shown as Not recorded.</p>'
    )


def dealer_edit_page(req, dealer_id: int, error: str = "", preview: dict | None = None) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = complete_profile(dealer_id)
    if status >= 400:
        return _redirect("/api/admin/vendor_list?error=" + urllib.parse.quote("Dealer not found"))
    dealer = payload["dealer"]
    raw = dealer.get("raw") or {}
    fields = "".join(
        f'<label>{_e(key.replace("_", " ").title())}</label><input name="{key}" value="{_e(raw.get(key))}">'
        for key in EDITABLE
        if key not in {"logo_url", "shop_photo"}
    )
    preview_html = ""
    hidden = ""
    if preview:
        rows = "".join(f'<tr><td>{_e(item["field"])}</td><td>{_e(item["previous"])}</td><td>{_e(item["updated"])}</td></tr>' for item in preview.get("changes") or [])
        sensitive = preview.get("sensitive")
        preview_html = f"""
<div class="card">
<h3>Review changed fields</h3>
<table class="admin-table"><thead><tr><th>Field</th><th>Previous</th><th>New</th></tr></thead><tbody>{rows or '<tr><td colspan="3">No field changes.</td></tr>'}</tbody></table>
{"<p>Sensitive contact or GST changes require your administrator password.</p><label>Administrator password</label><input type='password' name='admin_password' required>" if sensitive else ""}
<label>Reason for change</label>
<input name="reason">
<input type="hidden" name="confirm" value="1">
</div>
"""
        posted = preview.get("posted") or {}
        hidden = "".join(
            f'<input type="hidden" name="{key}" value="{_e(posted.get(key) if key in posted else raw.get(key))}">'
            for key in EDITABLE
            if key not in {"logo_url", "shop_photo"}
        )
    alert = f'<div class="error">{_e(error)}</div>' if error else ""
    body = f"""
{_notice(req)}
<div class="page-head"><div><h1>Edit dealer profile</h1><p>Dealer #{dealer_id} · {_e(dealer.get("shop_name"))}</p></div>
<a class="btn ghost" href="/api/admin/dealers/{dealer_id}">Cancel</a></div>
{alert}
<div class="dealer-edit-grid">
  <div class="card">
    <img class="logo" src="{_e(dealer.get("logo_url"))}" alt="">
    <h3>{_e(dealer.get("shop_name"))}</h3>
    <p>@{_e(dealer.get("username"))}</p>
    <p>{_e(dealer.get("mobile"))}</p>
    <p>{_e(dealer.get("account_status"))}</p>
    <div class="quick-actions">
      <a class="btn ghost" href="/api/admin/dealers/{dealer_id}">View profile</a>
    </div>
  </div>
  <form method="post" action="/api/admin/dealers/{dealer_id}/update" enctype="multipart/form-data">
    <div class="card field-grid">{fields if not preview else hidden}</div>
    <div class="card">
      <label>Business logo URL</label>
      <input name="logo_url" value="{_e(raw.get("logo_url"))}">
      <label>Replace business logo</label>
      <input type="file" name="logo" accept="image/*">
      <label>Shop photograph URL</label>
      <input name="shop_photo" value="{_e(raw.get("shop_photo"))}">
      <label>Replace shop photograph</label>
      <input type="file" name="shop_photo" accept="image/*">
      <p class="muted">If you chose new image files, select them again before saving.</p>
    </div>
    {preview_html}
    <div class="quick-actions">
      <button type="submit">{'Save Changes' if preview else 'Review Changes'}</button>
      <a class="btn ghost" href="/api/admin/dealers/{dealer_id}">Cancel</a>
    </div>
  </form>
</div>
<div class="card">
  <h3>Dealer password</h3>
  {_password_block(dealer)}
  <h3>Set a new password</h3>
  <p class="muted">Enter a new password to replace the current one.</p>
  <form method="post" action="/api/admin/dealers/{dealer_id}/password">
    <label>New password</label>
    <input type="password" name="password" minlength="6" required>
    <label>Administrator password</label>
    <input type="password" name="admin_password" required>
    <label>Reason</label>
    <input name="reason">
    <input type="hidden" name="confirm" value="1">
    <button type="submit">Update password</button>
  </form>
</div>
"""
    return admin_page("Edit dealer", body, "vendor_list")


def dealer_update_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    body = _form_body(req)
    preview, status = preview_update(dealer_id, body)
    if status >= 400:
        return dealer_edit_page(req, dealer_id, preview.get("message") or "Could not review changes")
    if not body.get("confirm"):
        preview["posted"] = body
        return dealer_edit_page(req, dealer_id, preview=preview)
    payload, status = update_profile(dealer_id, body, _admin(req))
    media, media_status = apply_media(dealer_id, req, _admin(req))
    if status >= 400:
        return dealer_edit_page(req, dealer_id, payload.get("message") or "Could not save")
    if media_status >= 400:
        return dealer_edit_page(req, dealer_id, media.get("message") or "Could not save images")
    return _redirect(f"/api/admin/dealers/{dealer_id}?notice=" + urllib.parse.quote(payload.get("message") or "Dealer profile updated."))


def dealer_password_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = set_password(dealer_id, _form_body(req), _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect(f"/api/admin/dealers/{dealer_id}/edit?{key}=" + urllib.parse.quote(payload.get("message") or "Updated"))


def dealer_password_reset_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = send_password_reset(dealer_id, _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect(f"/api/admin/dealers/{dealer_id}?{key}=" + urllib.parse.quote(payload.get("message") or "Sent"))


def dealer_gst_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    body = _form_body(req)
    payload, status = gst_action(dealer_id, _text(body.get("action")), body, _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect(f"/api/admin/dealers/{dealer_id}?tab=gst&{key}=" + urllib.parse.quote(payload.get("message") or "Updated"))


def dealer_account_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    body = _form_body(req)
    action = _text(body.get("action"))
    if action == "reject":
        from admin_mobile import reject_dealer

        payload, status = reject_dealer(dealer_id, body.get("reason") or "", _admin(req))
    elif action == "request_info":
        from admin_mobile import request_information

        payload, status = request_information(dealer_id, body.get("reason") or "", _admin(req))
    else:
        payload, status = account_action(dealer_id, action, body, _admin(req))
    key = "notice" if status < 400 else "error"
    target = "/api/admin/vendor_list" if action == "delete" and status < 400 else f"/api/admin/dealers/{dealer_id}"
    return _redirect(target + f"?{key}=" + urllib.parse.quote(payload.get("message") or "Updated"))


def dealer_note_save(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = save_note(dealer_id, req.form.get("body") if req.form else "", _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect(f"/api/admin/dealers/{dealer_id}?tab=notes&{key}=" + urllib.parse.quote(payload.get("message") or "Saved"))
