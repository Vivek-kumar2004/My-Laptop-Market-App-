import unittest
from unittest.mock import MagicMock, patch

from admin_api import _vendor_row
from admin_dealer_manage import SECRET_KEYS, _safe_vendor, complete_profile, preview_update


class AdminDealerManageTest(unittest.TestCase):
    def test_vendor_row_never_returns_password_fields(self):
        row = _vendor_row(
            {
                "id": 9,
                "username": "city",
                "shop_name": "City Laptops",
                "mobile": "9999999999",
                "password": "hashed",
                "password_plain": "secret",
            }
        )
        self.assertNotIn("password", row)
        self.assertNotIn("password_plain", row)
        self.assertNotIn("pwd", row)

    def test_safe_vendor_strips_secrets(self):
        cleaned = _safe_vendor({"id": 9, "shop_name": "City", "password": "x", "password_plain": "y", "token": "z"})
        for key in SECRET_KEYS:
            self.assertNotIn(key, cleaned)
        self.assertEqual(cleaned["shop_name"], "City")

    def test_complete_profile_marks_missing_fields_and_hides_secrets(self):
        vendor = {
            "id": 44,
            "shop_name": "Test Shop",
            "username": "testshop",
            "mobile": "9000000000",
            "status": 1,
            "password": "hashed",
            "password_plain": "secret",
        }
        snap = MagicMock()
        snap.exists = True
        snap.to_dict.return_value = vendor
        snap.reference = MagicMock()
        client = MagicMock()
        client.collection.return_value.document.return_value.get.return_value = snap
        client.collection.return_value.where.return_value.stream.return_value = []
        with patch("admin_dealer_manage.firestore") as firestore_mod, patch(
            "admin_dealer_manage.dealer_records",
            return_value={"dealer": {"last_active": ""}, "products": [], "requirements": [], "shorts": [], "invoices": [], "warnings": [], "timeline": [], "official": [], "notes": []},
        ):
            firestore_mod.client.return_value = client
            payload, status = complete_profile(44)
        self.assertEqual(status, 200)
        dealer = payload["dealer"]
        self.assertEqual(dealer["email"], "Not recorded")
        self.assertEqual(dealer["whatsapp"], "Not recorded")
        self.assertNotIn("password", dealer)
        self.assertNotIn("password_plain", dealer)
        self.assertNotIn("secret", str(payload))

    def test_preview_update_only_lists_changed_fields(self):
        vendor = {"id": 44, "shop_name": "Old Name", "mobile": "9000000000", "username": "old"}
        snap = MagicMock()
        snap.exists = True
        snap.to_dict.return_value = vendor
        snap.reference = MagicMock()
        client = MagicMock()
        client.collection.return_value.document.return_value.get.return_value = snap
        with patch("admin_dealer_manage.firestore") as firestore_mod:
            firestore_mod.client.return_value = client
            payload, status = preview_update(44, {"shop_name": "New Name", "mobile": "9000000000"})
        self.assertEqual(status, 200)
        self.assertEqual(payload["changes"], [{"field": "shop_name", "previous": "Old Name", "updated": "New Name"}])
        self.assertFalse(payload["sensitive"])


if __name__ == "__main__":
    unittest.main()
