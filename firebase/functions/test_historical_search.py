import unittest
from unittest.mock import patch

from catalog import list_products


class FakeDoc:
    def __init__(self, doc_id, data):
        self.id = doc_id
        self._data = data

    def to_dict(self):
        return dict(self._data)


class FakeCollection:
    def __init__(self, docs):
        self.docs = docs

    def stream(self):
        return list(self.docs)


class FakeClient:
    def __init__(self):
        self.vendors = FakeCollection(
            [
                FakeDoc(
                    "3",
                    {
                        "id": 3,
                        "shop_name": "A S Traders",
                        "username": "astraders",
                        "location": "Delhi",
                        "state": "Delhi",
                        "status": 1,
                        "subscription_end": "2099-01-01",
                    },
                )
            ]
        )
        self.products = FakeCollection(
            [
                FakeDoc(
                    "11",
                    {
                        "id": 11,
                        "vendor_id": 3,
                        "product_name": "HP EliteBook 840 G7",
                        "brand": "HP",
                        "category": "Laptops",
                        "description": "Office laptop",
                        "price": "24500",
                        "stock": 4,
                        "status": 1,
                        "images": [],
                    },
                ),
                FakeDoc(
                    "12",
                    {
                        "id": 12,
                        "vendor_id": 3,
                        "product_name": "HP EliteBook historical lot",
                        "brand": "HP",
                        "category": "Laptops",
                        "description": "Sold office laptop",
                        "price": "21000",
                        "stock": 0,
                        "status": 0,
                        "images": [],
                    },
                ),
            ]
        )

    def collection(self, name):
        if name == "vendors":
            return self.vendors
        if name == "products":
            return self.products
        return FakeCollection([])


class HistoricalSearchTests(unittest.TestCase):
    def test_market_list_hides_inactive_listings(self):
        with patch("catalog.firestore.client", return_value=FakeClient()):
            products, _vendors = list_products(include_vendor=True, only_active=True)
        ids = [row["id"] for row in products]
        self.assertEqual(ids, [11])

    def test_search_includes_historical_inactive_listings(self):
        with patch("catalog.firestore.client", return_value=FakeClient()):
            products, _vendors = list_products(search="hp elitebook", include_vendor=True, only_active=False)
        ids = sorted(row["id"] for row in products)
        self.assertEqual(ids, [11, 12])


if __name__ == "__main__":
    unittest.main()
