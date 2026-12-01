import re
from datetime import datetime
from zoneinfo import ZoneInfo


def _text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def today_ist() -> str:
    return datetime.now(ZoneInfo("Asia/Kolkata")).date().isoformat()


def money_text(raw: str) -> tuple[str, str]:
    text = _text(raw)
    if text == "":
        return "", ""
    try:
        value = float(text)
    except ValueError:
        return "", "Price must be a number."
    if value < 0:
        return "", "Price cannot be negative."
    if value.is_integer():
        return str(int(value)), ""
    return str(value), ""


def stock_date_of(product: dict) -> str:
    raw = _text(product.get("stock_date"))[:10]
    if re.fullmatch(r"\d{4}-\d{2}-\d{2}", raw):
        return raw
    created = _text(product.get("created_at")).replace("T", " ")[:10]
    if re.fullmatch(r"\d{4}-\d{2}-\d{2}", created):
        return created
    return ""


def is_new_lot(product: dict) -> bool:
    listed = stock_date_of(product)
    return listed != "" and listed == today_ist()


def valid_stock_date(raw: str) -> str:
    text = _text(raw)[:10]
    if not re.fullmatch(r"\d{4}-\d{2}-\d{2}", text):
        return ""
    try:
        datetime.strptime(text, "%Y-%m-%d")
    except ValueError:
        return ""
    return text
