import unittest

from official_account import reserved_username, is_official_vendor, official_public_fields
from moderation import is_publicly_visible, DELETE_REASONS
from products_write import listing_id_for_save
from admin_content_web import delete_confirm_script, delete_notice, filter_admin_listings, listing_preview


class OfficialAccountTests(unittest.TestCase):
    def test_reserved_username_is_blocked(self):
        self.assertTrue(reserved_username("mylaptopmarket"))
        self.assertTrue(reserved_username("@MyLaptopMarket"))
        self.assertFalse(reserved_username("delhi_laptops"))

    def test_official_status_is_not_granted_by_display_name(self):
        self.assertFalse(is_official_vendor({"shop_name": "My Laptop Market", "username": "some_dealer"}))
        self.assertTrue(is_official_vendor({"is_official": 1, "account_type": "official"}))

    def test_official_badge_is_separate_from_gst(self):
        fields = official_public_fields({"is_official": 1, "gst_verified": 0})
        self.assertEqual(fields["official_verified"], 1)
        self.assertEqual(fields["account_label"], "Official Account")


class ModerationVisibilityTests(unittest.TestCase):
    def test_soft_deleted_listing_is_not_public(self):
        self.assertFalse(is_publicly_visible({"status": 1, "moderation_status": "deleted", "deleted_at": "2026-12-21"}))
        self.assertFalse(is_publicly_visible({"status": 0, "moderation_status": "hidden"}))
        self.assertTrue(is_publicly_visible({"status": 1}))

    def test_edit_keeps_original_listing_id(self):
        self.assertEqual(listing_id_for_save(44, 99), 44)

    def test_delete_reasons_include_requested_options(self):
        self.assertIn("Spam", DELETE_REASONS)
        self.assertIn("Sold or unavailable stock", DELETE_REASONS)

    def test_default_admin_list_hides_soft_deleted_posts(self):
        rows = [
            {"id": 271, "status": 1, "moderation_status": "active"},
            {"id": 270, "status": 0, "moderation_status": "deleted", "deleted_at": "2026-12-21 14:48:44"},
            {"id": 269, "status": 0, "moderation_status": "hidden"},
        ]
        visible = filter_admin_listings(rows)
        self.assertEqual([row["id"] for row in visible], [271, 269])
        deleted = filter_admin_listings(rows, "deleted")
        self.assertEqual([row["id"] for row in deleted], [270])

    def test_delete_confirm_and_notice_do_not_embed_multiline_titles(self):
        script = delete_confirm_script(270)
        notice = delete_notice(270)
        self.assertNotIn("\n", script)
        self.assertIn("listing #270", script)
        self.assertEqual(notice, "Listing #270 was removed from the marketplace.")
        preview = listing_preview("Apple MacBook Pro M5\n *A3434 – M5*\nComplete specifications " + ("x" * 80))
        self.assertNotIn("\n", preview)
        self.assertLessEqual(len(preview), 80)


if __name__ == "__main__":
    unittest.main()
