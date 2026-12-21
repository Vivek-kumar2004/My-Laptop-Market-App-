from __future__ import annotations

import html


NAV = [
    ("dashboard", "Dashboard"),
    ("vendor_list", "Vendors"),
    ("products", "Dealer posts"),
    ("requirements_list", "Requirements"),
    ("shorts", "Shorts"),
    ("official", "Official Messages"),
    ("chats", "Vendor chats"),
    ("invoices", "Invoices"),
    ("inquiries", "Business inquiries"),
    ("app_update", "App Update"),
    ("logout", "Logout"),
]


def admin_nav(active: str = "") -> str:
    links = []
    for href, label in NAV:
        cls = "nav-link active" if href == active else "nav-link"
        links.append(f'<a class="{cls}" href="/api/admin/{href}">{html.escape(label)}</a>')
    return (
        "<style>"
        ".admin-shell{display:flex;gap:18px;align-items:flex-start}"
        ".admin-side{width:210px;flex:0 0 210px;background:#0f172a;color:#fff;border-radius:10px;padding:12px}"
        ".admin-side a{display:block;color:#fff;text-decoration:none;padding:8px 10px;border-radius:6px;margin:2px 0;width:auto}"
        ".admin-side a.active,.admin-side a:hover{background:#0767D8}"
        ".admin-main{flex:1;min-width:0}"
        ".admin-actions form{display:inline}"
        ".admin-actions a,.admin-actions button{display:inline-block;width:auto;margin:4px 4px 0 0;padding:6px 10px}"
        "table.admin-table{width:100%;border-collapse:collapse}"
        "table.admin-table th,table.admin-table td{border-bottom:1px solid #ddd;padding:8px;text-align:left;vertical-align:top}"
        ".muted{color:#64748b}"
        ".badge{display:inline-block;padding:2px 8px;border-radius:999px;background:#e2e8f0;font-size:12px}"
        "@media(max-width:800px){.admin-shell{display:block}.admin-side{width:auto;margin-bottom:16px}}"
        "</style>"
        '<div class="admin-shell"><nav class="admin-side">'
        + "".join(links)
        + '</nav><div class="admin-main">'
    )


def admin_nav_end() -> str:
    return "</div></div>"
