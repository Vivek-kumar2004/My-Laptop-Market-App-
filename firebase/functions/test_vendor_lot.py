import unittest

from vendor_search import lot_markup
from vendor_shell import render_shell


SAMPLE = {
    "id": 340,
    "vendor_id": 12,
    "product_name": "Samsung sata ssd used 96% health",
    "category": "Accessories & Parts",
    "description": "used 96% Samsung ssd",
    "price": "24500",
    "original_price": "40000",
    "stock": 1,
    "stock_date": "2026-12-26",
    "is_new": True,
    "brand": "Samsung",
    "condition": "Used",
    "vendor_name": "Akshay Computers",
    "vendor_location": "Mumbai",
    "vendor_number": "9757195066",
    "vendor_logo_url": "https://example.com/logo.png",
    "vendor_shop_trusted": True,
    "image_urls": ["https://example.com/ssd.jpg"],
    "has_stock_sheet": True,
}


class VendorLotTest(unittest.TestCase):
    def test_lot_markup_uses_dealer_shell_details(self):
        html = lot_markup(SAMPLE, viewer=7, has_sheet=True)
        self.assertIn("Samsung sata ssd used 96% health", html)
        self.assertIn("₹24,500", html)
        self.assertIn("₹40,000", html)
        self.assertIn("1 unit", html)
        self.assertIn("Added 26 Dec 2026", html)
        self.assertIn("Akshay Computers", html)
        self.assertIn("Call dealer", html)
        self.assertIn("Message dealer", html)
        self.assertIn("/api/vendor/stock-sheet/340", html)
        self.assertIn("/api/vendor/search_products", html)
        self.assertNotIn("product.html?id=340", html)
        self.assertNotIn("adminlte", html.lower())

    def test_own_lot_offers_edit_instead_of_message(self):
        html = lot_markup(SAMPLE, viewer=12, has_sheet=False)
        self.assertIn("/api/vendor/product_edit/340", html)
        self.assertNotIn("Message dealer", html)

    def test_lot_route_marks_market_in_the_shell(self):
        page = render_shell(
            title="Stock",
            body="<h1>Stock</h1>",
            shop="North Hub",
            logo="https://example.com/logo.png",
            current="/vendor/lot/340",
            unread=0,
            warning="",
            extra_scripts="",
            search="",
        )
        self.assertIn('data-screen="market"', page)
        self.assertIn('href="/api/vendor/search_products" aria-current="page"', page)


if __name__ == "__main__":
    unittest.main()
