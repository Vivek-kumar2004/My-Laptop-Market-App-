import unittest
from datetime import datetime, timedelta, timezone
from unittest.mock import patch

from admin_data import date_window
from admin_notify import default_prefs, gst_copy, load_summary_config, registration_copy, support_copy


class AdminMobileHelpersTest(unittest.TestCase):
    def test_date_presets_include_requested_windows(self):
        for preset in ("today", "yesterday", "last_7", "last_15", "last_30", "this_month", "last_month", "this_year"):
            start, end = date_window(preset)
            self.assertIsNotNone(start)
            self.assertIsNotNone(end)
            self.assertLess(start, end)

    def test_all_time_has_no_window(self):
        start, end = date_window("all_time")
        self.assertIsNone(start)
        self.assertIsNone(end)

    def test_registration_copy_hides_personal_contact(self):
        title, body = registration_copy("City Laptops", "Surat")
        self.assertEqual(title, "New Dealer Registration")
        self.assertIn("City Laptops from Surat is waiting for your approval.", body)
        self.assertNotIn("@", body)

    def test_support_preview_truncates(self):
        title, body = support_copy("City Laptops", "A" * 120)
        self.assertEqual(title, "💬 City Laptops")
        self.assertTrue(body.endswith("..."))
        self.assertLessEqual(len(body), 80)

    def test_default_notification_prefs(self):
        prefs = default_prefs()
        self.assertTrue(prefs["new_registration"])
        self.assertTrue(prefs["gst_verification"])
        self.assertFalse(prefs["new_stock"])
        self.assertFalse(prefs["new_shorts"])
        self.assertTrue(prefs["daily_summary"])

    def test_gst_copy(self):
        title, body = gst_copy("City Laptops")
        self.assertEqual(title, "✅ GST Verification Required")
        self.assertIn("City Laptops", body)

    def test_daily_summary_defaults_are_safe(self):
        with patch("admin_notify.firestore") as firestore_mod:
            snap = firestore_mod.client.return_value.collection.return_value.document.return_value.get.return_value
            snap.exists = False
            snap.to_dict.return_value = {}
            config = load_summary_config()
        self.assertFalse(config["enabled"])
        self.assertEqual(config["hour_ist"], 21)
        self.assertEqual(config["timezone"], "Asia/Kolkata")


if __name__ == "__main__":
    unittest.main()
