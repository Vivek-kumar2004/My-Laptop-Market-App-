from __future__ import annotations

from cluster import resolve_rules


GENERIC = {
    "laptop",
    "laptops",
    "stock",
    "need",
    "needs",
    "required",
    "requirement",
    "unit",
    "units",
    "business",
}


def _tokens(value: str) -> set[str]:
    return {part for part in str(value or "").lower().split() if part and part not in GENERIC}


def lots_match_requirement(
    product_name: str,
    product_category: str = "",
    requirement_title: str = "",
    requirement_category: str = "",
) -> bool:
    product = resolve_rules(product_name or "", product_category or "")
    requirement = resolve_rules(requirement_title or "", requirement_category or "")
    product_key = str(product.get("cluster_key") or "").strip()
    requirement_key = str(requirement.get("cluster_key") or "").strip()
    if not product_key or not requirement_key:
        return False
    product_tokens = _tokens(product_key)
    requirement_tokens = _tokens(requirement_key)
    if len(product_tokens) < 2 or len(requirement_tokens) < 2:
        return False
    if product_key == requirement_key:
        return True
    overlap = product_tokens & requirement_tokens
    modelish = {token for token in overlap if any(ch.isdigit() for ch in token) or len(token) >= 5}
    return len(overlap) >= 2 and bool(modelish)
