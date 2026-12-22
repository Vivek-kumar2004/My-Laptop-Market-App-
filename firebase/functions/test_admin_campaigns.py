import unittest

from admin_campaigns import ACTION_BUTTONS, AUDIENCE_FILTERS, CAMPAIGN_TYPES, catalog
from official_messages import TEMPLATES, _promotional_allowed


class AdminCampaignHelpersTest(unittest.TestCase):
    def test_catalog_includes_required_campaign_types(self):
        labels = {label for _, label in CAMPAIGN_TYPES}
        self.assertIn("General Announcement", labels)
        self.assertIn("Promotional Offer", labels)
        self.assertIn("Inactive Dealer Reminder", labels)
        self.assertIn("Custom Message", labels)

    def test_audience_filters_include_requested_targets(self):
        keys = {key for key, _ in AUDIENCE_FILTERS}
        for key in ("all", "never_shorts", "inactive_15", "outdated", "registered_today"):
            self.assertIn(key, keys)

    def test_action_buttons_have_safe_links(self):
        self.assertTrue(ACTION_BUTTONS["Update Now"].startswith("mylaptopmarket://"))
        self.assertTrue(ACTION_BUTTONS["Explore Market"].startswith("mylaptopmarket://"))
        self.assertTrue(ACTION_BUTTONS["Learn More"].startswith("https://"))

    def test_ready_made_templates_exist_in_english_and_hindi(self):
        for key in ("discover_features", "app_update", "stock_reminder", "shorts_promotion", "inactive_dealer"):
            self.assertTrue(TEMPLATES[key]["body_en"])
            self.assertTrue(TEMPLATES[key]["body_hi"])

    def test_promotional_opt_out_is_respected(self):
        self.assertFalse(_promotional_allowed({"promotional_opt_out": True, "status": 1}, "promotional"))
        self.assertFalse(_promotional_allowed({"notification_prefs": {"promotional": False}}, "promotional"))
        self.assertTrue(_promotional_allowed({"notification_prefs": {"promotional": False}}, "maintenance"))

    def test_catalog_marks_official_identity(self):
        payload = catalog()
        self.assertTrue(payload["official"]["verified"])
        self.assertEqual(payload["official"]["label"], "Official Account")
        self.assertEqual(payload["timezone"], "Asia/Kolkata")


if __name__ == "__main__":
    unittest.main()
