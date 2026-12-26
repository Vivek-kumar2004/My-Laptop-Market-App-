import unittest
from unittest.mock import patch

from products_write import MAX_TITLE_WORDS, title_problem


class ListingSaveSpeedTests(unittest.TestCase):
    def test_title_limit_is_ten_words(self):
        self.assertEqual(10, MAX_TITLE_WORDS)
        ten = " ".join(f"word{i}" for i in range(10))
        eleven = " ".join(f"word{i}" for i in range(11))
        self.assertEqual("", title_problem(ten))
        self.assertEqual("Product name cannot exceed 10 words.", title_problem(eleven))

    def test_add_product_queues_notifications_instead_of_waiting(self):
        from products_write import add_product

        class Req:
            form = {
                "vendor_id": "12",
                "product_name": "uys",
                "category": "Laptops",
                "description": "test lot",
                "price": "11",
                "stock": "50",
                "client_request_id": "sell-uys",
            }
            files = None
            args = {}
            headers = {}
            is_json = False

            def get_json(self, silent=True):
                return None

        saved = {}

        class FakeDoc:
            def set(self, doc):
                saved.update(doc)

        class FakeCollection:
            def document(self, _id):
                return FakeDoc()

        class FakeClient:
            def collection(self, _name):
                return FakeCollection()

        with patch("products_write._vendor", return_value={"id": 12}), patch(
            "products_write._claim_listing_request", return_value=None
        ), patch("products_write._uploads", return_value=[]), patch(
            "products_write._front_upload_present", return_value=True
        ), patch("products_write._store_front", return_value=("front.jpg", None)), patch(
            "products_write.stored_image_urls", return_value=[]
        ), patch("products_write._next_product_id", return_value=501), patch(
            "products_write._store_listing_request"
        ), patch("products_write.firestore.client", return_value=FakeClient()), patch(
            "products_write.queue_product_notification"
        ) as queued, patch("alerts.product_posted") as posted:
            payload, status = add_product(Req())

        self.assertEqual(200, status)
        self.assertTrue(payload["status"])
        self.assertEqual(501, payload["data"]["id"])
        queued.assert_called_once()
        posted.assert_not_called()
        self.assertEqual("uys", saved.get("product_name"))


if __name__ == "__main__":
    unittest.main()
