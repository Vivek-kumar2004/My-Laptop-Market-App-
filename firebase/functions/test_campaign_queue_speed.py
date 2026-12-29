import time
import unittest
from unittest.mock import patch

from official_messages import compose, process_campaign


class _Req:
    form = None
    files = None

    def __init__(self, body):
        self._body = body

    def get_json(self, silent=True):
        return self._body


class CampaignQueueSpeedTest(unittest.TestCase):
    def test_compose_queues_757_recipients_without_delivering(self):
        recipients = [{"id": index, "shop_name": f"Shop {index}"} for index in range(1, 758)]
        saved = {}

        class FakeDoc:
            def set(self, doc, merge=False):
                saved.update(doc)

            def get(self):
                return self

            def to_dict(self):
                return saved

            exists = True

        class FakeCollection:
            def document(self, _id):
                return FakeDoc()

            def where(self, *args, **kwargs):
                return self

            def limit(self, _n):
                return self

            def stream(self):
                return []

        class FakeClient:
            def collection(self, _name):
                return FakeCollection()

        body = {
            "action": "send",
            "audience": "all",
            "title": "Queue speed check",
            "body_en": "Simulated bulk recipients only.",
            "confirm_broadcast": True,
            "delivery_method": "both",
        }
        started = time.perf_counter()
        with patch("official_messages.ensure_official_account"), patch(
            "official_messages.resolve_recipients", return_value=recipients
        ), patch("official_messages.firestore.client", return_value=FakeClient()), patch(
            "official_messages.enqueue_campaign_worker"
        ) as enqueue, patch("official_messages.process_campaign") as deliver, patch(
            "moderation.audit"
        ):
            payload, status = compose(_Req(body), {"admin_id": 1, "username": "admin"})
        elapsed = time.perf_counter() - started

        self.assertEqual(200, status)
        self.assertTrue(payload["success"])
        self.assertEqual(757, payload["recipient_count"])
        self.assertEqual("queued", payload["data"]["status"])
        self.assertEqual("Campaign submitted successfully.", payload["message"])
        enqueue.assert_called_once()
        deliver.assert_not_called()
        self.assertLess(elapsed, 1.0)

    def test_duplicate_send_returns_the_existing_campaign(self):
        existing = {"id": "camp-1", "status": "queued", "recipient_count": 757, "idempotency_key": "abc"}
        body = {
            "action": "send",
            "audience": "all",
            "title": "Queue speed check",
            "body_en": "Simulated bulk recipients only.",
            "confirm_broadcast": True,
        }
        with patch("official_messages.ensure_official_account"), patch(
            "official_messages.resolve_recipients", return_value=[{"id": 22}]
        ), patch("official_messages._recent_duplicate", return_value=existing), patch(
            "official_messages.enqueue_campaign_worker"
        ) as enqueue:
            payload, status = compose(_Req(body), {"admin_id": 1, "username": "admin"})

        self.assertEqual(200, status)
        self.assertTrue(payload["duplicate"])
        self.assertEqual("camp-1", payload["data"]["id"])
        enqueue.assert_called_once_with("camp-1")

    def test_worker_processes_a_batch_and_leaves_the_rest_queued(self):
        campaign = {
            "id": "camp-batch",
            "status": "queued",
            "dealer_ids": list(range(1, 46)),
            "sent": 0,
            "failed": 0,
        }
        delivered = []

        with patch("official_messages._claim_campaign", return_value=campaign), patch(
            "official_messages.official_vendor_id", return_value=1
        ), patch("official_messages._delivery_done", return_value=False), patch(
            "official_messages._deliver_with_retry", side_effect=lambda *_args: delivered.append(_args[1]) or True
        ), patch("official_messages._campaign_progress", return_value=(40, 0, 5)), patch(
            "official_messages.firestore.client"
        ) as client, patch("official_messages.enqueue_campaign_worker") as enqueue:
            client.return_value.collection.return_value.document.return_value.set = lambda *args, **kwargs: None
            result = process_campaign("camp-batch", limit=40)

        self.assertEqual("sending", result["status"])
        self.assertEqual(5, result["remaining"])
        self.assertEqual(40, len(delivered))
        enqueue.assert_called_once_with("camp-batch")


if __name__ == "__main__":
    unittest.main()
