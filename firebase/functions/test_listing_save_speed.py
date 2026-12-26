import unittest
from unittest.mock import patch

from products_write import MAX_TITLE_WORDS, title_problem


class ListingSaveSpeedTests(unittest.TestCase):
    def test_existing_clients_can_still_save_longer_titles(self):
        eleven = " ".join(f"word{i}" for i in range(11))
        self.assertEqual("", title_problem(eleven))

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
        ) as queued, patch("products_write.enqueue_listing_notification_worker"), patch(
            "alerts.product_posted"
        ) as posted:
            payload, status = add_product(Req())

        self.assertEqual(200, status)
        self.assertTrue(payload["status"])
        self.assertEqual(501, payload["data"]["id"])
        queued.assert_called_once()
        posted.assert_not_called()
        self.assertEqual("uys", saved.get("product_name"))

    def test_add_product_accepts_already_uploaded_image_urls(self):
        from products_write import add_product

        class Req:
            form = {
                "vendor_id": "12",
                "product_name": "uys",
                "category": "Laptops",
                "description": "test lot",
                "price": "11",
                "stock": "50",
                "client_request_id": "sell-urls",
                "image_urls": '["https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/a.jpg"]',
                "front_image_url": "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/front.jpg",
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
            "products_write._front_upload_present", return_value=False
        ), patch("products_write._next_product_id", return_value=777), patch(
            "products_write._store_listing_request"
        ), patch("products_write.firestore.client", return_value=FakeClient()), patch(
            "products_write.queue_product_notification"
        ), patch("products_write.enqueue_listing_notification_worker"), patch(
            "products_write._save_image"
        ) as save_image:
            payload, status = add_product(Req())

        self.assertEqual(200, status)
        self.assertEqual(777, payload["data"]["id"])
        self.assertEqual(
            ["https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/a.jpg"],
            saved.get("images"),
        )
        self.assertEqual(
            "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/front.jpg",
            saved.get("front_image"),
        )
        save_image.assert_not_called()

    def test_notification_job_claim_allows_only_one_worker(self):
        from products_write import claim_listing_notification_job

        store = {"501": {"state": "queued"}}
        self.assertTrue(claim_listing_notification_job(store, "501"))
        self.assertFalse(claim_listing_notification_job(store, "501"))
        self.assertEqual("sending", store["501"]["state"])

    def test_add_product_enqueues_background_worker(self):
        from products_write import add_product

        class Req:
            form = {
                "vendor_id": "12",
                "product_name": "uys",
                "category": "Laptops",
                "description": "test lot",
                "price": "11",
                "stock": "50",
                "client_request_id": "sell-worker",
            }
            files = None
            args = {}
            headers = {}
            is_json = False

            def get_json(self, silent=True):
                return None

        class FakeDoc:
            def set(self, doc):
                return None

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
        ), patch("products_write._next_product_id", return_value=502), patch(
            "products_write._store_listing_request"
        ), patch("products_write.firestore.client", return_value=FakeClient()), patch(
            "products_write.queue_product_notification"
        ), patch("products_write.enqueue_listing_notification_worker") as enqueue, patch(
            "alerts.product_posted"
        ) as posted:
            payload, status = add_product(Req())

        self.assertEqual(200, status)
        self.assertEqual(502, payload["data"]["id"])
        enqueue.assert_called_once()
        posted.assert_not_called()

    def test_failed_notification_delivery_returns_job_to_queue(self):
        from products_write import deliver_listing_notification

        updates = []

        class FakeDoc:
            def set(self, doc, merge=False):
                updates.append(doc)

            def get(self):
                class Snap:
                    exists = True

                    def to_dict(self_inner):
                        return {"id": 501, "vendor_id": 12, "product_name": "uys", "status": 1}

                return Snap()

        class FakeCollection:
            def document(self, _id):
                return FakeDoc()

        class FakeClient:
            def collection(self, _name):
                return FakeCollection()

        with patch("products_write.firestore.client", return_value=FakeClient()), patch(
            "notification_engine.notify_new_lot", side_effect=RuntimeError("fanout failed")
        ):
            deliver_listing_notification(12, "uys", 501, 1)

        self.assertEqual("queued", updates[-1]["state"])


if __name__ == "__main__":
    unittest.main()
