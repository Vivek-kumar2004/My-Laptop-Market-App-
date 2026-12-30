from __future__ import annotations

import html

from flask import Response

LOGO = "https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png"

NAV_SECTIONS = [
    (
        "Overview",
        [
            ("dashboard", "Dashboard", "grid"),
            ("analytics", "Analytics", "chart"),
        ],
    ),
    (
        "Dealer management",
        [
            ("vendor_list", "All Dealers", "users"),
            ("gst", "GST Verification", "badge"),
            ("activity", "Dealer Activity", "pulse"),
            ("warnings", "Warnings and Reports", "alert"),
        ],
    ),
    (
        "Marketplace",
        [
            ("products", "Stock Management", "box"),
            ("requirements_list", "Requirements", "clipboard"),
            ("shorts", "Shorts", "play"),
        ],
    ),
    (
        "Communication",
        [
            ("official", "Official Chat", "chat"),
            ("chats", "Dealer chats", "users"),
            ("official/broadcast", "Broadcast Messages", "megaphone"),
            ("push", "Push Notifications", "bell"),
            ("official/templates", "Message Templates", "template"),
            ("official/scheduled", "Scheduled Messages", "clock"),
        ],
    ),
    (
        "Marketing & Campaigns",
        [
            ("campaigns/new", "Create Campaign", "megaphone"),
            ("campaigns", "All Campaigns", "list"),
            ("campaigns/drafts", "Drafts", "template"),
            ("campaigns/scheduled", "Scheduled", "clock"),
            ("campaigns/sent", "Sent", "chat"),
            ("campaigns/templates", "Templates", "template"),
            ("campaigns/analytics", "Campaign Analytics", "chart"),
            ("campaigns/history", "Notification History", "bell"),
        ],
    ),
    (
        "Business",
        [
            ("invoices", "Invoices", "receipt"),
            ("inquiries", "Business Inquiries", "inbox"),
        ],
    ),
    (
        "System",
        [
            ("app_update", "App Update Management", "download"),
            ("access", "Mobile Admin Access", "users"),
            ("audit", "Audit Logs", "list"),
            ("settings", "Settings", "settings"),
            ("logout", "Logout", "logout"),
        ],
    ),
]

ICONS = {
    "grid": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>',
    "chart": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 19V5"/><path d="M4 19h16"/><path d="M8 15v-4"/><path d="M12 15V8"/><path d="M16 15v-7"/></svg>',
    "users": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="3"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a3 3 0 0 1 0 5.74"/></svg>',
    "badge": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 3l2.2 4.5 5 .7-3.6 3.5.9 5-4.5-2.4L7.5 16.7l.9-5L4.8 8.2l5-.7z"/></svg>',
    "pulse": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M3 12h4l2-6 4 12 2-6h6"/></svg>',
    "alert": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 9v4"/><path d="M12 17h.01"/><path d="M10.3 4.3 2.6 18a2 2 0 0 0 1.7 3h15.4a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z"/></svg>',
    "box": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M21 8 12 3 3 8l9 5 9-5z"/><path d="M3 8v8l9 5 9-5V8"/></svg>',
    "clipboard": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="6" y="4" width="12" height="16" rx="2"/><path d="M9 4.5h6V7H9z"/></svg>',
    "play": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="4" y="4" width="16" height="16" rx="3"/><path d="M10 9.5v5l5-2.5z"/></svg>',
    "chat": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M21 12a8 8 0 0 1-8 8H7l-4 3V12a8 8 0 1 1 18 0z"/></svg>',
    "megaphone": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M3 11v2a2 2 0 0 0 2 2h1l3 5h2l-1.5-5H14l6 3V6l-6 3H5a2 2 0 0 0-2 2z"/></svg>',
    "bell": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M6 9a6 6 0 1 1 12 0c0 7 3 7 3 9H3c0-2 3-2 3-9"/><path d="M10 21a2 2 0 0 0 4 0"/></svg>',
    "template": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="4" y="4" width="16" height="16" rx="2"/><path d="M8 9h8"/><path d="M8 13h8"/><path d="M8 17h5"/></svg>',
    "clock": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="8"/><path d="M12 8v5l3 2"/></svg>',
    "receipt": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M6 3h12v18l-2-1.5L14 21l-2-1.5L10 21l-2-1.5L6 21z"/><path d="M9 8h6"/><path d="M9 12h6"/></svg>',
    "inbox": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 13h4l2 3h4l2-3h4v6H4z"/><path d="M4 13 6 5h12l2 8"/></svg>',
    "download": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 4v12"/><path d="m7 11 5 5 5-5"/><path d="M5 20h14"/></svg>',
    "list": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M8 6h13"/><path d="M8 12h13"/><path d="M8 18h13"/><path d="M3 6h.01"/><path d="M3 12h.01"/><path d="M3 18h.01"/></svg>',
    "settings": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9c.3.6.9 1 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>',
    "logout": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/></svg>',
    "search": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>',
    "menu": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 7h16"/><path d="M4 12h16"/><path d="M4 17h16"/></svg>',
}


def _icon(name: str) -> str:
    return ICONS.get(name, ICONS["grid"])


def _counts() -> dict:
    try:
        from admin_data import sidebar_counts

        return sidebar_counts()
    except Exception:
        return {}


def admin_nav(active: str = "") -> str:
    counts = _counts()
    sections = []
    for title, items in NAV_SECTIONS:
        links = []
        for href, label, icon in items:
            current = href.split("/")[0]
            is_active = active == href or (active == current and "/" not in href) or (active == "official" and href == "official")
            if href == "official/broadcast" and active == "broadcast":
                is_active = True
            if href == "official/templates" and active == "templates":
                is_active = True
            if href == "official/scheduled" and active == "scheduled":
                is_active = True
            if href == "official" and active in {"official", "inbox", "chat"}:
                is_active = True
            badge = ""
            if href == "official" and int(counts.get("unread_support") or 0) > 0:
                badge = f'<span class="nav-badge">{int(counts.get("unread_support") or 0)}</span>'
            elif href == "gst" and int(counts.get("pending_gst") or 0) > 0:
                badge = f'<span class="nav-badge">{int(counts.get("pending_gst") or 0)}</span>'
            elif href == "inquiries" and int(counts.get("new_inquiries") or 0) > 0:
                badge = f'<span class="nav-badge">{int(counts.get("new_inquiries") or 0)}</span>'
            elif href == "warnings" and int(counts.get("open_warnings") or 0) > 0:
                badge = f'<span class="nav-badge">{int(counts.get("open_warnings") or 0)}</span>'
            cls = "nav-link active" if is_active else "nav-link"
            links.append(
                f'<a class="{cls}" href="/api/admin/{href}" title="{html.escape(label)}">'
                f'<span class="nav-ico">{_icon(icon)}</span>'
                f'<span class="nav-label">{html.escape(label)}</span>{badge}</a>'
            )
        sections.append(
            f'<div class="nav-section"><div class="nav-heading">{html.escape(title)}</div>{"".join(links)}</div>'
        )
    return (
        '<div class="admin-app" id="adminApp">'
        '<aside class="admin-side" id="adminSide">'
        '<div class="side-brand">'
        f'<img src="{LOGO}" alt="My Laptop Market">'
        '<div><strong>My Laptop Market</strong><span>Admin console</span></div>'
        "</div>"
        f'<nav class="side-nav">{"".join(sections)}</nav>'
        '<button class="side-collapse" type="button" id="collapseSide" aria-label="Collapse sidebar">Collapse</button>'
        "</aside>"
        '<div class="admin-stage">'
        '<header class="admin-top">'
        '<button class="icon-btn mobile-only" type="button" id="openSide" aria-label="Open menu">'
        f'{_icon("menu")}</button>'
        '<div class="global-search" id="globalSearch">'
        f'<span class="search-ico">{_icon("search")}</span>'
        '<input id="globalSearchInput" type="search" placeholder="Search dealers, listings, invoices, GSTIN…" autocomplete="off" aria-label="Global search">'
        '<div class="search-panel" id="searchPanel" hidden></div>'
        "</div>"
        '<div class="top-meta"><span class="live-dot"></span> Live admin</div>'
        "</header>"
        '<main class="admin-main">'
    )


def admin_nav_end() -> str:
    return (
        "</main></div></div>"
        '<div class="toast-stack" id="toastStack"></div>'
        '<div class="modal-root" id="modalRoot" hidden>'
        '<div class="modal-card" role="dialog" aria-modal="true">'
        '<h3 id="modalTitle">Confirm</h3>'
        '<p id="modalBody"></p>'
        '<div class="modal-actions">'
        '<button type="button" class="btn ghost" id="modalCancel">Cancel</button>'
        '<button type="button" class="btn" id="modalOk">Confirm</button>'
        "</div></div></div>"
        + ADMIN_SCRIPT
    )


ADMIN_CSS = """
:root {
  --navy:#0b1b33; --navy-2:#122544; --blue:#0767D8; --blue-soft:#e8f1fc;
  --bg:#f4f6f9; --card:#fff; --ink:#122033; --muted:#5b6b80; --line:#e4e9f0;
  --ok:#0f7b4c; --ok-bg:#e8f7ef; --err:#b42318; --err-bg:#fdecea; --warn:#9a6700; --warn-bg:#fff6db;
  --shadow:0 8px 24px rgba(15,35,70,.06); --radius:14px;
}
* { box-sizing:border-box; }
html,body { margin:0; min-height:100%; }
body.admin-body {
  font-family: Inter, "Segoe UI", sans-serif;
  background:var(--bg); color:var(--ink); font-size:15px; line-height:1.45;
}
.admin-app { display:flex; min-height:100vh; }
.admin-side {
  width:268px; flex:0 0 268px; background:linear-gradient(180deg,var(--navy),#081426);
  color:#d7e3f4; display:flex; flex-direction:column; position:sticky; top:0; height:100vh;
  transition:width .2s ease, flex-basis .2s ease;
}
.admin-app.collapsed .admin-side { width:84px; flex-basis:84px; }
.admin-app.collapsed .nav-label, .admin-app.collapsed .nav-heading, .admin-app.collapsed .side-brand span,
.admin-app.collapsed .side-brand strong, .admin-app.collapsed .side-collapse { display:none; }
.side-brand { display:flex; gap:12px; align-items:center; padding:20px 18px 12px; }
.side-brand img { width:36px; height:36px; border-radius:10px; background:#fff; object-fit:contain; }
.side-brand strong { display:block; color:#fff; font-size:14px; }
.side-brand span { color:#8ea0b8; font-size:12px; }
.side-nav { overflow:auto; padding:8px 10px 16px; flex:1; }
.nav-section { margin-bottom:14px; }
.nav-heading { color:#7f93ad; font-size:11px; letter-spacing:.08em; text-transform:uppercase; padding:8px 10px 6px; }
.nav-link {
  display:flex; align-items:center; gap:10px; color:#d5e2f2; text-decoration:none;
  padding:9px 10px; border-radius:10px; margin:2px 0; position:relative;
}
.nav-link:hover { background:rgba(255,255,255,.06); color:#fff; }
.nav-link.active { background:var(--blue); color:#fff; }
.nav-ico, .nav-ico svg { width:18px; height:18px; display:block; flex:0 0 18px; }
.nav-label { flex:1; font-size:14px; }
.nav-badge {
  min-width:20px; height:20px; border-radius:999px; background:#ef4444; color:#fff;
  font-size:11px; font-weight:700; display:inline-flex; align-items:center; justify-content:center; padding:0 6px;
}
.side-collapse {
  margin:10px; border:0; background:rgba(255,255,255,.06); color:#d5e2f2; border-radius:10px; padding:10px; cursor:pointer;
}
.admin-stage { flex:1; min-width:0; display:flex; flex-direction:column; }
.admin-top {
  position:sticky; top:0; z-index:20; display:flex; gap:12px; align-items:center;
  padding:14px 22px; background:rgba(244,246,249,.92); backdrop-filter:blur(10px); border-bottom:1px solid var(--line);
}
.global-search { position:relative; flex:1; max-width:720px; }
.global-search input {
  width:100%; border:1px solid var(--line); background:#fff; border-radius:12px; padding:12px 14px 12px 42px;
  font:inherit; outline:none;
}
.global-search input:focus { border-color:var(--blue); box-shadow:0 0 0 3px rgba(7,103,216,.12); }
.search-ico { position:absolute; left:14px; top:12px; width:18px; height:18px; color:var(--muted); }
.search-ico svg { width:18px; height:18px; }
.search-panel {
  position:absolute; left:0; right:0; top:calc(100% + 8px); background:#fff; border:1px solid var(--line);
  border-radius:14px; box-shadow:var(--shadow); max-height:70vh; overflow:auto; z-index:30;
}
.search-group { padding:10px 12px 4px; color:var(--muted); font-size:12px; text-transform:uppercase; letter-spacing:.06em; }
.search-item {
  display:flex; gap:12px; align-items:center; padding:10px 12px; text-decoration:none; color:inherit; cursor:pointer;
}
.search-item:hover, .search-item.active { background:var(--blue-soft); }
.search-item img, .avatar {
  width:40px; height:40px; border-radius:50%; object-fit:cover; background:var(--blue-soft); flex:0 0 40px;
}
.search-meta { flex:1; min-width:0; }
.search-meta strong { display:block; }
.search-meta span { color:var(--muted); font-size:13px; }
.top-meta { color:var(--muted); font-size:13px; display:flex; align-items:center; gap:8px; }
.live-dot { width:8px; height:8px; border-radius:50%; background:#22c55e; display:inline-block; }
.admin-main { padding:22px; }
.page-head { display:flex; justify-content:space-between; gap:16px; align-items:flex-start; margin-bottom:18px; }
.page-head h1, .admin-main h1, .admin-main h2 { margin:0 0 6px; font-size:26px; letter-spacing:-.02em; }
.page-head p, .muted { color:var(--muted); }
.card, .panel {
  background:var(--card); border:1px solid var(--line); border-radius:var(--radius); box-shadow:var(--shadow); padding:18px;
}
.stats, .stat-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(180px,1fr)); gap:14px; margin:0 0 18px; }
.stat, .stat-card {
  display:block; background:#fff; border:1px solid var(--line); border-radius:var(--radius); padding:16px;
  text-decoration:none; color:inherit; box-shadow:var(--shadow); transition:transform .15s ease, border-color .15s ease;
}
.stat:hover, .stat-card:hover { transform:translateY(-1px); border-color:#c9d7ea; }
.stat b, .stat-card b { display:block; font-size:28px; letter-spacing:-.03em; margin-bottom:4px; }
.stat span, .stat-card span { color:var(--muted); font-size:13px; }
.toolbar, .filters { display:flex; flex-wrap:wrap; gap:10px; align-items:center; margin:0 0 14px; }
.toolbar input, .toolbar select, .filters input, .filters select { width:auto; min-width:160px; flex:1 1 160px; }
.page-head .btn { white-space:nowrap; }
.btn, button.btn, a.btn, .admin-main button, .admin-main a.btn, .admin-main input[type=submit] {
  display:inline-flex; align-items:center; justify-content:center; gap:6px; width:auto; margin:0;
  background:var(--blue); color:#fff; border:0; border-radius:10px; padding:9px 14px; font:inherit;
  text-decoration:none; cursor:pointer; transition:filter .15s ease, transform .15s ease;
}
.btn:hover, .admin-main button:hover { filter:brightness(.96); }
.btn.ghost, a.btn.ghost { background:#fff; color:var(--ink); border:1px solid var(--line); }
.btn.danger, a.btn.danger, button.danger { background:#fff !important; color:var(--err) !important; border:1px solid #f0c2be !important; }
.btn.ok { background:var(--ok); }
.admin-main input, .admin-main select, .admin-main textarea {
  width:100%; max-width:100%; border:1px solid var(--line); border-radius:10px; padding:10px 12px; font:inherit; background:#fff;
}
.admin-main label { display:block; margin:10px 0 6px; font-weight:600; font-size:13px; }
.admin-main form.inline, .admin-actions form, td form { display:inline; }
.admin-actions { display:flex; flex-wrap:wrap; gap:6px; align-items:center; }
.admin-actions a, .admin-actions button, table a.act, table button {
  display:inline-flex; width:auto; margin:0; padding:7px 10px; border-radius:8px; font-size:13px;
}
table, table.admin-table, table.vendors { width:100%; border-collapse:separate; border-spacing:0; background:#fff; }
table th, table td, table.admin-table th, table.admin-table td, table.vendors th, table.vendors td {
  border-bottom:1px solid var(--line); padding:12px 10px; text-align:left; vertical-align:middle; font-size:14px;
}
table th { color:var(--muted); font-size:12px; text-transform:uppercase; letter-spacing:.04em; background:#f8fafc; }
.table-card { overflow:auto; padding:0; max-width:100%; }
.table-card table { min-width:1100px; }
.gst-table-wrap { overflow-x:auto; max-width:100%; }
.gst-table { min-width:1480px; table-layout:auto; }
.gst-table th, .gst-table td { vertical-align:top; }
.gst-table .gst-actions, .gst-table th:last-child, .gst-table td:last-child {
  white-space:nowrap; min-width:280px; width:1%;
}
.gst-actions { display:flex; flex-wrap:nowrap; gap:6px; align-items:center; justify-content:flex-end; }
.gst-actions form { display:inline-flex; margin:0; }
.gst-actions .btn, .gst-actions a.btn { flex:0 0 auto; white-space:nowrap; }
.gst-head { align-items:center; }
.gst-head-actions { flex:0 0 auto; }
.badge { display:inline-flex; align-items:center; padding:3px 8px; border-radius:999px; background:#eef2f7; font-size:12px; font-weight:600; }
.badge.ok { background:var(--ok-bg); color:var(--ok); }
.badge.warn { background:var(--warn-bg); color:var(--warn); }
.badge.err { background:var(--err-bg); color:var(--err); }
.badge.blue { background:var(--blue-soft); color:var(--blue); }
.ok, .error, .warn, .notice {
  border-radius:12px; padding:12px 14px; margin:0 0 14px;
}
.ok, .notice { background:var(--ok-bg); color:var(--ok); }
.error { background:var(--err-bg); color:var(--err); }
.warn { background:var(--warn-bg); color:var(--warn); }
.empty-state { text-align:center; padding:48px 20px; color:var(--muted); }
.skeleton { background:linear-gradient(90deg,#eef2f7,#f8fafc,#eef2f7); background-size:200% 100%; animation:shine 1.2s infinite; border-radius:10px; height:16px; }
@keyframes shine { 0%{background-position:100% 0} 100%{background-position:-100% 0} }
.dealer-cell { display:flex; gap:10px; align-items:center; }
.dealer-cell img, .logo-sm { width:36px; height:36px; border-radius:10px; object-fit:cover; background:var(--blue-soft); }
.chart-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(320px,1fr)); gap:14px; }
.chart-card h3 { margin:0 0 12px; font-size:16px; }
.bars { display:flex; align-items:flex-end; gap:6px; height:140px; }
.bars span { flex:1; background:linear-gradient(180deg,#3b8aef,var(--blue)); border-radius:6px 6px 2px 2px; min-height:4px; }
.tabs { display:flex; gap:6px; flex-wrap:wrap; margin:0 0 14px; }
.tabs a, .tabs button {
  background:#fff; color:var(--ink); border:1px solid var(--line); border-radius:999px; padding:8px 12px; text-decoration:none;
}
.tabs a.active, .tabs button.active { background:var(--blue); color:#fff; border-color:var(--blue); }
.profile-hero { display:grid; grid-template-columns:1fr; gap:0; overflow:hidden; padding:0; }
.profile-cover { height:140px; background:#d6e6fb center/cover no-repeat; }
.profile-body { display:flex; gap:16px; padding:18px; align-items:flex-start; }
.profile-body img.logo { width:72px; height:72px; border-radius:18px; object-fit:cover; background:var(--blue-soft); }
.quick-actions { display:flex; flex-wrap:wrap; gap:8px; margin:14px 0; }
.dealer-picker { position:relative; margin:12px 0; }
.dealer-suggest { position:absolute; left:0; right:0; top:72px; background:#fff; border:1px solid var(--line); border-radius:14px; box-shadow:var(--shadow); max-height:280px; overflow:auto; z-index:20; }
.dealer-selected { display:flex; flex-wrap:wrap; gap:8px; margin-top:10px; }
.dealer-edit-grid { display:grid; grid-template-columns:minmax(240px,320px) minmax(0,1fr); gap:16px; align-items:start; }
.field-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(220px,1fr)); gap:8px 14px; }
.info-list p { margin:0 0 8px; }
.more-actions { display:grid; gap:8px; }
@media (max-width:860px) { .dealer-edit-grid { grid-template-columns:1fr; } }
.chat-shell { display:grid; grid-template-columns:320px minmax(0,1fr) 300px; gap:0; height:calc(100vh - 168px); min-height:480px; background:#fff; border:1px solid var(--line); border-radius:16px; overflow:hidden; }
.chat-shell .composer { position:sticky; bottom:0; }
.chat-shell.no-right { grid-template-columns:320px minmax(0,1fr); }
.chat-list, .chat-side { background:#fbfcfe; border-right:1px solid var(--line); display:flex; flex-direction:column; min-width:0; }
.chat-side { border-right:0; border-left:1px solid var(--line); }
.chat-list-head, .chat-head, .chat-side-head { padding:14px; border-bottom:1px solid var(--line); }
.chat-rows { overflow:auto; flex:1; }
.chat-row { display:flex; gap:10px; padding:12px 14px; text-decoration:none; color:inherit; border-bottom:1px solid #eef2f7; }
.chat-row:hover, .chat-row.active { background:var(--blue-soft); }
.chat-row img, .chat-avatar { width:42px; height:42px; border-radius:50%; object-fit:cover; background:#e8f1fc; }
.official-identity { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
.blue-tick { display:inline-flex; align-items:center; justify-content:center; width:16px; height:16px; border-radius:50%; background:#1d9bf0; color:#fff; font-size:11px; font-weight:700; line-height:1; }
.bubble.pending { opacity:.7; }
.bubble.failed { outline:2px solid #b42318; }
.chat-main { display:flex; flex-direction:column; min-width:0; background:#f7f9fc; }
.chat-history { flex:1; overflow:auto; padding:18px; display:flex; flex-direction:column; gap:10px; }
.bubble { max-width:72%; padding:10px 12px; border-radius:14px; background:#fff; box-shadow:0 1px 2px rgba(15,35,70,.06); }
.bubble.mine { margin-left:auto; background:#d9ebff; }
.bubble small { display:block; color:var(--muted); margin-top:6px; font-size:12px; }
.composer { display:flex; gap:8px; padding:12px; background:#fff; border-top:1px solid var(--line); align-items:flex-end; }
.composer textarea { min-height:48px; resize:none; }
.wizard-steps { display:flex; gap:8px; flex-wrap:wrap; margin-bottom:16px; }
.wizard-steps span { padding:8px 12px; border-radius:999px; background:#fff; border:1px solid var(--line); color:var(--muted); }
.wizard-steps span.active { background:var(--blue); color:#fff; border-color:var(--blue); }
.wizard-pane[hidden] { display:none !important; }
.phone-preview { width:280px; border:10px solid #122033; border-radius:28px; background:#efeae2; min-height:420px; padding:16px; }
.toast-stack { position:fixed; right:18px; bottom:18px; display:flex; flex-direction:column; gap:8px; z-index:50; }
.toast { background:#122033; color:#fff; padding:12px 14px; border-radius:12px; box-shadow:var(--shadow); }
.toast.err { background:#b42318; }
.modal-root { position:fixed; inset:0; background:rgba(11,27,51,.45); display:flex; align-items:center; justify-content:center; z-index:60; }
.modal-root[hidden], .search-panel[hidden] { display:none !important; }
.modal-card { background:#fff; border-radius:16px; padding:20px; width:min(440px,92vw); }
.modal-actions { display:flex; justify-content:end; gap:8px; margin-top:16px; }
.icon-btn { width:42px; height:42px; border:1px solid var(--line); background:#fff; border-radius:12px; display:inline-flex; align-items:center; justify-content:center; }
.icon-btn svg { width:18px; height:18px; }
.mobile-only { display:none; }
.login-wrap { min-height:100vh; display:flex; align-items:center; justify-content:center; background:linear-gradient(180deg,#eef4fb,#f4f6f9); }
.login-card { width:min(420px,92vw); background:#fff; border-radius:18px; padding:28px; box-shadow:var(--shadow); }
.login-card img { width:48px; height:48px; }
.login-card input, .login-card button { width:100%; margin:8px 0; padding:12px; border-radius:10px; border:1px solid var(--line); font:inherit; }
.login-card button { background:var(--blue); color:#fff; border:0; cursor:pointer; }
@media (max-width:1100px) {
  .chat-shell { grid-template-columns:280px minmax(0,1fr); }
  .chat-side { display:none; }
  .chat-shell.show-side { grid-template-columns:1fr; }
  .chat-shell.show-side .chat-list, .chat-shell.show-side .chat-main { display:none; }
  .chat-shell.show-side .chat-side { display:flex; }
}
@media (max-width:860px) {
  .mobile-only { display:inline-flex; }
  .admin-side { position:fixed; z-index:40; transform:translateX(-105%); transition:transform .2s ease; }
  .admin-app.side-open .admin-side { transform:none; }
  .admin-main, .admin-top { padding-left:14px; padding-right:14px; }
  .chat-shell { grid-template-columns:1fr; }
  .chat-shell .chat-main, .chat-shell .chat-side { display:none; }
  .chat-shell.thread-open .chat-list { display:none; }
  .chat-shell.thread-open .chat-main { display:flex; }
  .page-head { flex-direction:column; }
}
"""

ADMIN_SCRIPT = """
<script>
(function(){
  const app = document.getElementById('adminApp');
  const side = document.getElementById('adminSide');
  const collapse = document.getElementById('collapseSide');
  const openSide = document.getElementById('openSide');
  if (localStorage.getItem('mlmAdminCollapsed') === '1') app && app.classList.add('collapsed');
  collapse && collapse.addEventListener('click', function(){
    app.classList.toggle('collapsed');
    localStorage.setItem('mlmAdminCollapsed', app.classList.contains('collapsed') ? '1' : '0');
  });
  openSide && openSide.addEventListener('click', function(){ app.classList.toggle('side-open'); });

  const input = document.getElementById('globalSearchInput');
  const panel = document.getElementById('searchPanel');
  let timer = null, items = [], active = -1;
  function closePanel(){ if(panel){ panel.hidden = true; panel.innerHTML=''; items=[]; active=-1; } }
  function render(data){
    if(!panel) return;
    const groups = data.groups || [];
    if(!groups.length){ panel.innerHTML = '<div class="empty-state">No matches</div>'; panel.hidden=false; return; }
    let html = '';
    items = [];
    groups.forEach(function(group){
      html += '<div class="search-group">'+group.label+'</div>';
      (group.items||[]).forEach(function(item){
        const idx = items.length; items.push(item);
        const logo = item.logo ? '<img src="'+item.logo+'" alt="">' : '<span class="avatar"></span>';
        const action = item.message_url ? '<a class="btn ghost" href="'+item.message_url+'">Quick Message</a>' : '';
        html += '<div class="search-item" data-idx="'+idx+'"><a href="'+item.url+'" style="display:flex;gap:12px;align-items:center;flex:1;text-decoration:none;color:inherit">'+
          logo+'<div class="search-meta"><strong>'+item.title+'</strong><span>'+item.subtitle+'</span></div></a>'+action+'</div>';
      });
    });
    panel.innerHTML = html; panel.hidden = false;
  }
  function highlight(){
    panel.querySelectorAll('.search-item').forEach(function(el,i){ el.classList.toggle('active', i===active); });
  }
  input && input.addEventListener('input', function(){
    clearTimeout(timer);
    const q = input.value.trim();
    if(q.length < 2){ closePanel(); return; }
    timer = setTimeout(function(){
      const adminBase = location.pathname.indexOf('/api/admin') === 0 ? '/api/admin' : '/admin';
      fetch(adminBase+'/search?q='+encodeURIComponent(q), {credentials:'same-origin'})
        .then(function(r){ return r.json(); }).then(render).catch(function(){ closePanel(); });
    }, 220);
  });
  input && input.addEventListener('keydown', function(e){
    if(panel.hidden) return;
    if(e.key==='ArrowDown'){ e.preventDefault(); active=Math.min(items.length-1, active+1); highlight(); }
    if(e.key==='ArrowUp'){ e.preventDefault(); active=Math.max(0, active-1); highlight(); }
    if(e.key==='Enter' && items[active]){ e.preventDefault(); location.href = items[active].url; }
    if(e.key==='Escape') closePanel();
  });
  document.addEventListener('click', function(e){
    if(!e.target.closest('#globalSearch')) closePanel();
  });

  window.mlmToast = function(text, kind){
    const stack = document.getElementById('toastStack');
    if(!stack) return;
    const el = document.createElement('div');
    el.className = 'toast'+(kind==='err'?' err':'');
    el.textContent = text;
    stack.appendChild(el);
    setTimeout(function(){ el.remove(); }, 3200);
  };
  window.mlmConfirm = function(title, body){
    return new Promise(function(resolve){
      const root = document.getElementById('modalRoot');
      document.getElementById('modalTitle').textContent = title;
      document.getElementById('modalBody').textContent = body;
      root.hidden = false;
      const ok = document.getElementById('modalOk');
      const cancel = document.getElementById('modalCancel');
      function done(value){ root.hidden = true; ok.onclick=null; cancel.onclick=null; resolve(value); }
      ok.onclick = function(){ done(true); };
      cancel.onclick = function(){ done(false); };
    });
  };
  document.querySelectorAll('[data-confirm]').forEach(function(el){
    el.addEventListener('click', function(e){
      if(el.dataset.confirmed === '1') return;
      e.preventDefault();
      mlmConfirm(el.dataset.confirmTitle || 'Please confirm', el.dataset.confirm).then(function(ok){
        if(!ok) return;
        el.dataset.confirmed = '1';
        if(el.tagName === 'A') location.href = el.href;
        else if(el.form) el.form.submit();
        else el.click();
      });
    });
  });
  const notice = document.querySelector('.notice, .admin-main > .error');
  if(notice && notice.textContent.trim()) mlmToast(notice.textContent.trim(), notice.classList.contains('error')?'err':'ok');
})();
</script>
"""


def admin_document(title: str, body: str, status: int = 200) -> Response:
    document = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)} · My Laptop Market Admin</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
<style>{ADMIN_CSS}</style>
</head>
<body class="admin-body">{body}</body>
</html>"""
    return Response(document, status=status, mimetype="text/html")


def admin_page(title: str, body: str, active: str = "", status: int = 200) -> Response:
    return admin_document(title, admin_nav(active) + body + admin_nav_end(), status)


def login_document(body: str, status: int = 200) -> Response:
    wrapped = f'<div class="login-wrap"><div class="login-card"><img src="{LOGO}" alt=""><h1>Admin sign in</h1>{body}</div></div>'
    return admin_document("Admin Login", wrapped, status)
