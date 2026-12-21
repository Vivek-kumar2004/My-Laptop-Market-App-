import json
import unittest
from unittest.mock import patch

from flask import Flask

from admin_official_web import official_thread_reply


class OfficialReplyHandlerTests(unittest.TestCase):
    def setUp(self):
        self.app = Flask(__name__)

    def test_json_send_does_not_500_when_message_payload_is_an_object(self):
        stored = {
            "success": True,
            "message": {"id": 91, "sender_id": 680, "receiver_id": 22, "message": "Hello"},
        }
        with self.app.test_request_context(
            "/admin/official/inbox/22",
            method="POST",
            data={"message": "Hello", "ajax": "1", "client_message_id": "cid-1"},
            headers={"Accept": "application/json"},
        ) as ctx:
            with patch("admin_official_web._need", return_value=None), patch(
                "admin_official_web._admin", return_value={"username": "admin"}
            ), patch("admin_official_web.reply", return_value=(stored, 200)):
                response = official_thread_reply(ctx.request, 22)
        self.assertEqual(response.status_code, 200)
        body = json.loads(response.get_data(as_text=True))
        self.assertTrue(body["success"])
        self.assertEqual(body["message"], "Message sent.")
        self.assertEqual(body["data"]["id"], 91)

    def test_html_redirect_quotes_text_instead_of_message_object(self):
        stored = {
            "success": True,
            "message": {"id": 91, "sender_id": 680, "receiver_id": 22, "message": "Hello"},
        }
        with self.app.test_request_context(
            "/admin/official/inbox/22",
            method="POST",
            data={"message": "Hello"},
        ) as ctx:
            with patch("admin_official_web._need", return_value=None), patch(
                "admin_official_web._admin", return_value={"username": "admin"}
            ), patch("admin_official_web.reply", return_value=(stored, 200)):
                response = official_thread_reply(ctx.request, 22)
        self.assertEqual(response.status_code, 302)
        location = response.headers.get("Location") or ""
        self.assertIn("notice=Message%20sent.", location)
        self.assertNotIn("sender_id", location)


if __name__ == "__main__":
    unittest.main()
