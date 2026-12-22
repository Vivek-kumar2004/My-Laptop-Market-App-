import unittest
from unittest.mock import MagicMock, patch

from admin_api import _vendor_row
from admin_data import dealer_suggest
from admin_dealer_manage import SECRET_KEYS, _safe_vendor, complete_profile, preview_update


class AdminDealerManageTest(unittest.TestCase):
    def test_vendor_row_returns_viewable_password_and_hides_hash(self):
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
        self.assertEqual(row["password_plain"], "secret")
        self.assertNotIn("pwd", row)

    def test_safe_vendor_strips_secrets(self):
        cleaned = _safe_vendor({"id": 9, "shop_name": "City", "password": "x", "password_plain": "y", "token": "z"})
        self.assertNotIn("password", cleaned)
        self.assertNotIn("token", cleaned)
        self.assertEqual(cleaned["shop_name"], "City")

    def test_complete_profile_marks_missing_fields_and_returns_viewable_password(self):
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
        self.assertEqual(dealer["password_plain"], "secret")
        self.assertTrue(dealer["password_available"])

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

    def test_dealer_suggest_matches_name_number_and_city(self):
        rows = [
            {"id": 1, "shop_name": "Ayush Computer", "username": "ayush", "mobile": "9937790432", "email": "", "location": "Bhubaneswar", "state": "Odisha"},
            {"id": 2, "shop_name": "City Laptops", "username": "city", "mobile": "9000000000", "email": "", "location": "Surat", "state": "Gujarat"},
        ]
        with patch("admin_data._search_dealers", return_value=rows):
            by_letter = dealer_suggest("a")
            by_city = dealer_suggest("surat")
            by_mobile = dealer_suggest("99377")
        names = [row["shop_name"] for row in by_letter["dealers"]]
        self.assertIn("Ayush Computer", names)
        self.assertIn("City Laptops", names)
        self.assertEqual([row["id"] for row in by_city["dealers"]], [2])
        self.assertEqual([row["id"] for row in by_mobile["dealers"]], [1])

    def test_campaign_composer_searches_dealers_instead_of_ids(self):
        from admin_campaign_web import composer_page

        req = type("Req", (), {"args": {}, "cookies": {}, "headers": {}, "method": "GET"})()
        with patch("admin_campaign_web._need", return_value=None), patch(
            "admin_campaign_web.admin_page", side_effect=lambda title, body, active: body
        ):
            markup = composer_page(req).get_data(as_text=True) if hasattr(composer_page(req), "get_data") else str(composer_page(req))
        self.assertIn("Search by dealer name, business, mobile, city or state", markup)
        self.assertIn("/dealers/suggest?q=", markup)
        self.assertIn("Step 1 of 5", markup)
        self.assertNotIn("Dealer IDs, comma separated", markup)


if __name__ == "__main__":
    unittest.main()
