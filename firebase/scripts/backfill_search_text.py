"""Backfill products.search_text for older listings.

Run only against an approved environment:
  python3 firebase/scripts/backfill_search_text.py
"""
from __future__ import annotations

import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "functions"))

from firebase_admin import firestore, initialize_app

from catalog_search import build_search_text


def main() -> None:
    initialize_app()
    client = firestore.client()
    vendors = {doc.id: (doc.to_dict() or {}) for doc in client.collection("vendors").stream()}
    updated = 0
    for doc in client.collection("products").stream():
        product = doc.to_dict() or {}
        vendor_id = str(product.get("vendor_id") or "")
        vendor = vendors.get(vendor_id) or {}
        search_text = build_search_text(product, vendor)
        if product.get("search_text") == search_text:
            continue
        doc.reference.update({"search_text": search_text})
        updated += 1
    print(f"Updated {updated} listings")


if __name__ == "__main__":
    main()
