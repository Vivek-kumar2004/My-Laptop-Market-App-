import unittest
from unittest.mock import patch

from admin_official_web import notice_text
from auth import vendor_payload
from official_account import official_public_fields


class OfficialReplyNoticeTests(unittest.TestCase):
    def test_successful_send_payload_is_quoted_as_text(self):
        payload = {
            "success": True,
            "message": {
                "id": 91,
                "sender_id": 680,
                "receiver_id": 22,
                "message": "Hello",
            },
        }
        text = notice_text(payload)
        self.assertIsInstance(text, str)
        self.assertTrue(text)
        self.assertNotIn("{", text)

    def test_error_payload_keeps_readable_text(self):
        self.assertEqual(notice_text({"success": False, "message": "Message is required."}), "Message is required.")


class OfficialIdentityPayloadTests(unittest.TestCase):
    def test_official_public_fields_use_app_logo_and_tick(self):
        fields = official_public_fields({"is_official": 1, "gst_verified": 0, "logo_url": ""})
        self.assertEqual(fields["is_official"], 1)
        self.assertEqual(fields["official_verified"], 1)
        self.assertEqual(fields["account_label"], "Official Account")
        self.assertTrue(fields["contact_logo_url"].startswith("https://"))
        self.assertIn("mylaptoplogo.png", fields["contact_logo_url"])

    def test_vendor_payload_marks_official_without_gst(self):
        payload = vendor_payload(
            {
                "id": 680,
                "username": "mylaptopmarket",
                "shop_name": "My Laptop Market",
                "status": 1,
                "is_official": 1,
                "gst_verified": 0,
                "logo": "https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png",
            }
        )
        self.assertEqual(payload["is_official"], 1)
        self.assertEqual(payload["official_verified"], 1)
        self.assertEqual(payload["account_label"], "Official Account")
        self.assertFalse(payload["gst_verified"])
        self.assertIn("mylaptoplogo.png", payload["logo_url"])


class OfficialReplySideEffectTests(unittest.TestCase):
    def test_reply_succeeds_when_audit_fails_after_store(self):
        from official_messages import reply

        stored = {"success": True, "message": {"id": 12, "message": "Hi"}}
        with patch("official_messages.official_vendor_id", return_value=680), patch(
            "messages.send_official_message", return_value=(stored, 200)
        ), patch("moderation.audit", side_effect=RuntimeError("audit down")):
            payload, status = reply(22, "Hi", {"username": "admin"})
        self.assertEqual(status, 200)
        self.assertTrue(payload.get("success"))
        self.assertEqual(payload["message"]["id"], 12)


class OfficialIdempotencyTests(unittest.TestCase):
    def test_duplicate_client_message_id_returns_existing_row(self):
        from messages import existing_official_message

        existing = {"id": 44, "client_message_id": "abc-1", "message": "Hi"}
        with patch("messages._find_client_message", return_value=existing):
            row = existing_official_message(680, 22, "abc-1")
        self.assertEqual(row["id"], 44)


if __name__ == "__main__":
    unittest.main()
