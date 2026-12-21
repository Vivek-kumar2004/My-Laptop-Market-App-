import unittest

from admin_data import date_window, paginate
from admin_layout import NAV_SECTIONS, admin_nav
from admin_warnings import CATEGORIES, LEVELS
from official_account import replies_allowed_for
from official_messages import TEMPLATES


class AdminRedesignTests(unittest.TestCase):
    def test_sidebar_keeps_existing_urls_and_new_sections(self):
        hrefs = [href for _, items in NAV_SECTIONS for href, _, _ in items]
        for required in (
            "dashboard",
            "vendor_list",
            "products",
            "requirements_list",
            "shorts",
            "official",
            "invoices",
            "inquiries",
            "app_update",
            "logout",
            "analytics",
            "gst",
            "warnings",
            "audit",
        ):
            self.assertIn(required, hrefs)

    def test_nav_markup_includes_search_and_sections(self):
        markup = admin_nav("dashboard")
        self.assertIn("globalSearchInput", markup)
        self.assertIn("Dealer management", markup)
        self.assertIn("Official Chat", markup)

    def test_warning_catalog(self):
        self.assertIn("Marketplace policy violation", CATEGORIES)
        self.assertEqual(LEVELS[0], "Friendly Reminder")
        self.assertEqual(LEVELS[-1], "Final Warning")

    def test_templates_cover_requested_support_copy(self):
        for key in (
            "welcome",
            "first_stock",
            "first_requirement",
            "complete_profile",
            "complete_gst",
            "first_warning",
            "final_warning",
            "listing_removed",
            "listing_updated",
            "new_feature",
            "app_update",
            "maintenance",
            "support_ack",
            "support_resolved",
        ):
            self.assertIn(key, TEMPLATES)
            self.assertTrue(TEMPLATES[key]["body_en"])
            self.assertTrue(TEMPLATES[key]["body_hi"])

    def test_pagination_and_date_windows(self):
        rows, total, page = paginate(list(range(60)), 2, 25)
        self.assertEqual(total, 60)
        self.assertEqual(page, 2)
        self.assertEqual(len(rows), 25)
        start, end = date_window("today")
        self.assertIsNotNone(start)
        self.assertIsNotNone(end)
        self.assertLess(start, end)

    def test_dealers_can_always_contact_official_support(self):
        self.assertTrue(replies_allowed_for(12, 680))


if __name__ == "__main__":
    unittest.main()
