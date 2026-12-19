import unittest
from unittest.mock import patch

from shorts import _format_short


class ShortsFormatTests(unittest.TestCase):
    def test_independent_short_does_not_require_a_lot(self):
        with patch("shorts._lot_available", return_value=False):
            item = _format_short(
                "12",
                {
                    "id": 12,
                    "vendor_id": 4,
                    "product_id": None,
                    "url": "https://example.com/short.mp4",
                    "caption": "Fresh stock",
                    "price_type": "lot",
                    "condition": "Grade A — Excellent",
                },
                {"shop_name": "City Laptops"},
            )
        self.assertTrue(item["independent"])
        self.assertIsNone(item["product_id"])
        self.assertEqual(item["price_type"], "lot")
        self.assertEqual(item["vendor_name"], "City Laptops")

    def test_linked_short_hides_unavailable_lot(self):
        with patch("shorts._lot_available", return_value=False):
            item = _format_short(
                "13",
                {"id": 13, "vendor_id": 4, "product_id": 88, "url": "https://example.com/lot.mp4"},
                {},
            )
        self.assertIsNone(item["product_id"])
        self.assertFalse(item["lot_available"])


if __name__ == "__main__":
    unittest.main()
