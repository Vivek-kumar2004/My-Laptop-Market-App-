from __future__ import annotations

import csv
import html
import io
import json
import urllib.parse

from flask import Response

from admin_data import analytics, dealer_by_id, dealer_records, filter_dealers, ist_label, paginate
from admin_layout import admin_page
from admin_web import _need, _notice, _redirect, _text, admin_session
from admin_warnings import CATEGORIES, LEVELS, list_warnings, save_note, send_warning, set_thread_status
from official_account import OFFICIAL_LOGO, OFFICIAL_SHOP_NAME, OFFICIAL_USERNAME


def _admin(req):
    session = admin_session(req) or {}
    return {"admin_id": session.get("admin_id"), "username": session.get("username")}


def _e(value) -> str:
    return html.escape(_text(value))


def _stat(label: str, value, href: str, comparison: dict | None = None) -> str:
    shown = "Data unavailable" if value is None else html.escape(str(value))
    extra = ""
    if comparison and comparison.get("percent") is not None:
        percent = comparison.get("percent")
        direction = "up" if float(percent) > 0 else ("down" if float(percent) < 0 else "flat")
        extra = f'<small class="delta {direction}">{html.escape(str(percent))}% vs previous period</small>'
    elif comparison and comparison.get("previous") is not None:
        extra = f'<small class="delta">Previous period: {html.escape(str(comparison.get("previous")))}</small>'
    return f'<a class="stat-card" href="{html.escape(href)}"><b>{shown}</b><span>{html.escape(label)}</span>{extra}</a>'


def _bars(chart: dict) -> str:
    if not chart or not chart.get("available"):
        return '<div class="empty-state">Data unavailable</div>'
    points = chart.get("points") or []
    peak = max([int(item.get("count") or 0) for item in points] or [1]) or 1
    bars = "".join(
        f'<span title="{_e(item.get("date"))}: {int(item.get("count") or 0)}" style="height:{max(4, int((int(item.get("count") or 0) / peak) * 140))}px"></span>'
        for item in points
    )
    return f'<div class="bars">{bars}</div>'


def _range_form(req, action: str) -> str:
    preset = _text(req.args.get("range") if req.args else "") or "last_30"
    options = [
        ("today", "Today"),
        ("yesterday", "Yesterday"),
        ("last_7", "Last 7 Days"),
        ("last_15", "Last 15 Days"),
        ("last_30", "Last 30 Days"),
        ("this_week", "This Week"),
        ("last_week", "Last Week"),
        ("this_month", "This Month"),
        ("last_month", "Last Month"),
        ("this_year", "This Year"),
        ("all_time", "All Time"),
        ("custom", "Custom Date Range"),
    ]
    opts = "".join(f'<option value="{key}"{" selected" if key==preset else ""}>{label}</option>' for key, label in options)
    start = _e(req.args.get("start") if req.args else "")
    end = _e(req.args.get("end") if req.args else "")
    return f"""
<form class="toolbar" method="get" action="{html.escape(action)}" id="rangeForm">
<select name="range" onchange="if(this.value!=='custom') this.form.submit()">{opts}</select>
<input type="date" name="start" value="{start}">
<input type="date" name="end" value="{end}">
<button type="submit">Apply dates</button>
<a class="btn ghost" href="{html.escape(action)}?range={html.escape(preset)}&start={start}&end={end}&refresh=1">Refresh</a>
</form>
"""


def dashboard_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    preset = _text(req.args.get("range") if req.args else "") or "last_30"
    start = _text(req.args.get("start") if req.args else "")
    end = _text(req.args.get("end") if req.args else "")
    if _text(req.args.get("refresh") if req.args else ""):
        from admin_data import invalidate

        invalidate()
    data = analytics(preset, start, end)
    cards = data.get("cards") or {}
    overall = data.get("overall") or {}
    period = data.get("period") or {}
    comparisons = data.get("comparisons") or {}
    charts = data.get("charts") or {}
    range_q = f"range={preset}&start={start}&end={end}"
    overall_stats = "".join(
        [
            _stat("Total registered dealers", overall.get("total_dealers", cards.get("total_dealers")), "/api/admin/vendor_list"),
            _stat("Enabled accounts", overall.get("enabled_accounts", cards.get("active_accounts")), "/api/admin/vendor_list?status=active"),
            _stat("Disabled accounts", overall.get("disabled_accounts", cards.get("inactive_accounts")), "/api/admin/vendor_list?status=inactive"),
            _stat("Current pending approvals", overall.get("pending_approvals"), "/api/admin/vendor_list?status=inactive"),
            _stat("Total GST verified dealers", overall.get("gst_verified", cards.get("gst_verified")), "/api/admin/vendor_list?filter=verified"),
            _stat("Total active stock", overall.get("active_stock", cards.get("active_stock")), "/api/admin/products"),
        ]
    )
    period_stats = "".join(
        [
            _stat("New registrations", period.get("new_registrations"), f"/api/admin/vendor_list?{range_q}&date_field=created_at", comparisons.get("new_registrations")),
            _stat("Unique active users", period.get("unique_active_users"), f"/api/admin/activity?{range_q}"),
            _stat("Users who logged in", period.get("users_logged_in"), f"/api/admin/activity?{range_q}"),
            _stat("Dealers approved", period.get("dealers_approved"), f"/api/admin/vendor_list?{range_q}&date_field=approved_at"),
            _stat("Dealers rejected", period.get("dealers_rejected"), f"/api/admin/vendor_list?{range_q}&date_field=rejected_at"),
            _stat("GST submissions", period.get("gst_submissions"), "/api/admin/gst"),
            _stat("GST approvals", period.get("gst_approvals"), "/api/admin/gst"),
            _stat("New stock uploaded", period.get("new_stock"), f"/api/admin/products?{range_q}", comparisons.get("new_stock")),
            _stat("Stock updated or deleted", period.get("stock_changed"), f"/api/admin/products?{range_q}&date_field=updated_at"),
            _stat("New requirements", period.get("new_requirements"), f"/api/admin/requirements_list?{range_q}", comparisons.get("new_requirements")),
            _stat("Shorts uploaded", period.get("shorts_uploaded"), f"/api/admin/shorts?{range_q}"),
            _stat("Messages sent", period.get("messages_sent"), "/api/admin/official", comparisons.get("messages_sent")),
            _stat("Support conversations started", period.get("support_started"), "/api/admin/official?filter=open"),
            _stat("Warnings issued", period.get("warnings_issued"), "/api/admin/warnings"),
            _stat("Campaigns sent", period.get("campaigns_sent"), f"/api/admin/campaigns/sent?{range_q}"),
        ]
    )
    platforms = charts.get("platforms") or {}
    platform_html = (
        f'<p>Android tokens: <b>{int(platforms.get("android") or 0)}</b></p><p>iOS tokens: <b>{int(platforms.get("ios") or 0)}</b></p>'
        if platforms.get("available")
        else '<div class="empty-state">Data unavailable</div>'
    )
    versions = charts.get("versions") or {}
    version_html = (
        "".join(f"<p>{_e(name)} · {count}</p>" for name, count in (versions.get("items") or []))
        if versions.get("available")
        else '<div class="empty-state">Data unavailable</div>'
    )
    body = f"""
<div class="page-head">
  <div><h1>Dashboard</h1><p>Overall platform totals stay constant. Selected period performance uses Asia/Kolkata dates. Last updated {_e(data.get("updated_at") or "—")}.</p></div>
  <div class="toolbar">
    <a class="btn" href="/api/admin/campaigns/new">Create Campaign</a>
    <a class="btn ghost" href="/api/admin/official">Open official chat</a>
  </div>
</div>
{_notice(req)}
{_range_form(req, "/api/admin/dashboard")}
<h2>Overall platform statistics</h2>
<div class="stat-grid">{overall_stats}</div>
<h2>Selected period performance</h2>
<p class="muted">These figures change with the selected dates. Missing historical timestamps are shown as Data unavailable. Background push token refreshes are not counted as user activity.</p>
<div class="stat-grid">{period_stats}</div>
<div class="chart-grid">
  <div class="card chart-card"><h3>Dealer registrations</h3>{_bars(charts.get("registrations") or {})}</div>
  <div class="card chart-card"><h3>Stock uploads</h3>{_bars(charts.get("stock") or {})}</div>
  <div class="card chart-card"><h3>Requirements posted</h3>{_bars(charts.get("requirements") or {})}</div>
  <div class="card chart-card"><h3>Marketplace activity</h3>{_bars(charts.get("marketplace") or {})}</div>
  <div class="card chart-card"><h3>Support message volume</h3>{_bars(charts.get("support") or {})}</div>
  <div class="card chart-card"><h3>Android versus iOS usage</h3>{platform_html}</div>
  <div class="card chart-card"><h3>Application version adoption</h3>{version_html}</div>
</div>
"""
    return admin_page("Dashboard", body, "dashboard")


def analytics_page(req) -> Response:
    return dashboard_page(req)


def _dealer_filters(req) -> dict:
    args = req.args or {}
    return {
        "q": args.get("q") or "",
        "status": args.get("status") or "",
        "gst": args.get("gst") or "",
        "city": args.get("city") or "",
        "state": args.get("state") or "",
        "platform": args.get("platform") or "",
        "version": args.get("version") or "",
        "filter": args.get("filter") or "",
        "range": args.get("range") or "",
        "start": args.get("start") or "",
        "end": args.get("end") or "",
        "date_field": args.get("date_field") or "",
        "sort": args.get("sort") or "shop_name",
        "dir": args.get("dir") or "asc",
        "page": args.get("page") or "1",
    }


def dealer_list_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    filters = _dealer_filters(req)
    rows = filter_dealers(filters)
    page_rows, total, page = paginate(rows, int(filters.get("page") or 1))
    pages = max(1, (total + 24) // 25)
    body_rows = []
    for row in page_rows:
        status = '<span class="badge ok">Active</span>' if row["status"] == 1 else '<span class="badge err">Suspended</span>'
        gst = '<span class="badge blue">Verified</span>' if row["gst_verified"] else '<span class="badge warn">Unverified</span>'
        last = ist_label(row["last_active"]) if row["last_active"] else "Data unavailable"
        body_rows.append(
            "<tr>"
            f'<td><input type="checkbox" name="ids" value="{row["id"]}" form="bulkDealers"></td>'
            f'<td><a class="dealer-cell" href="/api/admin/dealers/{row["id"]}"><img src="{_e(row["logo"])}" alt=""><span><b>{_e(row["shop_name"])}</b><br><small>@{_e(row["username"])}</small></span></a></td>'
            f'<td>{row["id"]}</td>'
            f'<td>{_e(row["mobile"])}</td>'
            f'<td>{_e(row["location"] or "—")}</td>'
            f"<td>{gst}</td><td>{status}</td>"
            f'<td>{row["stock_count"]}</td><td>{row["requirements_count"]}</td>'
            f'<td>{_e((row["created_at"] or "")[:10] or "—")}</td>'
            f"<td>{_e(last)}</td>"
            '<td class="admin-actions">'
            f'<a class="btn" href="/api/admin/official?dealer={row["id"]}">Message</a>'
            f'<a class="btn ghost" href="/api/admin/dealers/{row["id"]}">Open</a>'
            f'<a class="btn ghost" href="/api/admin/vendor_edit/{row["id"]}">Edit</a>'
            "</td></tr>"
        )
    empty = '<tr><td colspan="12"><div class="empty-state">No dealers match these filters.</div></td></tr>' if not body_rows else ""
    query = urllib.parse.urlencode({k: v for k, v in filters.items() if v and k != "page"})
    body = f"""
<div class="page-head">
  <div><h1>All Dealers</h1><p>{total} dealers · page {page} of {pages}</p></div>
  <div class="toolbar">
    <a class="btn ghost" href="/api/admin/add_vendor">Add dealer</a>
    <a class="btn" href="/api/admin/dealers.csv?{query}">Export CSV</a>
  </div>
</div>
{_notice(req)}
{_range_form(req, "/api/admin/vendor_list")}
<form class="card filters" method="get">
  <input name="q" value="{_e(filters["q"])}" placeholder="Search name, username, ID, mobile, GSTIN">
  <select name="filter">
    <option value="">All dealers</option>
    <option value="verified"{" selected" if filters["filter"]=="verified" else ""}>Verified dealers</option>
    <option value="unverified"{" selected" if filters["filter"]=="unverified" else ""}>Unverified dealers</option>
    <option value="recent"{" selected" if filters["filter"]=="recent" else ""}>Recently registered</option>
    <option value="no_stock"{" selected" if filters["filter"]=="no_stock" else ""}>No uploaded stock</option>
    <option value="no_requirements"{" selected" if filters["filter"]=="no_requirements" else ""}>No requirements</option>
    <option value="inactive_7"{" selected" if filters["filter"]=="inactive_7" else ""}>Inactive for 7 days</option>
    <option value="inactive_30"{" selected" if filters["filter"]=="inactive_30" else ""}>Inactive for 30 days</option>
    <option value="warned"{" selected" if filters["filter"]=="warned" else ""}>Previously warned</option>
    <option value="suspended"{" selected" if filters["filter"]=="suspended" else ""}>Suspended accounts</option>
  </select>
  <select name="status"><option value="">Any account status</option><option value="active"{" selected" if filters["status"]=="active" else ""}>Active</option><option value="inactive"{" selected" if filters["status"]=="inactive" else ""}>Inactive</option></select>
  <input name="city" value="{_e(filters["city"])}" placeholder="City">
  <input name="state" value="{_e(filters["state"])}" placeholder="State">
  <select name="platform"><option value="">Android and iOS</option><option value="android"{" selected" if filters["platform"]=="android" else ""}>Android</option><option value="ios"{" selected" if filters["platform"]=="ios" else ""}>iOS</option></select>
  <input name="version" value="{_e(filters["version"])}" placeholder="App version">
  <select name="sort">
    <option value="shop_name">Sort by name</option>
    <option value="id"{" selected" if filters["sort"]=="id" else ""}>Dealer ID</option>
    <option value="created_at"{" selected" if filters["sort"]=="created_at" else ""}>Registration date</option>
    <option value="last_active"{" selected" if filters["sort"]=="last_active" else ""}>Last active</option>
    <option value="stock_count"{" selected" if filters["sort"]=="stock_count" else ""}>Stock count</option>
  </select>
  <button type="submit">Apply</button>
</form>
<form id="bulkDealers" method="get" action="/api/admin/official/broadcast"></form>
<div class="card table-card">
<table class="admin-table">
<thead><tr><th></th><th>Dealer</th><th>ID</th><th>Mobile</th><th>City</th><th>GST</th><th>Account</th><th>Stock</th><th>Asks</th><th>Registered</th><th>Last active</th><th>Actions</th></tr></thead>
<tbody>{''.join(body_rows)}{empty}</tbody>
</table>
</div>
<div class="toolbar">
  <a class="btn ghost" href="?{query}&page={max(1, page-1)}">Previous</a>
  <a class="btn ghost" href="?{query}&page={min(pages, page+1)}">Next</a>
</div>
"""
    return admin_page("All Dealers", body, "vendor_list")


def dealer_csv(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = filter_dealers(_dealer_filters(req))
    buffer = io.StringIO()
    writer = csv.writer(buffer)
    writer.writerow(["id", "shop_name", "username", "mobile", "email", "city", "state", "gstin", "gst_verified", "status", "stock_count", "requirements_count", "created_at", "last_active"])
    for row in rows:
        writer.writerow([row["id"], row["shop_name"], row["username"], row["mobile"], row["email"], row["location"], row["state"], row["gstin"], row["gst_verified"], row["status"], row["stock_count"], row["requirements_count"], row["created_at"], row["last_active"]])
    response = Response(buffer.getvalue(), mimetype="text/csv")
    response.headers["Content-Disposition"] = "attachment; filename=dealers.csv"
    return response


def dealer_profile_page(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    records = dealer_records(dealer_id)
    dealer = records.get("dealer")
    if not dealer:
        return _redirect("/api/admin/vendor_list?error=" + urllib.parse.quote("Dealer not found"))
    tab = _text(req.args.get("tab") if req.args else "") or "overview"
    tabs = [
        ("overview", "Overview"),
        ("stock", "Uploaded Stock"),
        ("requirements", "Requirements"),
        ("shorts", "Shorts"),
        ("official", "Official Conversations"),
        ("warnings", "Warnings"),
        ("activity", "Activity History"),
        ("invoices", "Invoices"),
        ("notes", "Admin Notes"),
    ]
    tab_html = "".join(f'<a class="{"active" if key==tab else ""}" href="/api/admin/dealers/{dealer_id}?tab={key}">{label}</a>' for key, label in tabs)
    cover = f'style="background-image:url({html.escape(dealer["cover"])})"' if dealer.get("cover") else ""
    status = "Active" if dealer["status"] == 1 else "Suspended"
    gst = "GST verified" if dealer["gst_verified"] else "GST unverified"
    suspend = (
        f'<a class="btn danger" href="/api/admin/vendor_deactivate/{dealer_id}" data-confirm="Suspend this dealer account? Listings stay stored." data-confirm-title="Suspend account">Suspend Account</a>'
        if dealer["status"] == 1
        else f'<a class="btn ok" href="/api/admin/vendor_activate/{dealer_id}" data-confirm="Restore this dealer account?" data-confirm-title="Restore account">Restore Account</a>'
    )
    content = ""
    if tab == "overview":
        content = f"""
<div class="card">
<p><b>Business details</b></p>
<p>Contact: {_e(dealer.get("contact_person") or "—")}<br>Mobile: {_e(dealer.get("mobile"))}<br>Email: {_e(dealer.get("email") or "—")}<br>City: {_e(dealer.get("location") or "—")}, {_e(dealer.get("state") or "")}<br>GSTIN: {_e(dealer.get("gstin") or "—")}<br>GST status: {gst}<br>App version: {_e(dealer.get("app_version") or "Data unavailable")}<br>Platform: {_e(", ".join(dealer.get("platforms") or []) or "Data unavailable")}</p>
</div>
"""
    elif tab == "stock":
        rows = "".join(f'<tr><td>{int(row.get("id") or 0)}</td><td>{_e(row.get("product_name"))}</td><td>{_e(row.get("price"))}</td><td><a href="/api/admin/products/{int(row.get("id") or 0)}">View</a></td></tr>' for row in records["products"]) or '<tr><td colspan="4">No stock uploaded.</td></tr>'
        content = f'<div class="card table-card"><table class="admin-table"><thead><tr><th>ID</th><th>Listing</th><th>Price</th><th></th></tr></thead><tbody>{rows}</tbody></table></div>'
    elif tab == "requirements":
        rows = "".join(f'<tr><td>{_e(row.get("id"))}</td><td>{_e(row.get("title") or row.get("product_name") or row.get("requirement"))}</td><td>{_e(row.get("status"))}</td></tr>' for row in records["requirements"]) or '<tr><td colspan="3">No requirements.</td></tr>'
        content = f'<div class="card table-card"><table class="admin-table"><thead><tr><th>ID</th><th>Requirement</th><th>Status</th></tr></thead><tbody>{rows}</tbody></table></div>'
    elif tab == "shorts":
        rows = "".join(f'<tr><td>{_e(row.get("id"))}</td><td>{_e(row.get("title") or row.get("caption"))}</td><td>{_e(row.get("moderation_status") or row.get("status"))}</td></tr>' for row in records["shorts"]) or '<tr><td colspan="3">No Shorts.</td></tr>'
        content = f'<div class="card table-card"><table class="admin-table"><thead><tr><th>ID</th><th>Short</th><th>Status</th></tr></thead><tbody>{rows}</tbody></table></div>'
    elif tab == "official":
        bubbles = "".join(f'<div class="bubble {"mine" if int(row.get("sender_id") or 0) != dealer_id else ""}">{_e(row.get("message"))}<small>{_e(ist_label(row.get("created_at")))}</small></div>' for row in records["official"]) or '<div class="empty-state">No official messages yet.</div>'
        content = f'<div class="card"><p class="muted">Private dealer-to-dealer chats stay on the Vendor chats page.</p><div class="chat-history">{bubbles}</div><a class="btn" href="/api/admin/official?dealer={dealer_id}">Open live chat</a></div>'
    elif tab == "warnings":
        rows = "".join(f'<tr><td>{_e(ist_label(row.get("created_at")))}</td><td>{_e(row.get("level"))}</td><td>{_e(row.get("category"))}</td><td>{_e(row.get("status"))}</td></tr>' for row in records["warnings"]) or '<tr><td colspan="4">No warnings recorded.</td></tr>'
        content = f'<div class="card table-card"><table class="admin-table"><thead><tr><th>Date</th><th>Level</th><th>Category</th><th>Status</th></tr></thead><tbody>{rows}</tbody></table></div>'
    elif tab == "activity":
        items = "".join(f'<p><b>{_e(ist_label(item.get("at")))}</b><br>{_e(item.get("label"))}</p>' for item in records["timeline"]) or '<div class="empty-state">No activity recorded yet.</div>'
        content = f'<div class="card">{items}</div>'
    elif tab == "invoices":
        rows = "".join(f'<tr><td>{_e(row.get("invoice_number") or row.get("id"))}</td><td>{_e(row.get("created_at"))}</td><td>{_e(row.get("amount"))}</td></tr>' for row in records["invoices"]) or '<tr><td colspan="3">No invoices.</td></tr>'
        content = f'<div class="card table-card"><table class="admin-table"><thead><tr><th>Invoice</th><th>Date</th><th>Amount</th></tr></thead><tbody>{rows}</tbody></table></div>'
    else:
        notes = "".join(f'<p><b>{_e(row.get("admin_username") or "Admin")}</b> · {_e(ist_label(row.get("created_at")))}<br>{_e(row.get("body"))}</p>' for row in records["notes"]) or '<p class="muted">No private notes yet.</p>'
        content = f"""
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
    body = f"""
{_notice(req)}
<div class="card profile-hero">
  <div class="profile-cover" {cover}></div>
  <div class="profile-body">
    <img class="logo" src="{_e(dealer["logo"])}" alt="">
    <div>
      <h1>{_e(dealer["shop_name"])}</h1>
      <p>@{_e(dealer["username"])} · Dealer #{dealer["id"]} · <span class="badge blue">{gst}</span> · <span class="badge">{status}</span></p>
      <p class="muted">Registered {_e((dealer.get("created_at") or "")[:10] or "—")} · Last active {_e(ist_label(dealer["last_active"]) if dealer.get("last_active") else "Data unavailable")}</p>
    </div>
  </div>
</div>
<div class="quick-actions">
  <a class="btn" href="/api/admin/official?dealer={dealer_id}">Send Message</a>
  <a class="btn ghost" href="/api/admin/warnings/new?dealer={dealer_id}">Send Warning</a>
  <a class="btn ghost" href="/api/admin/dealers/{dealer_id}?tab=stock">View Listings</a>
  <a class="btn ghost" href="/api/admin/vendor_edit/{dealer_id}">Edit Dealer</a>
  {suspend}
</div>
<div class="tabs">{tab_html}</div>
{content}
"""
    return admin_page(dealer["shop_name"] or "Dealer", body, "vendor_list")


def dealer_note_save(req, dealer_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = save_note(dealer_id, req.form.get("body") if req.form else "", _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect(f"/api/admin/dealers/{dealer_id}?tab=notes&{key}=" + urllib.parse.quote(payload.get("message") or "Saved"))


def gst_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = [row for row in filter_dealers({}) if row["gstin"]]
    pending = [row for row in rows if not row["gst_verified"]]
    verified = [row for row in rows if row["gst_verified"]]
    def table(items):
        body = "".join(
            f'<tr><td><a href="/api/admin/dealers/{row["id"]}">{_e(row["shop_name"])}</a></td><td>{_e(row["gstin"])}</td><td>{_e(row["location"])}</td><td><a class="btn" href="/api/admin/official?dealer={row["id"]}">Message</a></td></tr>'
            for row in items
        ) or '<tr><td colspan="4">None</td></tr>'
        return f'<div class="card table-card"><table class="admin-table"><thead><tr><th>Dealer</th><th>GSTIN</th><th>City</th><th></th></tr></thead><tbody>{body}</tbody></table></div>'
    body = f"""
<div class="page-head"><div><h1>GST Verification</h1><p>{len(pending)} pending · {len(verified)} verified</p></div></div>
<h3>Pending</h3>{table(pending)}
<h3>Verified</h3>{table(verified)}
"""
    return admin_page("GST Verification", body, "gst")


def activity_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    filters = {
        "range": (req.args.get("range") if req.args else "") or "",
        "start": (req.args.get("start") if req.args else "") or "",
        "end": (req.args.get("end") if req.args else "") or "",
        "date_field": "last_active",
    }
    rows = sorted(filter_dealers(filters), key=lambda row: row.get("last_active") or "", reverse=True)
    body_rows = "".join(
        f'<tr><td><a href="/api/admin/dealers/{row["id"]}">{_e(row["shop_name"])}</a></td><td>{_e(ist_label(row["last_active"]) if row["last_active"] else "Data unavailable")}</td><td>{_e(", ".join(row["platforms"]) or "Data unavailable")}</td><td>{_e(row["app_version"] or "Data unavailable")}</td><td><a class="btn" href="/api/admin/official?dealer={row["id"]}">Message</a></td></tr>'
        for row in rows[:100]
    )
    body = f"""
<div class="page-head"><div><h1>Dealer Activity</h1><p>Last active uses recorded login or message timestamps. Push token refreshes are not counted as genuine activity.</p></div></div>
{_range_form(req, "/api/admin/activity")}
<div class="card table-card"><table class="admin-table"><thead><tr><th>Dealer</th><th>Last active</th><th>Platform</th><th>Version</th><th></th></tr></thead><tbody>{body_rows}</tbody></table></div>
"""
    return admin_page("Dealer Activity", body, "activity")


def warnings_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = list_warnings()
    body_rows = "".join(
        f'<tr><td>{_e(ist_label(row.get("created_at")))}</td><td><a href="/api/admin/dealers/{int(row.get("dealer_id") or 0)}">#{int(row.get("dealer_id") or 0)}</a></td><td>{_e(row.get("level"))}</td><td>{_e(row.get("category"))}</td><td>{_e(row.get("status"))}</td></tr>'
        for row in rows
    ) or '<tr><td colspan="5"><div class="empty-state">No warnings yet.</div></td></tr>'
    body = f"""
<div class="page-head"><div><h1>Warnings and Reports</h1><p>Warnings are sent through the official conversation. Accounts are never suspended automatically.</p></div>
<a class="btn" href="/api/admin/warnings/new">Send warning</a></div>
{_notice(req)}
<div class="card table-card"><table class="admin-table"><thead><tr><th>Date</th><th>Dealer</th><th>Level</th><th>Category</th><th>Status</th></tr></thead><tbody>{body_rows}</tbody></table></div>
"""
    return admin_page("Warnings and Reports", body, "warnings")


def warning_form_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    dealer_id = int(req.args.get("dealer") or 0) if req.args else 0
    dealer = dealer_by_id(dealer_id) if dealer_id else None
    dealers = filter_dealers({})
    options = "".join(f'<option value="{row["id"]}"{" selected" if row["id"]==dealer_id else ""}>{_e(row["shop_name"])} · #{row["id"]}</option>' for row in dealers)
    cats = "".join(f'<option value="{_e(item)}">{_e(item)}</option>' for item in CATEGORIES)
    levels = "".join(f'<option value="{_e(item)}">{_e(item)}</option>' for item in LEVELS)
    preview_name = _e((dealer or {}).get("shop_name") or "Dealer")
    body = f"""
<div class="page-head"><div><h1>Send warning</h1><p>Preview the official message before sending. Suspension still needs a separate confirmation.</p></div></div>
{_notice(req)}
<div class="card">
<form method="post" action="/api/admin/warnings/new" id="warningForm">
<label>Dealer</label><select name="dealer_id" required>{options}</select>
<label>Category</label><select name="category">{cats}</select>
<label>Level</label><select name="level">{levels}</select>
<label>Attach listing ID (optional)</label><input name="listing_id" placeholder="Listing ID">
<label>Instructions</label><textarea name="instructions" placeholder="What the dealer should correct"></textarea>
<label>Custom message (optional)</label><textarea name="message" id="warningMessage" placeholder="Leave blank to use the standard warning text"></textarea>
<div class="card" id="warningPreview"><b>Preview</b><p>Hello {preview_name}, this warning will be delivered by {html.escape(OFFICIAL_SHOP_NAME)}.</p></div>
<button type="submit" data-confirm="Send this warning through the official My Laptop Market conversation?" data-confirm-title="Send warning">Send warning</button>
</form>
</div>
"""
    return admin_page("Send warning", body, "warnings")


def warning_send_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = send_warning(req.form.to_dict() if req.form else {}, _admin(req))
    key = "notice" if status < 400 else "error"
    dealer_id = int((req.form.get("dealer_id") if req.form else 0) or 0)
    target = f"/api/admin/dealers/{dealer_id}?tab=warnings" if dealer_id else "/api/admin/warnings"
    return _redirect(target + f"?{key}=" + urllib.parse.quote(payload.get("message") or "Done"))


def audit_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    from firebase_admin import firestore

    rows = []
    for doc in firestore.client().collection("admin_audit").stream():
        rows.append(doc.to_dict() or {})
    rows.sort(key=lambda row: _text(row.get("created_at")), reverse=True)
    body_rows = "".join(
        f'<tr><td>{_e(ist_label(row.get("created_at")))}</td><td>{_e(row.get("admin_username"))}</td><td>{_e(row.get("action"))}</td><td>{_e(row.get("target_type"))} {_e(row.get("target_id"))}</td></tr>'
        for row in rows[:200]
    ) or '<tr><td colspan="4">No audit events yet.</td></tr>'
    body = f"""
<div class="page-head"><div><h1>Audit Logs</h1><p>Administrator identity is stored here. Dealers only see the official My Laptop Market account.</p></div></div>
<div class="card table-card"><table class="admin-table"><thead><tr><th>When</th><th>Admin</th><th>Action</th><th>Target</th></tr></thead><tbody>{body_rows}</tbody></table></div>
"""
    return admin_page("Audit Logs", body, "audit")


def settings_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    from admin_notify import load_summary_config, save_summary_config

    if req.method == "POST":
        enabled = _text(req.form.get("enabled") if req.form else "") == "1"
        hour = req.form.get("hour_ist") if req.form else 21
        payload, status = save_summary_config({"enabled": enabled, "hour_ist": hour}, _admin(req))
        if status != 200:
            return _redirect("/api/admin/settings?error=" + urllib.parse.quote(payload.get("message") or "Could not save schedule"))
        return _redirect("/api/admin/settings?notice=" + urllib.parse.quote("Daily summary schedule saved"))
    config = load_summary_config()
    hours = "".join(
        f'<option value="{hour}"{" selected" if hour == int(config["hour_ist"]) else ""}>{hour:02d}:00 IST</option>'
        for hour in range(24)
    )
    body = f"""
{_notice(req)}
<div class="page-head"><div><h1>Settings</h1><p>Official identity and support defaults.</p></div></div>
<div class="card">
<p><img src="{html.escape(OFFICIAL_LOGO)}" alt="" style="width:48px;height:48px;border-radius:12px;vertical-align:middle"> <b>{html.escape(OFFICIAL_SHOP_NAME)}</b> · @{html.escape(OFFICIAL_USERNAME)} · Official Account</p>
<p class="muted">This protected account is reused for every administrator reply. Duplicate official accounts are blocked by the backend.</p>
<p>Times in this console are shown in Indian Standard Time.</p>
<p><a class="btn ghost" href="/api/admin/official/reports">Delivery reports and test accounts</a>
<a class="btn ghost" href="/api/admin/access">Mobile administrator access</a></p>
</div>
<div class="card">
<h2>Daily summary schedule</h2>
<p class="muted">Sends one administrator summary each day at the selected India time. Dealer accounts are not notified.</p>
<form method="post" action="/api/admin/settings">
<label><input type="checkbox" name="enabled" value="1"{" checked" if config.get("enabled") else ""}> Enable daily administrator summary</label>
<label>Send at</label>
<select name="hour_ist">{hours}</select>
<button type="submit">Save schedule</button>
</form>
</div>
"""
    return admin_page("Settings", body, "settings")


def access_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    from admin_access import list_access, lookup_vendor, save_access

    admin = _admin(req)
    if req.method == "POST":
        action = _text(req.form.get("action") if req.form else "") or "lookup"
        vendor_id = _text(req.form.get("vendor_id") if req.form else "")
        query = _text(req.form.get("q") if req.form else "")
        if action == "lookup":
            return _redirect("/api/admin/access?vendor_id=" + urllib.parse.quote(vendor_id) + "&q=" + urllib.parse.quote(query))
        if action == "grant":
            confirmed = _text(req.form.get("confirm") if req.form else "") == "1"
            if not confirmed:
                return _redirect("/api/admin/access?vendor_id=" + urllib.parse.quote(vendor_id) + "&error=" + urllib.parse.quote("Confirm the dealer name and vendor ID before granting access."))
            payload, status = save_access({"vendor_id": vendor_id, "action": "grant"}, admin)
            if status != 200:
                return _redirect("/api/admin/access?error=" + urllib.parse.quote(payload.get("message") or "Could not grant access"))
            return _redirect("/api/admin/access?notice=" + urllib.parse.quote("Administrator access granted"))
        if action == "revoke":
            payload, status = save_access({"vendor_id": vendor_id, "action": "revoke"}, admin)
            if status != 200:
                return _redirect("/api/admin/access?error=" + urllib.parse.quote(payload.get("message") or "Could not revoke access"))
            return _redirect("/api/admin/access?notice=" + urllib.parse.quote("Administrator access revoked"))
        return _redirect("/api/admin/access?error=" + urllib.parse.quote("Unknown action"))

    vendor_id = _text(req.args.get("vendor_id") if req.args else "")
    query = _text(req.args.get("q") if req.args else "")
    lookup = lookup_vendor(vendor_id, query) if vendor_id or query else {"matches": []}
    matches = lookup.get("matches") or []
    match_html = ""
    if vendor_id or query:
        if not matches:
            match_html = '<div class="empty-state">No matching dealer account.</div>'
        else:
            rows = []
            for item in matches:
                rows.append(
                    f"""
<div class="card">
<p><b>{_e(item.get("shop_name"))}</b></p>
<p>Vendor ID {_e(item.get("vendor_id"))} · @{_e(item.get("username"))} · {_e(item.get("contact_person"))} · {_e(item.get("city"))}</p>
<form method="post" action="/api/admin/access">
<input type="hidden" name="action" value="grant">
<input type="hidden" name="vendor_id" value="{_e(item.get("vendor_id"))}">
<label><input type="checkbox" name="confirm" value="1" required> I confirm this dealer name and vendor ID</label>
<button type="submit">Grant mobile administrator access</button>
</form>
</div>
"""
                )
            match_html = "".join(rows)
    grants = list_access().get("grants") or []
    grant_rows = "".join(
        f"""
<tr>
<td>{_e(item.get("shop_name"))}</td>
<td>{_e(item.get("vendor_id"))}</td>
<td>@{_e(item.get("username"))}</td>
<td>
<form method="post" action="/api/admin/access">
<input type="hidden" name="action" value="revoke">
<input type="hidden" name="vendor_id" value="{_e(item.get("vendor_id"))}">
<button type="submit" class="btn ghost">Revoke</button>
</form>
</td>
</tr>
"""
        for item in grants
    ) or '<tr><td colspan="4">No mobile administrators are authorised yet.</td></tr>'
    body = f"""
{_notice(req)}
<div class="page-head"><div><h1>Mobile administrator access</h1><p>Grant Switch to Admin Mode only after you confirm the dealer name and vendor ID. Access is stored on the server.</p></div></div>
<div class="card">
<form method="post" action="/api/admin/access">
<input type="hidden" name="action" value="lookup">
<label>Vendor ID</label>
<input type="text" name="vendor_id" value="{_e(vendor_id)}" inputmode="numeric">
<label>Dealer name or username</label>
<input type="text" name="q" value="{_e(query)}">
<button type="submit">Find dealer</button>
</form>
</div>
{match_html}
<div class="card">
<h2>Authorised mobile administrators</h2>
<table>
<thead><tr><th>Dealer</th><th>Vendor ID</th><th>Username</th><th></th></tr></thead>
<tbody>{grant_rows}</tbody>
</table>
</div>
"""
    return admin_page("Mobile Admin Access", body, "access")


def push_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    body = """
<div class="page-head"><div><h1>Push Notifications</h1><p>Direct chat replies can notify a dealer. Broadcast pushes stay on the Broadcast Messages page and need confirmation.</p></div></div>
<div class="card">
<p>Inbox delivery and push delivery are tracked separately in delivery reports.</p>
<p>Do not send production broadcasts from this page.</p>
<a class="btn" href="/api/admin/official/broadcast">Open broadcast composer</a>
<a class="btn ghost" href="/api/admin/app_update">App update notifications</a>
</div>
"""
    return admin_page("Push Notifications", body, "push")


def search_json(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return Response(json.dumps({"success": False, "message": "Admin login required."}), status=401, mimetype="application/json")
    from admin_data import global_search

    payload = global_search(_text(req.args.get("q") if req.args else ""))
    return Response(json.dumps(payload), mimetype="application/json")
