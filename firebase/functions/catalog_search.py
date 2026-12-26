from __future__ import annotations

import re

ALIASES = {
    "bangalore": ("bengaluru", "bangalore"),
    "bengaluru": ("bengaluru", "bangalore"),
    "bombay": ("mumbai", "bombay"),
    "mumbai": ("mumbai", "bombay"),
    "madras": ("chennai", "madras"),
    "chennai": ("chennai", "madras"),
    "calcutta": ("kolkata", "calcutta"),
    "kolkata": ("kolkata", "calcutta"),
    "gurgaon": ("gurugram", "gurgaon"),
    "gurugram": ("gurugram", "gurgaon"),
    "macbook": ("macbook", "mac book", "apple"),
    "i5": ("i5", "core i5"),
    "i7": ("i7", "core i7"),
    "i3": ("i3", "core i3"),
    "16gb": ("16gb", "16 gb"),
    "8gb": ("8gb", "8 gb"),
    "512gb": ("512gb", "512 gb"),
    "256gb": ("256gb", "256 gb"),
}


def normalize_search_text(raw) -> str:
    text = "" if raw is None else str(raw).lower()
    text = re.sub(r"[^0-9a-z\u0900-\u097f]+", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def search_tokens(query: str) -> list[str]:
    return [token for token in normalize_search_text(query).split(" ") if token]


def token_variants(token: str) -> list[str]:
    compact = token.replace(" ", "")
    aliases = ALIASES.get(token) or ALIASES.get(compact) or ()
    values = [token, compact, *aliases]
    seen = []
    for value in values:
        normalized = normalize_search_text(value)
        if normalized and normalized not in seen:
            seen.append(normalized)
    return seen


def product_search_text(product: dict, vendor: dict) -> str:
    stored = product.get("search_text")
    if stored:
        return normalize_search_text(stored)
    parts = [
        product.get("product_name"),
        product.get("brand"),
        product.get("category"),
        product.get("description"),
        product.get("processor"),
        product.get("generation"),
        product.get("ram"),
        product.get("ssd"),
        product.get("condition"),
        vendor.get("shop_name"),
        vendor.get("username"),
        vendor.get("location"),
        vendor.get("state"),
    ]
    return normalize_search_text(" ".join("" if part is None else str(part) for part in parts))


def build_search_text(product: dict, vendor: dict | None = None) -> str:
    vendor = vendor or {}
    return product_search_text({**product, "search_text": ""}, vendor)


def matches_search(product: dict, vendor: dict, query: str, search_shop: bool = True) -> bool:
    tokens = search_tokens(query)
    if not tokens:
        return True
    haystack = product_search_text(product, vendor if search_shop else {**vendor, "shop_name": "", "username": ""})
    compact = haystack.replace(" ", "")
    for token in tokens:
        if not any(variant in haystack or variant.replace(" ", "") in compact for variant in token_variants(token)):
            return False
    return True


def search_rank(product: dict, vendor: dict, query: str) -> tuple[int, int]:
    needle = normalize_search_text(query)
    name = normalize_search_text(product.get("product_name"))
    brand = normalize_search_text(product.get("brand"))
    shop = normalize_search_text(vendor.get("shop_name"))
    if name == needle:
        rank = 0
    elif brand == needle:
        rank = 1
    elif name.startswith(needle):
        rank = 2
    elif brand.startswith(needle):
        rank = 3
    elif shop == needle or shop.startswith(needle):
        rank = 4
    elif needle and needle in name:
        rank = 5
    elif needle and needle in brand:
        rank = 6
    else:
        rank = 10
    try:
        product_id = int(product.get("id") or 0)
    except (TypeError, ValueError):
        product_id = 0
    return rank, -product_id
