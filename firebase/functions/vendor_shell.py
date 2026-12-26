"""Post-login dealer shell. Matches the app palette without changing routes or forms."""

from __future__ import annotations

import html

VENDOR = "/api/vendor"

CSS = """
:root {
  --page: #F5F8FC;
  --surface: #FFFFFF;
  --ink: #172033;
  --muted: #4E5D6C;
  --line: #E0E6E9;
  --blue: #0767D8;
  --blue-deep: #17499C;
  --blue-soft: #EDF3FF;
  --green: #0F8A4B;
  --green-bg: #E8F6EE;
  --amber: #9A5B00;
  --amber-bg: #FFF4E5;
  --danger: #B42318;
  --danger-bg: #FFF1F0;
  --shadow: 0 1px 2px rgba(23, 32, 51, 0.06);
  color-scheme: light;
}
* { box-sizing: border-box; }
html, body { margin: 0; min-height: 100%; }
body.dealer {
  font-family: ui-sans-serif, system-ui, -apple-system, "Segoe UI", sans-serif;
  background: var(--page);
  color: var(--ink);
  font-size: 15px;
  line-height: 1.45;
  -webkit-font-smoothing: antialiased;
}
body.dealer ::selection { background: #D6E6FA; color: var(--ink); }
img { max-width: 100%; height: auto; }
a { color: var(--blue); text-decoration: none; }
a:hover { text-decoration: underline; text-underline-offset: 3px; }
button, input, select, textarea { font: inherit; color: inherit; }
:focus-visible { outline: 2px solid var(--blue); outline-offset: 2px; }
.skip {
  position: absolute; left: 12px; top: -40px; background: var(--surface); color: var(--ink);
  padding: 8px 12px; border-radius: 8px; z-index: 90;
}
.skip:focus { top: 8px; }
.shell { min-height: 100dvh; }
.scrim { display: none; }
.side {
  background: var(--surface);
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px 12px 24px;
}
.side-brand { display: flex; align-items: center; gap: 10px; min-height: 44px; padding: 0 8px 8px; text-decoration: none; color: inherit; }
.side-brand:hover { text-decoration: none; }
.mark {
  width: 36px; height: 36px; border-radius: 10px; object-fit: cover; background: var(--blue-soft); flex: none;
}
.side-brand strong, .side-brand span { display: block; }
.side-brand strong { font-size: 14px; font-weight: 650; }
.side-brand span { color: var(--muted); font-size: 12px; max-width: 150px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.side nav { display: flex; flex-direction: column; gap: 2px; }
.side a.nav {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  min-height: 40px; padding: 0 10px; border-radius: 10px; color: var(--ink); text-decoration: none; font-weight: 500;
}
.side a.nav svg { width: 18px; height: 18px; flex: none; stroke: currentColor; fill: none; stroke-width: 1.7; }
.side a.nav .nav-main { display: flex; align-items: center; gap: 10px; min-width: 0; }
.side a.nav[aria-current="page"] { background: var(--blue-soft); color: var(--blue); font-weight: 650; }
.side a.nav:hover { background: var(--page); text-decoration: none; }
.side a.nav.danger { color: var(--danger); margin-top: 8px; }
.count {
  min-width: 18px; height: 18px; padding: 0 5px; border-radius: 9px; background: var(--blue-soft);
  color: var(--blue); font-size: 11px; font-weight: 650; line-height: 18px; text-align: center;
  font-variant-numeric: tabular-nums;
}
.work { min-width: 0; display: flex; flex-direction: column; min-height: 100dvh; }
.top {
  display: flex; align-items: center; gap: 8px; min-height: 56px; padding: 8px 12px;
  background: var(--surface); border-bottom: 1px solid var(--line);
  position: sticky; top: 0; z-index: 20;
}
.icon-btn {
  width: 44px; height: 44px; border: 0; border-radius: 22px; background: transparent;
  display: grid; place-items: center; color: var(--ink); position: relative; flex: none; cursor: pointer;
}
.icon-btn svg { width: 20px; height: 20px; stroke: currentColor; fill: none; stroke-width: 1.7; }
.icon-btn .count { position: absolute; top: 4px; right: 2px; }
.top-search { flex: 1; display: none; align-items: center; gap: 8px; height: 40px; padding: 0 14px; border-radius: 20px; background: #E8EDF2; color: var(--muted); }
.top-search svg { width: 18px; height: 18px; flex: none; stroke: currentColor; fill: none; stroke-width: 1.7; }
.top-search input { flex: 1; min-width: 0; border: 0; background: transparent; height: 36px; }
.top-search input::placeholder { color: var(--muted); }
.who { display: none; align-items: center; gap: 8px; font-weight: 600; font-size: 14px; color: inherit; text-decoration: none; max-width: 180px; }
.who:hover { text-decoration: none; }
.who span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.content { padding: 16px 16px 28px; width: 100%; max-width: 1120px; }
body[data-screen="messages"] .content { max-width: none; padding-bottom: 12px; }
.content h1, .content h2, .content h3 { font-weight: 650; letter-spacing: 0; line-height: 1.2; }
.content h1 { font-size: 26px; margin: 0 0 12px; }
.content h2 { font-size: 20px; margin: 0 0 8px; }
.content h3 { font-size: 18px; margin: 0 0 8px; }
.tabbar {
  position: sticky; bottom: 0; z-index: 25; display: grid; grid-template-columns: repeat(5, minmax(0, 1fr));
  background: var(--surface); border-top: 1px solid var(--line);
  padding: 4px 4px calc(6px + env(safe-area-inset-bottom));
}
.tabbar a {
  min-height: 52px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px;
  color: var(--muted); text-decoration: none; font-size: 11px; font-weight: 500; border-radius: 10px;
}
.tabbar a svg { width: 20px; height: 20px; stroke: currentColor; fill: none; stroke-width: 1.7; }
.tabbar a[aria-current="page"] { color: var(--blue); font-weight: 650; background: var(--blue-soft); }
.tabbar a:hover { text-decoration: none; }
.page-search, .search {
  display: flex; align-items: center; gap: 8px; height: 44px; padding: 0 14px; border-radius: 22px; background: #E8EDF2;
}
.page-search input, .search input, .form-control, select.form-control, textarea.form-control {
  width: 100%; border: 1px solid var(--line); background: var(--surface); border-radius: 12px;
  min-height: 44px; padding: 8px 12px;
}
.page-search input, .search input { border: 0; background: transparent; min-height: 0; padding: 0; height: 36px; }
textarea.form-control { min-height: 96px; resize: vertical; }
.form-group { margin: 0 0 14px; }
label { display: block; font-weight: 600; font-size: 14px; margin-bottom: 6px; }
small, .text-muted, .small { color: var(--muted); }
.btn {
  display: inline-flex; align-items: center; justify-content: center; gap: 6px;
  min-height: 40px; padding: 0 14px; border-radius: 20px; border: 1px solid transparent;
  background: var(--blue); color: #fff; font-weight: 600; text-decoration: none; cursor: pointer;
}
.btn:hover { text-decoration: none; filter: brightness(0.96); }
.btn-sm { min-height: 32px; padding: 0 10px; font-size: 13px; border-radius: 16px; }
.btn-block { display: flex; width: 100%; }
.btn-secondary, .btn-outline-secondary { background: var(--surface); color: var(--ink); border-color: var(--line); }
.btn-outline-primary, .btn-outline-dark, .btn-outline-info { background: var(--blue-soft); color: var(--blue); border-color: transparent; }
.btn-success { background: var(--green); }
.btn-danger, .btn-outline-danger { background: var(--danger-bg); color: var(--danger); border-color: transparent; }
.btn-warning { background: var(--amber-bg); color: var(--amber); }
.btn-info { background: var(--blue); color: #fff; }
.btn-primary { background: var(--blue); color: #fff; }
.card {
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px; box-shadow: var(--shadow); margin-bottom: 12px;
}
.card-header, .card-footer, .card-body { padding: 14px 16px; }
.card-header { border-bottom: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.card-header h3, .card-title { margin: 0; font-size: 15px; }
.card-footer { border-top: 1px solid var(--line); }
.card-outline, .card-primary, .card-warning, .card-success, .card-secondary { border-color: var(--line); }
.alert { border-radius: 12px; padding: 12px 14px; margin: 0 0 12px; border: 1px solid var(--line); }
.alert-success { background: var(--green-bg); color: #146C3A; border-color: transparent; }
.alert-danger { background: var(--danger-bg); color: var(--danger); border-color: transparent; }
.alert-warning, .note-warn { background: var(--amber-bg); color: #7A4A00; border-color: transparent; }
.alert-primary { background: var(--blue-soft); color: var(--blue-deep); border-color: transparent; }
.alert .close, .modal .close { border: 0; background: transparent; font-size: 20px; line-height: 1; cursor: pointer; color: inherit; }
.badge { display: inline-flex; align-items: center; border-radius: 999px; padding: 2px 8px; font-size: 12px; font-weight: 650; }
.badge-success { background: var(--green-bg); color: var(--green); }
.badge-danger { background: var(--danger-bg); color: var(--danger); }
.badge-warning { background: var(--amber-bg); color: var(--amber); }
.badge-info, .badge-primary, .badge-light, .badge-secondary { background: var(--blue-soft); color: var(--blue-deep); }
.table-scroll { width: 100%; overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-variant-numeric: tabular-nums; }
th, td { text-align: left; padding: 10px 12px; border-bottom: 1px solid var(--line); vertical-align: top; }
th { font-size: 12px; font-weight: 650; color: var(--muted); }
.list-group { list-style: none; margin: 0; padding: 0; }
.list-group-item { padding: 12px 0; border-bottom: 1px solid var(--line); }
.row { display: flex; flex-wrap: wrap; margin-left: -8px; margin-right: -8px; }
.row > [class*="col"] { width: 100%; padding-left: 8px; padding-right: 8px; max-width: 100%; }
.row > .col-6 { width: 50%; }
.d-flex { display: flex; }
.d-inline { display: inline; }
.d-inline-flex { display: inline-flex; }
.d-block { display: block; }
.flex-wrap { flex-wrap: wrap; }
.flex-column { flex-direction: column; }
.align-items-center { align-items: center; }
.align-items-start { align-items: flex-start; }
.justify-content-between { justify-content: space-between; }
.text-center { text-align: center; }
.text-right { text-align: right; }
.text-danger { color: var(--danger); }
.text-success { color: var(--green); }
.text-primary { color: var(--blue); }
.text-warning { color: var(--amber); }
.font-weight-bold { font-weight: 650; }
.mb-0 { margin-bottom: 0; }
.mb-1 { margin-bottom: 4px; }
.mb-2 { margin-bottom: 8px; }
.mb-3 { margin-bottom: 12px; }
.mb-4 { margin-bottom: 16px; }
.mt-2 { margin-top: 8px; }
.mt-3 { margin-top: 12px; }
.mt-4 { margin-top: 16px; }
.mr-1 { margin-right: 4px; }
.ml-2 { margin-left: 8px; }
.p-0 { padding: 0; }
.p-1 { padding: 4px; }
.p-3 { padding: 12px; }
.p-4 { padding: 16px; }
.py-3 { padding-top: 12px; padding-bottom: 12px; }
.py-4 { padding-top: 16px; padding-bottom: 16px; }
.position-relative { position: relative; }
.position-absolute { position: absolute; }
.custom-control { display: flex; align-items: center; gap: 8px; }
.custom-control-label { margin: 0; font-weight: 500; }
.custom-control-input { width: 18px; height: 18px; }
.custom-file { display: flex; flex-direction: column; gap: 6px; }
.custom-file-input { width: 100%; }
.custom-file-label { margin: 0; font-weight: 500; color: var(--muted); }
.content h5 { font-size: 16px; margin: 0 0 8px; }
.img-fluid, .img-thumbnail { max-width: 100%; height: auto; }
.modal-lg { width: min(860px, 100%); }
.input-group { display: flex; gap: 8px; align-items: stretch; }
.input-group .form-control { flex: 1; }
.input-group-append { display: flex; }
hr { border: 0; border-top: 1px solid var(--line); }
.modal { display: none; position: fixed; inset: 0; z-index: 80; background: rgba(15, 23, 42, 0.45); padding: 16px; align-items: flex-end; justify-content: center; }
.modal.show { display: flex; }
.modal-dialog { width: min(520px, 100%); margin: 0; }
.modal-content { background: var(--surface); border-radius: 16px; border: 1px solid var(--line); overflow: hidden; }
.modal-header, .modal-footer, .modal-body { padding: 14px 16px; }
.modal-header, .modal-footer { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.modal-title { margin: 0; font-size: 16px; }
.kicker { margin: 0 0 4px; color: var(--muted); font-size: 13px; }
.headline { margin: 0; font-size: 26px; font-weight: 650; line-height: 1.15; }
.metrics { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin: 16px 0; }
.metric {
  display: flex; flex-direction: column; gap: 2px; background: var(--surface); border: 1px solid var(--line);
  border-radius: 16px; padding: 12px 14px; color: inherit; text-decoration: none; min-height: 76px;
}
.metric:hover { text-decoration: none; border-color: #C9D4DE; }
.metric strong { font-size: 22px; font-weight: 650; font-variant-numeric: tabular-nums; }
.metric span { color: var(--muted); font-size: 13px; }
.section-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin: 8px 0; flex-wrap: wrap; }
.section-head .kicker { margin: 0; }
.section-head h2 { margin: 0; font-size: 18px; }
.lot-grid { display: grid; grid-template-columns: 1fr; gap: 12px; }
.lot {
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px; padding: 12px;
  display: grid; grid-template-columns: 88px 1fr; gap: 12px;
}
.lot img, .lot .photo {
  width: 88px; height: 88px; object-fit: cover; border-radius: 12px; background: #E7EEF5;
}
.lot h3 { margin: 0 0 4px; font-size: 15px; }
.lot p { margin: 0; color: var(--muted); font-size: 13px; }
.lot .price { color: var(--ink); font-weight: 650; font-size: 16px; font-variant-numeric: tabular-nums; margin-top: 4px; }
.req {
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px; padding: 14px; margin-bottom: 8px;
}
.req-top { display: flex; justify-content: space-between; gap: 8px; color: var(--muted); font-size: 12px; font-weight: 650; }
.home-search { margin-top: 12px; }
.chip { display: inline-flex; align-items: center; border-radius: 999px; padding: 4px 8px; background: var(--blue-soft); color: var(--blue); font-size: 12px; font-weight: 650; }
.empty, .empty-box { padding: 28px 8px; color: var(--muted); }
.right-panel { display: flex; flex-direction: column; gap: 8px; }
.btn.youtube-btn { background: #B42318; color: #fff; border: 0; }
.stock-badge, .status-active { display: inline-flex; align-items: center; border-radius: 999px; padding: 4px 8px; font-size: 12px; font-weight: 650; background: var(--blue-soft); color: var(--blue); }
.stock-badge.out-stock { background: var(--danger-bg); color: var(--danger); }
.market-head { margin-bottom: 16px; }
.market-head h1 { margin-bottom: 4px; }
.jd-card { margin-bottom: 12px; }
.jd-card .card-body { display: grid; gap: 12px; }
.jd-main-image { width: 100%; height: 180px; object-fit: cover; border-radius: 12px; background: #E7EEF5; }
.product-title { font-size: 18px; font-weight: 650; }
.product-title a { color: var(--ink); }
.product-desc { color: var(--muted); font-size: 14px; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.info-box { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 8px; }
.info-item { background: var(--page); border-radius: 12px; padding: 8px 10px; min-width: 120px; }
.info-label { font-size: 12px; color: var(--muted); }
.info-value { font-weight: 650; }
.thumb-wrapper { display: flex; gap: 8px; flex-wrap: wrap; }
.jd-thumb { width: 56px; height: 56px; object-fit: cover; border-radius: 8px; }
.shop-line { display: flex; flex-wrap: wrap; gap: 8px; color: var(--muted); font-size: 13px; margin-top: 8px; }
.lot-detail { display: grid; gap: 16px; }
.lot-back { display: inline-flex; align-items: center; min-height: 40px; font-weight: 650; }
.lot-stage { display: grid; gap: 16px; }
.lot-photo {
  background: #E7EEF5; border: 1px solid var(--line); border-radius: 16px; overflow: hidden;
  aspect-ratio: 4 / 3;
}
.lot-photo img { width: 100%; height: 100%; object-fit: contain; display: block; }
.lot-thumbs { display: flex; flex-wrap: wrap; gap: 8px; }
.lot-thumbs button {
  width: 64px; height: 52px; padding: 0; border: 1px solid var(--line); border-radius: 10px;
  overflow: hidden; background: #E7EEF5; cursor: pointer;
}
.lot-thumbs button.active { border-color: var(--blue); box-shadow: 0 0 0 2px rgba(7, 103, 216, 0.16); }
.lot-thumbs img { width: 100%; height: 100%; object-fit: cover; display: block; }
.lot-panel { background: var(--surface); border: 1px solid var(--line); border-radius: 16px; padding: 16px; }
.lot-kicker { margin: 0 0 4px; color: var(--muted); font-size: 13px; }
.lot-panel h1 { margin: 0 0 8px; font-size: 24px; }
.lot-price { display: flex; flex-wrap: wrap; align-items: baseline; gap: 8px; font-size: 22px; font-weight: 650; font-variant-numeric: tabular-nums; }
.lot-price s { color: var(--muted); font-size: 15px; font-weight: 500; }
.lot-meta { margin: 6px 0 12px; color: var(--muted); font-size: 13px; }
.lot-chips { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.lot-specs { list-style: none; margin: 0 0 16px; padding: 0; border: 1px solid var(--line); border-radius: 12px; overflow: hidden; }
.lot-specs li { display: grid; grid-template-columns: 132px 1fr; gap: 12px; padding: 10px 12px; border-bottom: 1px solid var(--line); }
.lot-specs li:last-child { border-bottom: 0; }
.lot-specs span { color: var(--muted); font-size: 13px; }
.lot-specs strong { font-weight: 650; }
.lot-copy { margin: 0 0 16px; color: var(--muted); white-space: pre-line; }
.lot-dealer { display: grid; gap: 8px; padding: 12px; border-radius: 12px; background: var(--page); }
.lot-dealer-head { display: flex; align-items: center; gap: 10px; }
.lot-dealer img { width: 44px; height: 44px; border-radius: 12px; object-fit: cover; background: var(--blue-soft); }
.lot-actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
.lot-video { position: relative; padding-top: 56.25%; border-radius: 12px; overflow: hidden; background: #000; margin: 0 0 16px; }
.lot-video iframe { position: absolute; inset: 0; width: 100%; height: 100%; border: 0; }
@media (min-width: 900px) {
  .lot-stage { grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr); align-items: start; }
}
.messages-wrapper { min-height: 420px; }
.conversations-panel, .chat-panel {
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px; min-height: 420px;
  display: flex; flex-direction: column; overflow: hidden;
}
.conversations-header, .chat-header { padding: 12px 14px; border-bottom: 1px solid var(--line); background: var(--surface); color: var(--ink); }
.conversation-list, .chat-body { flex: 1; min-height: 0; overflow-y: auto; }
.conversation-item { display: block; padding: 12px 14px; border-bottom: 1px solid var(--line); color: inherit; text-decoration: none; }
.conversation-item:hover, .conversation-item.active { background: var(--blue-soft); text-decoration: none; }
.conversation-name { font-weight: 650; }
.conversation-preview { color: var(--muted); font-size: 13px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.chat-body { padding: 16px; background: var(--page); }
.chat-bubble { max-width: 78%; padding: 10px 12px; border-radius: 16px; margin-bottom: 10px; font-size: 14px; word-break: break-word; }
.chat-bubble.mine { margin-left: auto; background: var(--blue); color: #fff; }
.chat-bubble.theirs { margin-right: auto; background: var(--surface); border: 1px solid var(--line); }
.chat-time { font-size: 11px; opacity: 0.75; margin-top: 4px; }
.chat-compose { padding: 12px; border-top: 1px solid var(--line); background: var(--surface); }
.chat-empty { min-height: 280px; display: flex; align-items: center; justify-content: center; text-align: center; color: var(--muted); padding: 24px; }
.chat-back { display: none; margin-bottom: 6px; font-weight: 650; }
.chat-product-banner { margin: 12px 14px 0; padding: 10px 12px; border-radius: 12px; background: var(--blue-soft); }
@media (min-width: 768px) {
  .top-search { display: flex; }
  .metrics { grid-template-columns: repeat(4, minmax(0, 1fr)); }
  .lot-grid { grid-template-columns: 1fr 1fr; }
  .row > .col-md-2 { width: 16.666%; }
  .row > .col-md-4 { width: 33.333%; }
  .row > .col-md-5 { width: 41.666%; }
  .row > .col-md-6 { width: 50%; }
  .row > .col-md-8 { width: 66.666%; }
  .row > .col-md-12 { width: 100%; }
  .jd-card .card-body { grid-template-columns: 220px 1fr 200px; align-items: start; }
  .jd-main-image { height: 160px; }
  .modal { align-items: center; }
  .messages-wrapper[data-chat] .col-list, .messages-wrapper[data-chat] .col-thread { display: block; }
}
@media (max-width: 767px) {
  .messages-wrapper[data-chat="open"] .col-list { display: none; }
  .messages-wrapper[data-chat="closed"] .col-thread { display: none; }
  .chat-back { display: inline-flex; }
  body[data-screen="messages"]:has([data-chat="open"]) h1,
  body[data-screen="messages"]:has([data-chat="open"]) .tabbar { display: none; }
  body[data-screen="messages"]:has([data-chat="open"]) .content { padding-bottom: 12px; }
  body[data-screen="messages"] .messages-wrapper { min-height: calc(100dvh - 140px); }
  .content { padding-bottom: calc(76px + env(safe-area-inset-bottom)); }
  .text-right { text-align: left; }
}
@media (min-width: 576px) {
  .row > .col-sm-6 { width: 50%; }
}
@media (min-width: 1024px) {
  .shell { display: flex; }
  .side { width: 240px; flex: none; position: sticky; top: 0; height: 100dvh; overflow: auto; }
  .shell.nav-collapsed .side { width: 76px; }
  .shell.nav-collapsed .side-brand span, .shell.nav-collapsed .side-brand strong,
  .shell.nav-collapsed .nav-label, .shell.nav-collapsed .count { display: none; }
  .work { flex: 1; }
  .who { display: flex; }
  .tabbar { display: none; }
  .content { padding: 24px 28px 40px; }
  .lot-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .row > .col-lg-3 { width: 25%; }
  .row > .col-lg-4 { width: 33.333%; }
  .row > .col-lg-5 { width: 41.666%; }
  .row > .col-lg-6 { width: 50%; }
  .row > .col-lg-8 { width: 66.666%; }
  .row > .col-lg-12 { width: 100%; }
  .menu-only { display: none; }
}
@media (max-width: 1023px) {
  .side {
    position: fixed; z-index: 40; top: 0; left: 0; bottom: 0; width: min(288px, 88vw);
    transform: translateX(-105%); overflow: auto;
  }
  .shell.nav-open .side { transform: none; }
  .shell.nav-open .scrim { display: block; position: fixed; inset: 0; background: rgba(15, 23, 42, 0.45); z-index: 30; }
  .collapse-only { display: none; }
}
@media (prefers-reduced-motion: no-preference) {
  .side { transition: transform 180ms ease, width 180ms ease; }
  .tabbar a, .side a.nav, .metric, .btn { transition: background 150ms ease, color 150ms ease; }
}
@media (prefers-reduced-motion: reduce) {
  .side, .tabbar a, .side a.nav, .metric, .btn { transition: none; }
}
"""

JS = """
<script>
(function () {
  var shell = document.querySelector(".shell");
  var menu = document.getElementById("menuBtn");
  var scrim = document.getElementById("scrim");
  var collapse = document.getElementById("collapseBtn");
  function setOpen(on) {
    if (!shell) return;
    shell.classList.toggle("nav-open", on);
    if (menu) menu.setAttribute("aria-expanded", on ? "true" : "false");
  }
  if (menu) menu.addEventListener("click", function () { setOpen(!shell.classList.contains("nav-open")); });
  if (scrim) scrim.addEventListener("click", function () { setOpen(false); });
  if (collapse) {
    collapse.addEventListener("click", function () {
      var on = shell.classList.toggle("nav-collapsed");
      collapse.setAttribute("aria-pressed", on ? "true" : "false");
      try { sessionStorage.setItem("mlm-nav", on ? "1" : "0"); } catch (e) {}
    });
    try {
      if (sessionStorage.getItem("mlm-nav") === "1") {
        shell.classList.add("nav-collapsed");
        collapse.setAttribute("aria-pressed", "true");
      }
    } catch (e) {}
  }
  document.querySelectorAll("[data-toggle='modal']").forEach(function (btn) {
    btn.addEventListener("click", function (event) {
      event.preventDefault();
      var id = (btn.getAttribute("data-target") || "").replace("#", "");
      var modal = id ? document.getElementById(id) : null;
      if (modal) modal.classList.add("show");
    });
  });
  document.querySelectorAll("[data-dismiss]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      var kind = btn.getAttribute("data-dismiss");
      var node = btn.closest(kind === "modal" ? ".modal" : ".alert");
      if (!node) return;
      if (kind === "modal") node.classList.remove("show");
      else node.remove();
    });
  });
  document.addEventListener("keydown", function (event) {
    if (event.key !== "Escape") return;
    setOpen(false);
    document.querySelectorAll(".modal.show").forEach(function (modal) { modal.classList.remove("show"); });
  });
})();
</script>
"""


def _screen(current: str) -> str:
    path = (current or "").rstrip("/")
    if path.endswith("/search_products") or "/lot/" in path:
        return "market"
    if path.endswith("/add_product") or "/product_edit/" in path:
        return "sell"
    if path.endswith("/product_list") or "/stock-sheet/" in path:
        return "lots"
    if "/requirements" in path:
        return "requirements"
    if "/messages" in path:
        return "messages"
    if path.endswith("/profile"):
        return "profile"
    if path.endswith("/seller-verification"):
        return "verification"
    if path.endswith("/invoices") or "/invoice/" in path:
        return "invoices"
    return "home"


def _icon(name: str) -> str:
    paths = {
        "home": '<rect x="4" y="4" width="7" height="7"/><rect x="13" y="4" width="7" height="7"/><rect x="4" y="13" width="7" height="7"/><rect x="13" y="13" width="7" height="7"/>',
        "market": '<path d="M6 8h12l-1 12H7L6 8z"/><path d="M9 8V7a3 3 0 0 1 6 0v1"/>',
        "sell": '<path d="M12 5v14M5 12h14"/>',
        "lots": '<path d="M4 7h16M4 12h16M4 17h10"/>',
        "requirements": '<path d="M8 6h11M8 12h11M8 18h11"/><path d="M4 6h.01M4 12h.01M4 18h.01"/>',
        "messages": '<path d="M5 6h14v9H8l-3 3V6z"/>',
        "profile": '<circle cx="12" cy="9" r="3"/><path d="M6 19c1.2-2.4 3.2-3.5 6-3.5S16.8 16.6 18 19"/>',
        "check": '<circle cx="12" cy="12" r="8"/><path d="M8 12l2.5 2.5L16 9"/>',
        "invoice": '<path d="M7 4h8l4 4v12H7z"/><path d="M15 4v4h4"/><path d="M9 13h6M9 17h4"/>',
        "out": '<path d="M10 7V5H5v14h5v-2"/><path d="M10 12h9M16 8l4 4-4 4"/>',
        "menu": '<path d="M4 7h16M4 12h16M4 17h16"/>',
        "bell": '<path d="M6 9a6 6 0 0 1 12 0c0 5 2 6 2 6H4s2-1 2-6"/><path d="M10 19a2 2 0 0 0 4 0"/>',
        "search": '<circle cx="11" cy="11" r="6"/><path d="M16 16l4 4"/>',
        "panel": '<rect x="4" y="5" width="16" height="14" rx="2"/><path d="M9 5v14"/>',
    }
    return f'<svg viewBox="0 0 24 24" aria-hidden="true">{paths[name]}</svg>'


def _icon_key(key: str) -> str:
    return {
        "home": "home",
        "market": "market",
        "sell": "sell",
        "lots": "lots",
        "requirements": "requirements",
        "messages": "messages",
        "profile": "profile",
        "verification": "check",
        "invoices": "invoice",
        "logout": "out",
    }.get(key, "home")


def _item(href: str, key: str, label: str, screen: str, unread: int = 0) -> str:
    current = ' aria-current="page"' if screen == key else ""
    badge = f'<span class="count">{unread}</span>' if key == "messages" and unread else ""
    klass = "nav danger" if key == "logout" else "nav"
    return (
        f'<a class="{klass}" href="{href}"{current}>'
        f'<span class="nav-main">{_icon(_icon_key(key))}<span class="nav-label">{html.escape(label)}</span></span>{badge}</a>'
    )


def render_shell(
    *,
    title: str,
    body: str,
    shop: str,
    logo: str,
    current: str,
    unread: int,
    warning: str,
    extra_scripts: str,
    search: str,
) -> str:
    screen = _screen(current)
    shop_text = html.escape(shop or "Your shop")
    logo_src = html.escape(logo)
    query = html.escape(search or "")
    badge = f'<span class="count">{unread}</span>' if unread else ""
    side = "".join(
        [
            _item(f"{VENDOR}/dashboard", "home", "Home", screen),
            _item(f"{VENDOR}/search_products", "market", "Market", screen),
            _item(f"{VENDOR}/add_product", "sell", "Sell stock", screen),
            _item(f"{VENDOR}/product_list", "lots", "My lots", screen),
            _item(f"{VENDOR}/requirements", "requirements", "Requirements", screen),
            _item(f"{VENDOR}/messages", "messages", "Messages", screen, unread),
            _item(f"{VENDOR}/profile", "profile", "Profile", screen),
            _item(f"{VENDOR}/seller-verification", "verification", "Verification", screen),
            _item(f"{VENDOR}/invoices", "invoices", "Invoices", screen),
            _item(f"{VENDOR}/logout", "logout", "Log out", screen),
        ]
    )
    tabs = [
        ("home", "Home", f"{VENDOR}/dashboard"),
        ("market", "Market", f"{VENDOR}/search_products"),
        ("sell", "Sell", f"{VENDOR}/add_product"),
        ("messages", "Messages", f"{VENDOR}/messages"),
        ("profile", "Profile", f"{VENDOR}/profile"),
    ]
    tab_html = []
    for key, label, href in tabs:
        current_attr = ' aria-current="page"' if screen == key else ""
        tab_html.append(f'<a href="{href}"{current_attr}>{_icon(key)}{html.escape(label)}</a>')
    tabs_markup = "".join(tab_html)
    return f"""<!DOCTYPE html>
<html lang="en"><head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{html.escape(title)}</title>
<link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/5.15.4/css/all.min.css" crossorigin="anonymous">
<style>{CSS}</style>
</head>
<body class="dealer" data-screen="{screen}">
<a class="skip" href="#content">Skip to content</a>
<div class="scrim" id="scrim"></div>
<div class="shell">
<aside class="side" id="side">
<a class="side-brand" href="{VENDOR}/dashboard">
<img class="mark" src="{logo_src}" alt="">
<span><strong>My Laptop Market</strong><span>{shop_text}</span></span>
</a>
<nav aria-label="Dealer">{side}</nav>
</aside>
<div class="work">
<header class="top">
<button type="button" class="icon-btn menu-only" id="menuBtn" aria-expanded="false" aria-label="Open menu">{_icon("menu")}</button>
<button type="button" class="icon-btn collapse-only" id="collapseBtn" aria-pressed="false" aria-label="Collapse sidebar">{_icon("panel")}</button>
<form class="top-search" method="get" action="{VENDOR}/search_products">
{_icon("search")}
<label class="visually-hidden" for="topSearch" style="position:absolute;width:1px;height:1px;overflow:hidden;">Search stock</label>
<input id="topSearch" type="search" name="search" value="{query}" placeholder="Search laptops, brand, CPU, city">
</form>
<a class="icon-btn" href="{VENDOR}/messages" aria-label="Messages{f', {unread} unread' if unread else ''}">{_icon("bell")}{badge}</a>
<a class="who" href="{VENDOR}/profile"><img class="mark" src="{logo_src}" alt=""><span>{shop_text}</span></a>
</header>
<main class="content" id="content">{warning}{body}</main>
</div>
</div>
<nav class="tabbar" aria-label="Primary">{tabs_markup}</nav>
{JS}{extra_scripts}
</body></html>"""
