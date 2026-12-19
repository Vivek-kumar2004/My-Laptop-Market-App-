import unittest

from catalog import format_product


class CatalogFieldTests(unittest.TestCase):
    def test_stock_fields_are_returned_for_ssd_condition_and_price_type(self):
        item = format_product(
            {
                "id": 9,
                "vendor_id": 3,
                "product_name": "Dell Latitude lot",
                "category": "Laptops",
                "description": "Office laptops",
                "price": "18500",
                "stock": 12,
                "status": 1,
                "images": [],
                "ssd": "256 GB",
                "condition": "Grade B — Good",
                "price_type": "lot",
            },
            {"shop_name": "Test Shop", "status": 1},
            include_vendor=True,
        )
        self.assertEqual(item["ssd"], "256 GB")
        self.assertEqual(item["condition"], "Grade B — Good")
        self.assertEqual(item["price_type"], "lot")

    def test_processor_ram_generation_and_min_order_are_returned(self):
        item = format_product(
            {
                "id": 11,
                "vendor_id": 3,
                "product_name": "HP EliteBook",
                "category": "Laptops",
                "description": "Office laptops",
                "price": "24500",
                "stock": 20,
                "status": 1,
                "images": ["a.jpg"],
                "processor": "Intel Core i5",
                "generation": "11th Gen",
                "ram": "8 GB",
                "ssd": "256 GB",
                "condition": "Grade A — Excellent",
                "min_order": 5,
            },
            {"shop_name": "Test Shop", "status": 1},
            include_vendor=True,
        )
        self.assertEqual(item["processor"], "Intel Core i5")
        self.assertEqual(item["generation"], "11th Gen")
        self.assertEqual(item["ram"], "8 GB")
        self.assertEqual(item["ssd"], "256 GB")
        self.assertEqual(item["condition"], "Grade A — Excellent")
        self.assertEqual(item["min_order"], 5)

    def test_stock_without_images_keeps_empty_gallery_and_fallback_cover(self):
        item = format_product(
            {
                "id": 10,
                "vendor_id": 3,
                "product_name": "HP EliteBook",
                "category": "Laptops",
                "description": "No photos yet",
                "price": "22000",
                "stock": 4,
                "status": 1,
                "images": [],
            },
            {"shop_name": "Test Shop", "status": 1},
            include_vendor=True,
        )
        self.assertEqual(item["image_urls"], [])
        self.assertIn("no-product.svg", item["main_image"])
        self.assertEqual(item["ssd"], "")
        self.assertEqual(item["price_type"], "")


if __name__ == "__main__":
    unittest.main()
