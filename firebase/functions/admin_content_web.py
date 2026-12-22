from __future__ import annotations

import html
import urllib.parse

from flask import Response

from admin_layout import admin_page
from admin_web import _need, _notice, _redirect, _text, admin_session
from moderation import (
    DELETE_REASONS,
    admin_requirements_list,
    admin_shorts,
    admin_update_product,
    hide_product,
    hide_requirement,
    hide_short,
    permanent_delete_product,
    permanent_delete_requirement,
    permanent_delete_short,
    product_detail,
    restore_product,
    restore_requirement,
    restore_short,
    soft_delete_product,
    soft_delete_requirement,
    soft_delete_short,
)
from admin_api import admin_products, current_admin
from products_write import CATEGORIES, _product
from web_session import _page


def _admin(req):
    session = admin_session(req) or current_admin(req) or {}
    return {"admin_id": session.get("admin_id"), "username": session.get("username")}


def _page_wrap(title: str, body: str, active: str) -> Response:
    return admin_page(title, body, active)


def _reasons_select(name: str = "reason") -> str:
    options = "".join(f'<option value="{html.escape(reason)}">{html.escape(reason)}</option>' for reason in DELETE_REASONS)
    return f'<select name="{name}">{options}</select>'


def listing_preview(name: str, limit: int = 80) -> str:
    text = " ".join(_text(name).split())
    if len(text) <= limit:
        return text
    return text[: max(1, limit - 1)].rstrip() + "…"


def _listing_status(row: dict) -> str:
    status = _text(row.get("moderation_status")).lower()
    if status:
        return status
    return "active" if int(row.get("status") or 0) == 1 else "hidden"


def _is_deleted_listing(row: dict) -> bool:
    return _listing_status(row) == "deleted" or bool(row.get("deleted_at"))


def filter_admin_listings(rows, selected: str = "current") -> list:
    chosen = _text(selected).lower() or "current"
    visible = []
    for row in rows or []:
        status = _listing_status(row)
        deleted = _is_deleted_listing(row)
        if chosen == "all":
            visible.append(row)
        elif chosen == "deleted":
            if deleted:
                visible.append(row)
        elif chosen == "hidden":
            if status == "hidden" and not deleted:
                visible.append(row)
        elif not deleted:
            visible.append(row)
    return visible


def delete_confirm_script(product_id: int) -> str:
    return f"return confirm('Remove listing #{int(product_id)} from the marketplace?');"


def delete_notice(product_id: int) -> str:
    return f"Listing #{int(product_id)} was removed from the marketplace."


def products_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    selected = _text(req.args.get("filter") if req.args else "") or "current"
    rows = filter_admin_listings(admin_products().get("data") or [], selected)
    from admin_data import records_in_range

    rows = records_in_range(rows, req.args or {}, "created_at")
    body_rows = []
    for row in rows:
        product_id = int(row.get("id") or 0)
        status = _listing_status(row)
        actions = (
            f'<a class="btn" href="/api/admin/products/{product_id}">View</a>'
            f'<a class="btn" href="/api/admin/products/{product_id}/edit">Edit</a>'
            f'<form method="post" action="/api/admin/products/{product_id}/hide"><button type="submit">Hide</button></form>'
            f'<form method="post" action="/api/admin/products/{product_id}/restore"><button type="submit">Restore</button></form>'
            f'<form method="post" action="/api/admin/products/{product_id}/delete" onsubmit="{html.escape(delete_confirm_script(product_id))}">{_reasons_select()}<button type="submit">Delete</button></form>'
        )
        body_rows.append(
            "<tr>"
            f"<td>{product_id}</td>"
            f"<td>{html.escape(listing_preview(row.get('product_name')))}</td>"
            f"<td>{html.escape(_text(row.get('vendor_name')))}</td>"
            f"<td>{html.escape(_text(row.get('category')))}</td>"
            f"<td>{html.escape(str(row.get('price') or ''))}</td>"
            f'<td><span class="badge">{html.escape(status)}</span></td>'
            f'<td class="admin-actions">{actions}</td>'
            "</tr>"
        )
    empty = '<tr><td colspan="7">No dealer posts found</td></tr>' if not body_rows else ""
    filters = (
        '<p>'
        '<a class="btn" href="/api/admin/products">Current posts</a> '
        '<a class="btn" href="/api/admin/products?filter=hidden">Hidden</a> '
        '<a class="btn" href="/api/admin/products?filter=deleted">Deleted</a> '
        '<a class="btn" href="/api/admin/products?filter=all">All</a>'
        "</p>"
    )
    body = f"""
<h2>Dealer posts</h2>
{_notice(req)}
{__import__('admin_crm_web', fromlist=['_range_form'])._range_form(req, '/api/admin/products')}
{filters}
<p class="muted">View, edit, hide, restore, or delete stock listings. Soft delete keeps the record for restore.</p>
<table class="admin-table">
<thead><tr><th>ID</th><th>Listing</th><th>Dealer</th><th>Category</th><th>Price</th><th>Status</th><th>Actions</th></tr></thead>
<tbody>{''.join(body_rows)}{empty}</tbody>
</table>
"""
    return _page_wrap("Dealer posts", body, "products")


def product_view_page(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = product_detail(product_id)
    if status >= 400:
        return _redirect("/api/admin/products?error=" + urllib.parse.quote(payload.get("message") or "Not found"))
    row = payload.get("data") or {}
    images = "".join(
        f'<img src="{html.escape(_text(image))}" alt="" style="max-height:90px;margin:4px">'
        for image in (row.get("images") or [])
    )
    body = f"""
<h2>{html.escape(_text(row.get("product_name")) or f"Listing #{product_id}")}</h2>
{_notice(req)}
<p><b>Dealer:</b> {html.escape(_text(row.get("vendor_name")))} · <b>ID:</b> {product_id}</p>
<p>{html.escape(_text(row.get("description")))}</p>
<p>Category: {html.escape(_text(row.get("category")))} · Brand: {html.escape(_text(row.get("brand")))}</p>
<p>Processor: {html.escape(_text(row.get("processor")))} · Gen: {html.escape(_text(row.get("generation")))} · RAM: {html.escape(_text(row.get("ram")))} · SSD: {html.escape(_text(row.get("ssd")))}</p>
<p>Condition: {html.escape(_text(row.get("condition")))} · Qty: {html.escape(str(row.get("stock") or 0))} · MOQ: {html.escape(str(row.get("min_order") or 0))}</p>
<p>Price: {html.escape(str(row.get("price") or ""))} · Original: {html.escape(str(row.get("original_price") or ""))} · Type: {html.escape(_text(row.get("price_type")))}</p>
<p>Status: {html.escape(_text(row.get("moderation_status")))} · Created: {html.escape(_text(row.get("created_at")))}</p>
<div>{images}</div>
<p class="admin-actions">
<a class="btn" href="/api/admin/products/{product_id}/edit">Edit</a>
<a class="btn" href="/api/admin/products">Back to list</a>
</p>
<form method="post" action="/api/admin/products/{product_id}/hide">
<label>Hide reason</label>{_reasons_select()}
<label><input type="checkbox" name="notify" value="1"> Notify dealer about this action</label>
<button type="submit">Hide / Unpublish</button>
</form>
<form method="post" action="/api/admin/products/{product_id}/restore">
<label><input type="checkbox" name="notify" value="1"> Notify dealer about this action</label>
<button type="submit">Restore</button>
</form>
<form method="post" action="/api/admin/products/{product_id}/delete" onsubmit="{html.escape(delete_confirm_script(product_id))}">
<label>Deletion reason</label>{_reasons_select()}
<label><input type="checkbox" name="notify" value="1"> Notify dealer about this action</label>
<button type="submit">Delete listing</button>
</form>
<form method="post" action="/api/admin/products/{product_id}/permanent-delete" onsubmit="return confirm('Permanently delete listing #{product_id}? This cannot be undone.');">
<label>Type DELETE to confirm permanent deletion</label>
<input name="confirm" required>
<button type="submit">Permanent delete</button>
</form>
"""
    return _page_wrap("Listing", body, "products")


def product_edit_page(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    payload, status = product_detail(product_id)
    if status >= 400:
        return _redirect("/api/admin/products?error=" + urllib.parse.quote(payload.get("message") or "Not found"))
    row = payload.get("data") or {}
    cats = "".join(
        f'<option value="{html.escape(cat)}"{" selected" if cat == row.get("category") else ""}>{html.escape(cat)}</option>'
        for cat in CATEGORIES
    )
    images = "".join(
        f'<label><input type="checkbox" name="keep_images" value="{html.escape(_text(image))}" checked> Keep <img src="{html.escape(_text(image))}" alt="" style="max-height:60px"></label>'
        for image in (row.get("images") or [])
    )
    body = f"""
<h2>Edit listing #{product_id}</h2>
{_notice(req)}
<p class="muted">This updates the original listing. Dealer ownership and listing ID stay the same.</p>
<form method="post" action="/api/admin/products/{product_id}/edit" enctype="multipart/form-data">
<input type="hidden" name="images_submitted" value="1">
<label>Product name</label><input name="product_name" required value="{html.escape(_text(row.get("product_name")))}">
<label>Description</label><textarea name="description" required>{html.escape(_text(row.get("description")))}</textarea>
<label>Category</label><select name="category">{cats}</select>
<label>Brand</label><input name="brand" value="{html.escape(_text(row.get("brand")))}">
<label>Processor</label><input name="processor" value="{html.escape(_text(row.get("processor")))}">
<label>Generation</label><input name="generation" value="{html.escape(_text(row.get("generation")))}">
<label>RAM</label><input name="ram" value="{html.escape(_text(row.get("ram")))}">
<label>SSD</label><input name="ssd" value="{html.escape(_text(row.get("ssd")))}">
<label>Condition grade</label><input name="condition" value="{html.escape(_text(row.get("condition")))}">
<label>Quantity</label><input name="stock" required value="{html.escape(str(row.get("stock") or 0))}">
<label>Minimum order quantity</label><input name="min_order" value="{html.escape(str(row.get("min_order") or 0))}">
<label>Original price</label><input name="original_price" value="{html.escape(str(row.get("original_price") or ""))}">
<label>Selling price</label><input name="price" required value="{html.escape(str(row.get("price") or ""))}">
<label>Price type</label>
<select name="price_type">
<option value="unit"{" selected" if _text(row.get("price_type")) != "lot" else ""}>Price per Unit</option>
<option value="lot"{" selected" if _text(row.get("price_type")) == "lot" else ""}>Total Lot Price</option>
</select>
<label>Listing status</label>
<select name="status">
<option value="1"{" selected" if int(row.get("status") or 0) == 1 else ""}>Active</option>
<option value="0"{" selected" if int(row.get("status") or 0) != 1 else ""}>Inactive</option>
</select>
<label>Existing images</label>
{images or '<p class="muted">No gallery images</p>'}
<label>Add product images</label><input type="file" name="images" multiple accept="image/*">
<label>Replace stock sheet</label><input type="file" name="stock_sheet" accept=".xlsx,.xls">
<label><input type="checkbox" name="notify" value="1"> Notify dealer about this action</label>
<button type="submit">Save changes</button>
</form>
"""
    return _page_wrap("Edit listing", body, "products")


def _done_product(req, product_id: int, result: tuple[dict, int]) -> Response:
    payload, status = result
    key = "notice" if status < 400 and payload.get("success") else "error"
    message = payload.get("message") or "Done"
    return _redirect(f"/api/admin/products/{product_id}?{key}=" + urllib.parse.quote(message))


def product_edit_save(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    notify = bool(req.form and req.form.get("notify"))
    result = admin_update_product(req, product_id, _admin(req), notify=notify)
    if req.files and req.files.get("stock_sheet") and req.files.get("stock_sheet").filename:
        from products_write import upload_stock_sheet

        upload_stock_sheet(req, product_id, as_admin=True)
    return _done_product(req, product_id, result)


def product_hide(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    reason = _text(req.form.get("reason") if req.form else "")
    notify = bool(req.form and req.form.get("notify"))
    return _done_product(req, product_id, hide_product(product_id, _admin(req), notify=notify, reason=reason))


def product_restore(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    notify = bool(req.form and req.form.get("notify"))
    return _done_product(req, product_id, restore_product(product_id, _admin(req), notify=notify))


def product_delete(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    reason = _text(req.form.get("reason") if req.form else "")
    notify = bool(req.form and req.form.get("notify"))
    payload, status = soft_delete_product(product_id, _admin(req), reason=reason, notify=notify)
    key = "notice" if status < 400 and payload.get("success") else "error"
    message = delete_notice(product_id) if status < 400 and payload.get("success") else (payload.get("message") or "Done")
    return _redirect("/api/admin/products?" + key + "=" + urllib.parse.quote(message))


def product_permanent_delete(req, product_id: int) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    confirm = _text(req.form.get("confirm") if req.form else "")
    payload, status = permanent_delete_product(product_id, _admin(req), confirm=confirm)
    key = "notice" if status < 400 and payload.get("success") else "error"
    target = "/api/admin/products" if status < 400 else f"/api/admin/products/{product_id}"
    return _redirect(target + "?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))


def requirements_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = admin_requirements_list(req.args.get("filter") or "all").get("data") or []
    from admin_data import records_in_range

    rows = records_in_range(rows, req.args or {}, "created_at")
    body_rows = []
    for row in rows:
        rid = int(row.get("id") or 0)
        body_rows.append(
            "<tr>"
            f"<td>{rid}</td>"
            f"<td>{html.escape(_text(row.get('title')))}</td>"
            f"<td>{html.escape(_text(row.get('vendor_name')))}</td>"
            f"<td>{html.escape(_text(row.get('status')))}</td>"
            f'<td class="admin-actions">'
            f'<form method="post" action="/api/admin/requirements/{rid}/hide"><button type="submit">Hide</button></form>'
            f'<form method="post" action="/api/admin/requirements/{rid}/restore"><button type="submit">Restore</button></form>'
            f'<form method="post" action="/api/admin/requirements/{rid}/delete" onsubmit="return confirm(\'Remove requirement #{rid}?\');">'
            f'{_reasons_select()}<label><input type="checkbox" name="notify" value="1"> Notify dealer</label><button type="submit">Delete</button></form>'
            "</td></tr>"
        )
    empty = '<tr><td colspan="5">No requirements found</td></tr>' if not body_rows else ""
    body = f"""
<h2>Buyer requirements</h2>
{_notice(req)}
{__import__('admin_crm_web', fromlist=['_range_form'])._range_form(req, '/api/admin/requirements_list')}
<table class="admin-table">
<thead><tr><th>ID</th><th>Title</th><th>Dealer</th><th>Status</th><th>Actions</th></tr></thead>
<tbody>{''.join(body_rows)}{empty}</tbody>
</table>
"""
    return _page_wrap("Requirements", body, "requirements_list")


def requirement_action(req, requirement_id: int, action: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    notify = bool(req.form and req.form.get("notify"))
    reason = _text(req.form.get("reason") if req.form else "")
    admin = _admin(req)
    if action == "hide":
        payload, status = hide_requirement(requirement_id, admin, notify=notify, reason=reason)
    elif action == "restore":
        payload, status = restore_requirement(requirement_id, admin, notify=notify)
    elif action == "permanent":
        payload, status = permanent_delete_requirement(requirement_id, admin, confirm=_text(req.form.get("confirm") if req.form else ""))
    else:
        payload, status = soft_delete_requirement(requirement_id, admin, reason=reason, notify=notify)
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect("/api/admin/requirements_list?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))


def shorts_page(req) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    rows = admin_shorts().get("data") or []
    from admin_data import records_in_range

    rows = records_in_range(rows, req.args or {}, "created_at")
    body_rows = []
    for row in rows:
        sid = html.escape(_text(row.get("id")))
        title = _text(row.get("caption") or row.get("product_name") or f"Short {sid}")
        body_rows.append(
            "<tr>"
            f"<td>{sid}</td>"
            f"<td>{html.escape(title)}</td>"
            f"<td>{html.escape(_text(row.get('vendor_name')))}</td>"
            f"<td>{html.escape(_text(row.get('status')))}</td>"
            f'<td class="admin-actions">'
            f'<form method="post" action="/api/admin/shorts/{sid}/hide"><button type="submit">Hide</button></form>'
            f'<form method="post" action="/api/admin/shorts/{sid}/restore"><button type="submit">Restore</button></form>'
            f'<form method="post" action="/api/admin/shorts/{sid}/delete" onsubmit="return confirm(\'Remove short {sid}?\');">'
            f'{_reasons_select()}<label><input type="checkbox" name="notify" value="1"> Notify dealer</label><button type="submit">Delete</button></form>'
            "</td></tr>"
        )
    empty = '<tr><td colspan="5">No shorts found</td></tr>' if not body_rows else ""
    body = f"""
<h2>Shorts</h2>
{_notice(req)}
{__import__('admin_crm_web', fromlist=['_range_form'])._range_form(req, '/api/admin/shorts')}
<table class="admin-table">
<thead><tr><th>ID</th><th>Short</th><th>Dealer</th><th>Status</th><th>Actions</th></tr></thead>
<tbody>{''.join(body_rows)}{empty}</tbody>
</table>
"""
    return _page_wrap("Shorts", body, "shorts")


def short_action(req, short_id: str, action: str) -> Response:
    guest = _need(req)
    if guest is not None:
        return guest
    notify = bool(req.form and req.form.get("notify"))
    reason = _text(req.form.get("reason") if req.form else "")
    admin = _admin(req)
    if action == "hide":
        payload, status = hide_short(short_id, admin, notify=notify, reason=reason)
    elif action == "restore":
        payload, status = restore_short(short_id, admin, notify=notify)
    elif action == "permanent":
        payload, status = permanent_delete_short(short_id, admin, confirm=_text(req.form.get("confirm") if req.form else ""))
    else:
        payload, status = soft_delete_short(short_id, admin, reason=reason, notify=notify)
    key = "notice" if status < 400 and payload.get("success") else "error"
    return _redirect("/api/admin/shorts?" + key + "=" + urllib.parse.quote(payload.get("message") or "Done"))
