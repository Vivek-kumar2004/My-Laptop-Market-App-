from __future__ import annotations

import html

from flask import Response

from admin_campaigns import ACTION_BUTTONS, AUDIENCE_FILTERS, CAMPAIGN_TYPES, DELIVERY_METHODS, analytics, campaigns, catalog, duplicate, preview, save
from admin_crm_web import _range_form
from admin_layout import admin_page
from admin_web import _need, _notice, _redirect, _text, admin_session
from official_account import OFFICIAL_LOGO, OFFICIAL_SHOP_NAME
from official_messages import cancel_campaign, save_template, templates


def _admin(req):
    session = admin_session(req) or {}
    return {"admin_id": session.get("admin_id"), "username": session.get("username")}


def _e(value) -> str:
    return html.escape(_text(value))


def _nav(active: str) -> str:
    links = [
        ("/api/admin/campaigns/new", "Create Campaign", "campaigns/new"),
        ("/api/admin/campaigns", "All Campaigns", "campaigns"),
        ("/api/admin/campaigns/drafts", "Drafts", "campaigns/drafts"),
        ("/api/admin/campaigns/scheduled", "Scheduled", "campaigns/scheduled"),
        ("/api/admin/campaigns/sent", "Sent", "campaigns/sent"),
        ("/api/admin/campaigns/templates", "Templates", "campaigns/templates"),
        ("/api/admin/campaigns/analytics", "Campaign Analytics", "campaigns/analytics"),
        ("/api/admin/campaigns/history", "Notification History", "campaigns/history"),
    ]
    return '<div class="toolbar">' + "".join(
        f'<a class="btn{" " if key==active else " ghost"}" href="{href}">{label}</a>' for href, label, key in links
    ) + "</div>"


def composer_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    types = "".join(f'<label class="stat-card"><input type="radio" name="campaign_type" value="{key}"{" checked" if key=="general" else ""}> {_e(label)}</label>' for key, label in CAMPAIGN_TYPES)
    methods = "".join(f'<label><input type="radio" name="delivery_method" value="{key}"{" checked" if key=="both" else ""}> {_e(label)}</label><br>' for key, label in DELIVERY_METHODS)
    audiences = "".join(f'<label><input type="checkbox" name="filters" value="{key}"> {_e(label)}</label><br>' for key, label in AUDIENCE_FILTERS)
    actions = "".join(f'<option value="{_e(label)}">{_e(label)}</option>' for label in ACTION_BUTTONS)
    body = f"""
<div class="page-head"><div><h1>Create Campaign</h1><p>Official messages use the protected My Laptop Market identity. Campaigns stay disabled until you confirm a send.</p></div></div>
{_notice(req)}
{_nav("campaigns/new")}
<form class="card" method="post" action="/api/admin/campaigns/save" enctype="multipart/form-data" id="campaignComposer">
  <p id="campaignStepLabel"><b>Step 1 of 5</b> · Campaign type</p>
  <div data-step="1">
  <h3>1. Campaign type</h3>
  <div class="stat-grid">{types}</div>
  <h3>Delivery method</h3>
  {methods}
  <div class="card" style="display:flex;gap:12px;align-items:center;margin:12px 0">
    <img src="{_e(OFFICIAL_LOGO)}" alt="" width="42" height="42" style="border-radius:12px">
    <div><b>{_e(OFFICIAL_SHOP_NAME)}</b> <span class="badge blue">Verified</span><br><small>Official Account</small></div>
  </div>
  </div>
  <div data-step="2" hidden>
  <h3>2. Select audience</h3>
  {audiences}
  <div class="dealer-picker">
    <label>Search by dealer name, business, mobile, city or state</label>
    <input type="hidden" name="dealer_ids" id="campaignDealerIds">
    <input type="hidden" name="city" id="campaignCities">
    <input type="hidden" name="state" id="campaignStates">
    <input id="campaignDealerSearch" type="search" placeholder="Search by dealer name, business, mobile, city or state" autocomplete="off">
    <div class="toolbar">
      <button type="button" id="campaignSelectAll">Select All Matching Dealers</button>
      <button type="button" id="campaignClearSelected">Clear Selection</button>
      <button type="button" id="campaignViewSelected">View Selected Dealers</button>
    </div>
    <p id="campaignSelectedCount" class="muted">0 selected recipients</p>
    <div id="campaignDealerSuggest" class="dealer-suggest" hidden></div>
    <div id="campaignDealerSelected" class="dealer-selected"></div>
    <label>Search state</label>
    <input id="campaignStateSearch" type="search" placeholder="Search state" autocomplete="off">
    <div id="campaignStateChoices" class="dealer-selected"></div>
    <label>Search city</label>
    <input id="campaignCitySearch" type="search" placeholder="Search city" autocomplete="off">
    <div id="campaignCityChoices" class="dealer-selected"></div>
  </div>
  <input name="category" placeholder="Product category">
  <input type="date" name="registered_start">
  <input type="date" name="registered_end">
  <input name="q" placeholder="Search recipient preview">
  <p class="muted">Promotional consent, notification preferences, account restrictions and opt-outs are applied automatically. Recipients are deduplicated.</p>
  </div>
  <div data-step="3" hidden>
  <h3>3. Write message</h3>
  <input name="internal_name" placeholder="Internal campaign name" required>
  <input name="title" placeholder="Notification title" required>
  <textarea name="body_en" rows="5" placeholder="English message" required></textarea>
  <textarea name="body_hi" rows="5" placeholder="Hindi message"></textarea>
  <p class="muted">Personalise with {{dealerName}}, {{businessName}}, {{city}}, {{appVersion}}. Emoji supported.</p>
  <input name="banner_url" placeholder="Promotional banner image URL">
  <input name="image_url" placeholder="Image attachment URL">
  <input type="file" name="image" accept="image/*">
  <input name="pdf_url" placeholder="PDF attachment URL">
  <input type="file" name="pdf" accept="application/pdf">
  <input name="website_link" placeholder="Website link">
  <input name="app_link" placeholder="Application deep link">
  <label>Call to action <select name="cta"><option value="">None</option>{actions}</select></label>
  <label><input type="checkbox" name="allow_replies" value="1" checked> Allow dealer replies</label>
  </div>
  <div data-step="4" hidden>
  <h3>4. Preview</h3>
  <p class="muted">Preview lists every eligible dealer for the current audience before anything is sent.</p>
  <p id="campaignPreviewSummary" class="muted">0 selected recipients</p>
  <button name="action" value="preview" type="submit">Preview Campaign</button>
  </div>
  <div data-step="5" hidden>
  <h3>5. Send or schedule</h3>
  <label>Schedule in Indian Standard Time <input type="datetime-local" name="schedule_at"></label>
  <label><input type="checkbox" name="confirm" value="1"> I confirm the campaign title, audience, recipient count, delivery method, schedule and preview.</label>
  <label><input type="checkbox" name="confirm_broadcast" value="1"> Additional confirmation for broadcasts targeting many dealers.</label>
  <div class="toolbar">
    <button name="action" value="test" type="submit">Send Test Message</button>
    <button name="action" value="draft" type="submit">Save Draft</button>
    <button name="action" value="send" type="submit">Send Now</button>
    <button name="action" value="schedule" type="submit">Schedule for Later</button>
    <button name="save_template" value="1" type="submit">Save as Template</button>
  </div>
  </div>
  <div class="toolbar">
    <button type="button" id="campaignPrev">Previous</button>
    <button type="button" id="campaignNext">Next</button>
  </div>
</form>
<script>
(function () {{
  const search = document.getElementById('campaignDealerSearch');
  const panel = document.getElementById('campaignDealerSuggest');
  const selectedBox = document.getElementById('campaignDealerSelected');
  const hidden = document.getElementById('campaignDealerIds');
  const count = document.getElementById('campaignSelectedCount');
  const cityHidden = document.getElementById('campaignCities');
  const stateHidden = document.getElementById('campaignStates');
  if (!search || !panel || !selectedBox || !hidden) return;
  const selected = new Map();
  let matches = [];
  let places = [];
  const chosenStates = new Set();
  const chosenCities = new Set();
  const adminBase = location.pathname.indexOf('/api/admin') === 0 ? '/api/admin' : '/admin';
  function sync() {{
    hidden.value = Array.from(selected.keys()).join(',');
    if (cityHidden) cityHidden.value = Array.from(chosenCities).join(',');
    if (stateHidden) stateHidden.value = Array.from(chosenStates).join(',');
    if (count) count.textContent = selected.size + ' selected recipients';
    const previewSummary = document.getElementById('campaignPreviewSummary');
    if (previewSummary) previewSummary.textContent = selected.size + ' selected recipients' + (chosenStates.size ? ' · states ' + Array.from(chosenStates).join(', ') : '') + (chosenCities.size ? ' · cities ' + Array.from(chosenCities).join(', ') : '');
    selectedBox.innerHTML = Array.from(selected.values()).map(function (row) {{
      return '<button type="button" class="btn ghost" data-id="' + row.id + '">' + row.label + ' ×</button>';
    }}).join('');
  }}
  function render(rows) {{
    matches = rows;
    if (!rows.length) {{
      panel.hidden = false;
      panel.innerHTML = '<div class="search-item">No matching dealers</div>';
      return;
    }}
    panel.hidden = false;
    panel.innerHTML = rows.map(function (row) {{
      const label = (row.shop_name || row.username || ('Dealer #' + row.id));
      const meta = [row.mobile, row.location, row.state, row.gst_verified ? 'GST verified' : 'GST unverified', row.status === 1 ? 'Active' : 'Inactive'].filter(Boolean).join(' · ');
      const logo = row.logo ? '<img src="' + row.logo + '" alt="" width="32" height="32" style="border-radius:16px">' : '';
      const checked = selected.has(String(row.id)) ? ' checked' : '';
      return '<label class="search-item"><input type="checkbox" data-id="' + row.id + '" data-label="' + label.replace(/"/g, '') + '"' + checked + '>' + logo + '<span class="search-meta"><strong>' + label + '</strong><span>' + meta + '</span></span></label>';
    }}).join('');
  }}
  function renderPlaces() {{
    const stateBox = document.getElementById('campaignStateChoices');
    const cityBox = document.getElementById('campaignCityChoices');
    const stateNeedle = (document.getElementById('campaignStateSearch').value || '').trim().toLowerCase();
    const cityNeedle = (document.getElementById('campaignCitySearch').value || '').trim().toLowerCase();
    const states = places.filter(function (row) {{ return !stateNeedle || row.state.toLowerCase().indexOf(stateNeedle) >= 0; }}).slice(0, 12);
    if (stateBox) stateBox.innerHTML = states.map(function (row) {{
      return '<button type="button" class="btn ghost" data-state="' + row.state + '">' + (chosenStates.has(row.state) ? '✓ ' : '') + row.state + '</button>';
    }}).join('');
    const cities = [];
    places.forEach(function (row) {{
      if (chosenStates.size && !chosenStates.has(row.state)) return;
      (row.cities || []).forEach(function (city) {{ if (cities.indexOf(city) < 0) cities.push(city); }});
    }});
    if (cityBox) cityBox.innerHTML = cities.filter(function (city) {{ return !cityNeedle || city.toLowerCase().indexOf(cityNeedle) >= 0; }}).slice(0, 16).map(function (city) {{
      return '<button type="button" class="btn ghost" data-city="' + city + '">' + (chosenCities.has(city) ? '✓ ' : '') + city + '</button>';
    }}).join('');
  }}
  let timer = 0;
  search.addEventListener('input', function () {{
    const q = search.value.trim();
    clearTimeout(timer);
    if (!q) {{ panel.hidden = true; panel.innerHTML = ''; matches = []; return; }}
    panel.hidden = false;
    panel.innerHTML = '<div class="search-item">Searching dealers…</div>';
    timer = setTimeout(function () {{
      fetch(adminBase + '/dealers/suggest?q=' + encodeURIComponent(q) + '&limit=600', {{ credentials: 'same-origin', headers: {{ 'Accept': 'application/json' }} }})
        .then(function (res) {{ return res.json(); }})
        .then(function (payload) {{
          render(payload.dealers || []);
          if (count && !(payload.dealers || []).length) count.textContent = selected.size + ' selected recipients · ' + (payload.total || 0) + ' matching dealers';
        }})
        .catch(function () {{ panel.hidden = false; panel.innerHTML = '<div class="search-item">Could not search dealers</div>'; }});
    }}, 120);
  }});
  panel.addEventListener('change', function (event) {{
    const box = event.target.closest('[data-id]');
    if (!box) return;
    if (box.checked) selected.set(String(box.dataset.id), {{ id: box.dataset.id, label: box.dataset.label || ('Dealer #' + box.dataset.id) }});
    else selected.delete(String(box.dataset.id));
    sync();
  }});
  selectedBox.addEventListener('click', function (event) {{
    const button = event.target.closest('[data-id]');
    if (!button) return;
    selected.delete(String(button.dataset.id));
    sync();
  }});
  document.getElementById('campaignSelectAll').addEventListener('click', function () {{
    matches.forEach(function (row) {{
      const label = row.shop_name || row.username || ('Dealer #' + row.id);
      selected.set(String(row.id), {{ id: row.id, label: label }});
    }});
    sync();
    render(matches);
  }});
  document.getElementById('campaignClearSelected').addEventListener('click', function () {{ selected.clear(); sync(); render(matches); }});
  document.getElementById('campaignViewSelected').addEventListener('click', function () {{ selectedBox.hidden = !selectedBox.hidden; }});
  document.getElementById('campaignStateChoices').addEventListener('click', function (event) {{
    const button = event.target.closest('[data-state]');
    if (!button) return;
    const value = button.dataset.state;
    if (chosenStates.has(value)) chosenStates.delete(value); else chosenStates.add(value);
    renderPlaces();
    sync();
  }});
  document.getElementById('campaignCityChoices').addEventListener('click', function (event) {{
    const button = event.target.closest('[data-city]');
    if (!button) return;
    const value = button.dataset.city;
    if (chosenCities.has(value)) chosenCities.delete(value); else chosenCities.add(value);
    renderPlaces();
    sync();
  }});
  document.getElementById('campaignStateSearch').addEventListener('input', renderPlaces);
  document.getElementById('campaignCitySearch').addEventListener('input', renderPlaces);
  fetch(adminBase + '/dealers/places', {{ credentials: 'same-origin', headers: {{ 'Accept': 'application/json' }} }})
    .then(function (res) {{ return res.json(); }})
    .then(function (payload) {{ places = payload.states || []; renderPlaces(); }})
    .catch(function () {{}});
  const stepLabels = ['Campaign type', 'Select audience', 'Write message', 'Preview', 'Send or schedule'];
  let step = 1;
  const stepLabel = document.getElementById('campaignStepLabel');
  const prev = document.getElementById('campaignPrev');
  const next = document.getElementById('campaignNext');
  function showStep() {{
    document.querySelectorAll('[data-step]').forEach(function (block) {{ block.hidden = Number(block.getAttribute('data-step')) !== step; }});
    if (stepLabel) stepLabel.innerHTML = '<b>Step ' + step + ' of 5</b> · ' + stepLabels[step - 1];
    if (prev) prev.disabled = step === 1;
    if (next) next.disabled = step === 5;
    sync();
  }}
  if (prev) prev.addEventListener('click', function () {{ if (step > 1) {{ step -= 1; showStep(); }} }});
  if (next) next.addEventListener('click', function () {{ if (step < 5) {{ step += 1; showStep(); }} }});
  showStep();
}})();
</script>
"""
    return admin_page("Create Campaign", body, "campaigns/new")


def save_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    action = _text(req.form.get("action") or "draft")
    if req.form.get("save_template"):
        save_template(
            _text(req.form.get("internal_name") or "campaign_template"),
            {
                "title": req.form.get("title"),
                "body_en": req.form.get("body_en"),
                "body_hi": req.form.get("body_hi"),
                "cta": req.form.get("cta"),
            },
        )
        return _redirect("/api/admin/campaigns/templates?notice=Template+saved")
    body = {key: req.form.get(key) for key in req.form}
    body["filters"] = req.form.getlist("filters") if hasattr(req.form, "getlist") else req.form.get("filters")
    if _text(body.get("dealer_ids")):
        body["audience"] = "selected"
    body["confirm_broadcast"] = req.form.get("confirm_broadcast") in {"1", "true", "on", "yes"}
    body["allow_replies"] = req.form.get("allow_replies") in {"1", "true", "on", "yes"}
    body["send_push"] = _text(req.form.get("delivery_method")) != "in_app"
    if action == "preview":
        result = preview(body)
        rows = "".join(f"<tr><td>{int(row.get('id') or 0)}</td><td>{_e(row.get('shop_name'))}</td><td>{_e(row.get('location'))}</td></tr>" for row in result.get("data") or [])
        page = f"""
<div class="page-head"><div><h1>Campaign preview</h1><p>{int(result.get("count") or 0)} eligible recipients</p></div></div>
{_nav("campaigns/new")}
<div class="card"><b>{_e(body.get("title"))}</b><p>{_e(body.get("body_en"))}</p><p>{_e(body.get("body_hi"))}</p>
<p>Audience: {_e(", ".join(body.get("filters") or []) or body.get("audience"))}</p>
<p>Delivery: {_e(body.get("delivery_method"))}</p>
<p>Scheduled: {_e(body.get("schedule_at") or "Send immediately after confirmation")}</p></div>
<div class="card table-card"><table class="admin-table"><thead><tr><th>ID</th><th>Dealer</th><th>City</th></tr></thead><tbody>{rows}</tbody></table></div>
"""
        return admin_page("Campaign preview", page, "campaigns/new")
    if action in {"send", "schedule", "test"} and req.form.get("confirm") not in {"1", "true", "on", "yes"}:
        return _redirect("/api/admin/campaigns/new?error=Confirm+the+campaign+before+sending")
    if action == "send":
        body["action"] = "send"
    elif action == "schedule":
        body["action"] = "schedule"
    elif action == "test":
        body["action"] = "test"
    else:
        body["action"] = "draft"

    class _Req:
        form = req.form
        files = req.files

        def get_json(self, silent=True):
            return body

    payload, status = save(_Req(), _admin(req))
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect("/api/admin/campaigns?" + key + "=" + html.escape(payload.get("message") or "Done"))


def list_page(req, status: str = "", active: str = "campaigns") -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = campaigns(status).get("data") or []
    body_rows = []
    for row in rows:
        cid = _e(row.get("id"))
        actions = f'<form method="post" action="/api/admin/campaigns/{cid}/duplicate"><button type="submit">Duplicate</button></form>'
        if _text(row.get("status")) in {"draft", "scheduled", "queued"}:
            actions += f'<form method="post" action="/api/admin/campaigns/{cid}/cancel"><button type="submit">Cancel</button></form>'
        body_rows.append(
            "<tr>"
            f"<td>{_e(row.get('internal_name') or row.get('title'))}</td>"
            f"<td>{_e(row.get('status'))}</td>"
            f"<td>{_e(row.get('audience'))}</td>"
            f"<td>{int(row.get('recipient_count') or 0)}</td>"
            f"<td>{int(row.get('sent') or 0)}</td>"
            f"<td>{int(row.get('failed') or 0)}</td>"
            f"<td>{_e(row.get('created_at'))}</td>"
            f'<td class="admin-actions">{actions}</td>'
            "</tr>"
        )
    empty = '<tr><td colspan="8"><div class="empty-state">No campaigns in this list.</div></td></tr>' if not body_rows else ""
    title = {"draft": "Drafts", "scheduled": "Scheduled", "sent": "Sent"}.get(status, "All Campaigns")
    body = f"""
<div class="page-head"><div><h1>{title}</h1><p>Campaigns reuse official messaging. Nothing is sent until an administrator confirms.</p></div>
<a class="btn" href="/api/admin/campaigns/new">Create Campaign</a></div>
{_notice(req)}
{_nav(active)}
<div class="card table-card"><table class="admin-table"><thead><tr><th>Campaign</th><th>Status</th><th>Audience</th><th>Eligible</th><th>Sent</th><th>Failed</th><th>Created</th><th></th></tr></thead><tbody>{''.join(body_rows)}{empty}</tbody></table></div>
"""
    return admin_page(title, body, active)


def templates_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    items = templates().get("data") or []
    cards = "".join(
        f'<div class="card"><b>{_e(item.get("title"))}</b><p>{_e(item.get("body_en"))}</p><p>{_e(item.get("body_hi"))}</p><small>{_e(item.get("cta") or "")}</small></div>'
        for item in items
    )
    body = f"""
<div class="page-head"><div><h1>Templates</h1><p>English and Hindi campaign templates. Edit and save from Create Campaign.</p></div></div>
{_notice(req)}
{_nav("campaigns/templates")}
{cards}
"""
    return admin_page("Templates", body, "campaigns/templates")


def analytics_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    preset = _text(req.args.get("range") if req.args else "") or "last_30"
    data = analytics(preset, _text(req.args.get("start") if req.args else ""), _text(req.args.get("end") if req.args else ""))
    totals = data.get("totals") or {}
    stats = "".join(
        f'<div class="stat-card"><b>{"Data unavailable" if totals.get(key) is None else totals.get(key)}</b><span>{label}</span></div>'
        for key, label in [
            ("eligible", "Total eligible recipients"),
            ("sent", "Messages sent"),
            ("push_accepted", "Push requests accepted by provider"),
            ("confirmed_deliveries", "Confirmed deliveries where available"),
            ("read", "In-app messages read"),
            ("opens", "Notification opens where tracked"),
            ("action_clicks", "Action button clicks where tracked"),
            ("replies", "Dealer replies"),
            ("failed", "Failed messages"),
            ("opt_outs", "Opt-outs"),
        ]
    )
    rows = "".join(
        f'<tr><td>{_e(row.get("title"))}</td><td>{int(row.get("recipient_count") or 0)}</td><td>{int(row.get("sent") or 0)}</td><td>{int(row.get("delivered") or 0)}</td><td>{int(row.get("read") or 0)}</td><td>{int(row.get("failed") or 0)}</td></tr>'
        for row in data.get("data") or []
    ) or '<tr><td colspan="6">No campaigns in this period.</td></tr>'
    body = f"""
<div class="page-head"><div><h1>Campaign Analytics</h1><p>{_e(data.get("note"))}</p></div></div>
{_nav("campaigns/analytics")}
{_range_form(req, "/api/admin/campaigns/analytics")}
<div class="stat-grid">{stats}</div>
<div class="card table-card"><table class="admin-table"><thead><tr><th>Campaign</th><th>Eligible</th><th>Sent</th><th>Confirmed deliveries</th><th>Read</th><th>Failed</th></tr></thead><tbody>{rows}</tbody></table></div>
"""
    return admin_page("Campaign Analytics", body, "campaigns/analytics")


def history_page(req) -> Response:
    return list_page(req, "sent", "campaigns/history")


def cancel_page(req, campaign_id: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = cancel_campaign(campaign_id, _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/campaigns?" + key + "=" + html.escape(payload.get("message") or "Done"))


def duplicate_page(req, campaign_id: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = duplicate(campaign_id, _admin(req))
    key = "notice" if status < 400 else "error"
    return _redirect("/api/admin/campaigns/drafts?" + key + "=" + html.escape(payload.get("message") or "Done"))
