import unittest
from datetime import datetime, timedelta, timezone
from unittest.mock import patch

from admin_data import date_window, previous_window
from admin_mobile import dealer_display_name
from admin_notify import default_prefs, gst_copy, load_summary_config, notify_registration, registration_copy, support_copy


class AdminMobileHelpersTest(unittest.TestCase):
    def test_date_presets_include_requested_windows(self):
        for preset in ("today", "yesterday", "last_7", "last_15", "last_30", "this_week", "last_week", "this_month", "last_month", "this_year"):
            start, end = date_window(preset)
            self.assertIsNotNone(start)
            self.assertIsNotNone(end)
            self.assertLess(start, end)

    def test_today_and_yesterday_are_different_windows(self):
        today_start, today_end = date_window("today")
        yesterday_start, yesterday_end = date_window("yesterday")
        self.assertEqual(yesterday_end, today_start)
        self.assertLess(yesterday_start, yesterday_end)
        self.assertLess(today_start, today_end)
        self.assertNotEqual((today_start, today_end), (yesterday_start, yesterday_end))

    def test_custom_range_uses_kolkata_calendar_days(self):
        start, end = date_window("custom", "2026-12-21", "2026-12-21")
        self.assertEqual(start.strftime("%Y-%m-%d %H:%M:%S"), "2026-12-20 18:30:00")
        self.assertEqual(end.strftime("%Y-%m-%d %H:%M:%S"), "2026-12-21 18:30:00")

    def test_previous_window_matches_selected_span(self):
        start, end = date_window("yesterday")
        prev_start, prev_end = previous_window("yesterday")
        self.assertEqual(prev_end, start)
        self.assertEqual(end - start, prev_end - prev_start)

    def test_all_time_has_no_window(self):
        start, end = date_window("all_time")
        self.assertIsNone(start)
        self.assertIsNone(end)

    def test_registration_copy_hides_personal_contact(self):
        title, body = registration_copy("City Laptops", "Surat")
        self.assertEqual(title, "New Dealer Registered")
        self.assertIn("City Laptops from Surat has joined My Laptop Market.", body)
        self.assertNotIn("@", body)
        self.assertNotIn("approval", body.lower())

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

    def test_incomplete_pending_dealer_still_has_a_display_name(self):
        self.assertEqual(dealer_display_name({"id": 91, "shop_name": "", "username": "newshop"}), "newshop")
        self.assertEqual(dealer_display_name({"id": 92, "email": "owner@example.com"}), "owner@example.com")
        self.assertEqual(dealer_display_name({"id": 93}), "Dealer #93")

    def test_registration_notice_fires_for_successful_signup(self):
        with patch("admin_notify.notify_event") as notify_event:
            notify_registration(12, "City Laptops", "Surat", awaiting_approval=False)
            notify_event.assert_called_once()
            self.assertEqual(notify_event.call_args.args[0], "vendor-register-12")
            self.assertEqual(notify_event.call_args.args[1], "vendor_register")
            self.assertEqual(notify_event.call_args.args[2], "New Dealer Registered")
            self.assertEqual(notify_event.call_args.args[3], "City Laptops from Surat has joined My Laptop Market.")
            self.assertEqual(notify_event.call_args.kwargs["extra"]["route"], "dealer_profile")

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
