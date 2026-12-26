from __future__ import annotations

import html
import re

from firebase_admin import firestore
from flask import Response

from catalog import list_products
from web_session import _page, vendor_session

SITE = "https://mylaptopmarket.com"
FALLBACK = "https://storage.googleapis.com/mylaptopmarket-app-web/mylaptop/assets/images/no-product.svg"


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _redirect(location: str) -> Response:
    response = Response("", status=302)
    response.headers["Location"] = location
    return response


def _words(value, limit: int = 45) -> str:
    parts = _text(value).split()
    if len(parts) <= limit:
        return " ".join(parts)
    return " ".join(parts[:limit]) + "..."


def _youtube_id(value: str) -> str:
    match = re.search(
        r"(?:youtube\.com/(?:watch\?v=|embed/|shorts/|v/)|youtu\.be/)([a-zA-Z0-9_-]{11})",
        _text(value),
    )
    return match.group(1) if match else ""


def _images(row: dict) -> list[str]:
    urls = row.get("image_urls") if isinstance(row.get("image_urls"), list) else row.get("images")
    if not isinstance(urls, list):
        return []
    return [_text(item) for item in urls if _text(item).startswith("http")]


def _card(row: dict, viewer: int, sheets: set[int]) -> str:
    product_id = int(row.get("id") or 0)
    vendor_id = int(row.get("vendor_id") or 0)
    name = html.escape(_text(row.get("product_name")) or "Product")
    shop = html.escape(_text(row.get("vendor_name")) or "Shop")
    location = html.escape(_text(row.get("vendor_location")) or "Location Not Available")
    phone = _text(row.get("vendor_number"))
    price = html.escape(_text(row.get("price")) or "0")
    description = html.escape(_words(row.get("description")))
    detail = f"/api/vendor/lot/{product_id}"
    images = _images(row)
    main = html.escape(images[0] if images else FALLBACK)
    thumbs = "".join(
        f'<a href="{html.escape(src)}" target="_blank" rel="noopener">'
        f'<img src="{html.escape(src)}" class="jd-thumb" alt=""></a>'
        for src in images
    )
    logo = _text(row.get("vendor_logo_url"))
    seller = (
        f'<img src="{html.escape(logo)}" alt="" style="width:18px;height:18px;border-radius:50%;object-fit:cover;margin-right:4px;vertical-align:middle;">'
        if logo.startswith("http")
        else '<i class="fas fa-store mr-1"></i>'
    )
    stamp = ""
    if row.get("vendor_shop_trusted"):
        stamp = (
            ' <span style="display:inline-flex;align-items:center;gap:4px;background:#FFF7D6;color:#92400E;'
            'border:1px solid #E8B931;border-radius:999px;padding:2px 8px;font-size:11px;font-weight:700;">'
            '<i class="fas fa-check-circle"></i> Verified</span>'
        )
    try:
        stock_count = int(row.get("stock") or 0)
    except (TypeError, ValueError):
        stock_count = 0
    stock_text = f"{stock_count} In Stock" if stock_count > 0 else "Out Of Stock"
    stock_class = "stock-badge" if stock_count > 0 else "stock-badge out-stock"
    youtube = _youtube_id(row.get("youtube_video"))
    video = ""
    if youtube:
        video = (
            f'<button type="button" class="btn youtube-btn btn-block mb-3" onclick="playYouTubeVideo(\'{youtube}\')">'
            '<i class="fab fa-youtube mr-2"></i> Shorts</button>'
        )
    call = ""
    if phone:
        call = (
            f'<a href="tel:{html.escape(phone)}" class="btn btn-success btn-block call-btn mb-3">'
            '<i class="fas fa-phone-alt mr-2"></i> Call Vendor</a>'
        )
    sheet = ""
    if product_id in sheets or row.get("has_stock_sheet"):
        sheet = (
            f'<a href="/api/vendor/stock-sheet/{product_id}" class="btn btn-secondary btn-block mb-3">'
            '<i class="fas fa-table mr-2"></i> View stock sheet</a>'
        )
    message = ""
    if vendor_id and vendor_id != viewer:
        message = (
            f'<a href="/api/vendor/messages?contact={vendor_id}&product={product_id}" class="btn btn-primary btn-block mb-3">'
            '<i class="fas fa-comment-dots mr-2"></i> Message Vendor</a>'
        )
    return f"""
<article class="card jd-card" data-product-url="{detail}">
<div class="card-body">
<div>
<a href="{detail}"><img src="{main}" class="jd-main-image" alt=""></a>
<div class="thumb-wrapper">{thumbs}</div>
</div>
<div>
<h2 class="product-title"><a href="{detail}">{name}</a></h2>
<p class="product-desc">{description}</p>
<div class="info-box">
<div class="info-item"><div class="info-label">Price</div><div class="info-value">₹ {price}</div></div>
<div class="info-item"><div class="info-label">Availability</div><div class="info-value">{html.escape(stock_text)}</div></div>
</div>
<p class="shop-line">{seller}{shop}{stamp} · {location}</p>
<a href="{detail}" class="btn btn-outline-primary">View lot</a>
</div>
<div class="right-panel">
{video}{call}{sheet}{message}
<span class="{stock_class}">{html.escape(stock_text)}</span>
</div>
</div>
</article>
"""


def search_page(req) -> Response:
    session = vendor_session(req)
    if session is None:
        return _redirect("login")
    viewer = int(session.get("vendor_id") or 0)
    term = _text(req.args.get("search"))
    products, _matches = list_products(search=term, include_vendor=True, for_web=True)
    sheets = {int(doc.id) for doc in firestore.client().collection("stock_sheets").stream() if str(doc.id).isdigit()}
    cards = "".join(_card(row, viewer, sheets) for row in products)
    count = len(products)
    label = f"Showing {count} product" + ("" if count == 1 else "s")
    if term:
        label += f' for "<strong>{html.escape(term)}</strong>"'
    if count:
        results = f'<div class="mb-3 text-muted">{label}</div>{cards}'
    elif term:
        results = (
            '<div class="empty-box"><i class="fas fa-box-open"></i><h3>No Products Found</h3>'
            f'<p>We couldn\'t find any products matching "<strong>{html.escape(term)}</strong>".</p>'
            '<button onclick="clearSearch()" class="btn btn-primary mt-3">View All Products</button></div>'
        )
    else:
        results = (
            '<div class="empty-box"><i class="fas fa-box-open"></i><h3>No Products Available</h3>'
            "<p>There are no active products in the marketplace right now.</p></div>"
        )
    body = f"""
<div class="market-head">
<p class="kicker">Available stock</p>
<h1>Market</h1>
<form class="page-search" method="get" action="/api/vendor/search_products">
<input type="search" name="search" value="{html.escape(term)}" placeholder="Search laptops, brand, CPU, city" aria-label="Search stock">
</form>
</div>
{results}
<div class="modal fade" id="videoModal" tabindex="-1"><div class="modal-dialog modal-lg modal-dialog-centered"><div class="modal-content" style="background:transparent;border:none;"><div class="modal-body p-0">
<button type="button" class="close text-white" onclick="closeVideoModal()" style="position:absolute;right:8px;top:8px;z-index:2;font-size:32px;">&times;</button>
<div style="position:relative;padding-bottom:56.25%;height:0;"><iframe id="youtubePlayer" style="position:absolute;top:0;left:0;width:100%;height:100%;" src="" allow="autoplay; encrypted-media" allowfullscreen></iframe></div>
</div></div></div></div>
<script>
function playYouTubeVideo(videoId) {{
  if (!videoId) return;
  document.getElementById("youtubePlayer").src = "https://www.youtube.com/embed/" + videoId + "?autoplay=1&rel=0";
  var modal = document.getElementById("videoModal");
  if (modal) modal.classList.add("show");
}}
function closeVideoModal() {{
  var modal = document.getElementById("videoModal");
  document.getElementById("youtubePlayer").src = "";
  if (modal) modal.classList.remove("show");
}}
function clearSearch() {{ window.location.href = "/api/vendor/search_products"; }}
document.querySelectorAll(".jd-card[data-product-url]").forEach(function (card) {{
  card.addEventListener("click", function (event) {{
    if (event.target.closest("a, button, .modal")) return;
    var url = card.getAttribute("data-product-url");
    if (url) window.location.href = url;
  }});
}});
</script>
"""
    return _page("Search Products", body, wide=True)


def _count(value) -> int:
    try:
        return int(float(value or 0))
    except (TypeError, ValueError):
        return 0


def _money(value) -> str:
    amount = _count(value)
    if amount <= 0:
        return "Ask for price"
    return "₹" + f"{amount:,}"


def _units(value) -> str:
    count = _count(value)
    if count <= 0:
        return "Out of stock"
    return "1 unit" if count == 1 else f"{count} units"


def _listed(value) -> str:
    text = _text(value)[:10]
    months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]
    parts = text.split("-")
    if len(parts) != 3 or not parts[1].isdigit():
        return ""
    month = months[int(parts[1]) - 1] if 1 <= int(parts[1]) <= 12 else ""
    if not month or not parts[2].isdigit() or not parts[0].isdigit():
        return ""
    return f"{int(parts[2])} {month} {parts[0]}"


def _spec_rows(row: dict) -> str:
    items = [
        ("Brand", _text(row.get("brand"))),
        ("Processor", _text(row.get("processor"))),
        ("Generation", _text(row.get("generation"))),
        ("RAM", _text(row.get("ram"))),
        ("Storage", _text(row.get("ssd"))),
        ("Condition", _text(row.get("condition"))),
        ("Category", _text(row.get("category"))),
        ("Available", _units(row.get("stock"))),
        ("Minimum order", _units(row.get("min_order")) if _count(row.get("min_order")) > 0 else ""),
        ("Location", _text(row.get("vendor_location"))),
        ("Listing ID", f"#{int(row.get('id') or 0)}" if row.get("id") else ""),
    ]
    return "".join(
        f"<li><span>{html.escape(label)}</span><strong>{html.escape(value)}</strong></li>"
        for label, value in items
        if value
    )


def lot_markup(row: dict, viewer: int, has_sheet: bool) -> str:
    product_id = int(row.get("id") or 0)
    vendor_id = int(row.get("vendor_id") or 0)
    name = html.escape(_text(row.get("product_name")) or "Stock")
    category = html.escape(_text(row.get("category")) or "Live stock")
    images = _images(row)
    main = html.escape(images[0] if images else FALLBACK)
    thumbs = "".join(
        f'<button type="button" class="{"active" if index == 0 else ""}" data-src="{html.escape(src)}">'
        f'<img src="{html.escape(src)}" alt=""></button>'
        for index, src in enumerate(images)
    )
    selling = _money(row.get("price"))
    original = _count(row.get("original_price"))
    price_html = html.escape(selling)
    if original > _count(row.get("price")) > 0:
        price_html = f"<s>{html.escape(_money(original))}</s> {html.escape(selling)}"
    listed = html.escape(_listed(row.get("stock_date")))
    meta = []
    if row.get("is_new"):
        meta.append("NEW")
    if listed:
        meta.append(f"Added {listed}")
    meta_html = f'<p class="lot-meta">{html.escape(" · ".join(meta))}</p>' if meta else ""
    stock_count = _count(row.get("stock"))
    chip_stock = (
        f'<span class="stock-badge">{html.escape(_units(stock_count))}</span>'
        if stock_count > 0
        else '<span class="stock-badge out-stock">Out of stock</span>'
    )
    youtube = _youtube_id(row.get("youtube_video"))
    video = ""
    if youtube:
        video = (
            '<h2>Shorts</h2><div class="lot-video">'
            f'<iframe src="https://www.youtube.com/embed/{html.escape(youtube)}" title="Shorts" allowfullscreen loading="lazy"></iframe>'
            "</div>"
        )
    sheet = ""
    if has_sheet or row.get("has_stock_sheet"):
        sheet = (
            f'<p><a class="btn btn-secondary" href="/api/vendor/stock-sheet/{product_id}">View stock sheet</a></p>'
        )
    logo = _text(row.get("vendor_logo_url"))
    logo_html = (
        f'<img src="{html.escape(logo)}" alt="">'
        if logo.startswith("http")
        else ""
    )
    shop = html.escape(_text(row.get("vendor_name")) or "Dealer")
    location = html.escape(_text(row.get("vendor_location")))
    phone = _text(row.get("vendor_number"))
    stamp = ' <span class="badge badge-success">Verified</span>' if row.get("vendor_shop_trusted") else ""
    actions = []
    if phone:
        actions.append(f'<a class="btn btn-success" href="tel:{html.escape(phone)}">Call dealer</a>')
    if vendor_id and vendor_id != viewer:
        actions.append(
            f'<a class="btn btn-primary" href="/api/vendor/messages?contact={vendor_id}&product={product_id}">Message dealer</a>'
        )
    if vendor_id == viewer:
        actions.append(f'<a class="btn btn-outline-primary" href="/api/vendor/product_edit/{product_id}">Edit stock</a>')
    description = html.escape(_text(row.get("description")) or "The dealer has not added a written description for this stock.")
    thumb_block = f'<div class="lot-thumbs" id="lotThumbs">{thumbs}</div>' if len(images) > 1 else ""
    return f"""
<div class="lot-detail">
<a class="lot-back" href="/api/vendor/search_products">Back to market</a>
<div class="lot-stage">
<div>
<div class="lot-photo"><img id="lotMain" src="{main}" alt="{name}"></div>
{thumb_block}
</div>
<div class="lot-panel">
<p class="lot-kicker">{category}</p>
<h1>{name}</h1>
<div class="lot-price">{price_html}</div>
{meta_html}
<div class="lot-chips"><span class="chip">{category}</span>{chip_stock}</div>
<ul class="lot-specs">{_spec_rows(row)}</ul>
<h2>Description</h2>
<p class="lot-copy">{description}</p>
{video}{sheet}
<div class="lot-dealer">
<div class="lot-dealer-head">{logo_html}<div><strong>{shop}</strong>{stamp}<div class="text-muted">{location}</div></div></div>
<div class="lot-actions">{"".join(actions)}</div>
</div>
</div>
</div>
</div>
<script>
(function () {{
  var main = document.getElementById("lotMain");
  var thumbs = document.getElementById("lotThumbs");
  if (!main || !thumbs) return;
  thumbs.addEventListener("click", function (event) {{
    var btn = event.target.closest("button[data-src]");
    if (!btn) return;
    main.src = btn.getAttribute("data-src");
    thumbs.querySelectorAll("button").forEach(function (item) {{ item.classList.remove("active"); }});
    btn.classList.add("active");
  }});
}})();
</script>
"""


def lot_page(req, product_id: int) -> Response:
    session = vendor_session(req)
    if session is None:
        return _redirect("/api/vendor/login")
    viewer = int(session.get("vendor_id") or 0)
    products, _matches = list_products(include_vendor=True, for_web=True)
    row = next((item for item in products if int(item.get("id") or 0) == product_id), None)
    if row is None:
        body = (
            '<div class="empty"><h1>This stock is no longer available</h1>'
            '<p><a class="btn" href="/api/vendor/search_products">Back to market</a></p></div>'
        )
        return _page("Stock", body)
    sheets = {int(doc.id) for doc in firestore.client().collection("stock_sheets").stream() if str(doc.id).isdigit()}
    title = _text(row.get("product_name")) or "Stock"
    return _page(title, lot_markup(row, viewer, product_id in sheets), wide=True)
