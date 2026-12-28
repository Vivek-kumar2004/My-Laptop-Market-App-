import unittest
from datetime import datetime, timezone
from zoneinfo import ZoneInfo

from notification_match import lots_match_requirement
from notification_templates import render, rotate_index
from notification_engine import (
    badge_label,
    in_quiet_hours,
    next_allowed_time,
    personal_daily_copy,
    run_engagement_reminders,
    unit_label,
)


IST = ZoneInfo("Asia/Kolkata")


class TemplateTests(unittest.TestCase):
    def test_first_lot_english_and_hindi(self):
        title, body = render("first_lot", "en", variant=0)
        self.assertEqual(title, "📦 Ready to sell your stock?")
        self.assertIn("Upload your first lot", body)
        hi_title, hi_body = render("first_lot", "hi", variant=0)
        self.assertEqual(hi_title, "📦 अपना स्टॉक बेचने के लिए तैयार हैं?")
        self.assertIn("पहला लॉट", hi_body)

    def test_chat_keeps_sender_and_user_text(self):
        title, body = render(
            "chat",
            "hi",
            sender_name="Sharma Computers",
            message_preview="Are all 20 Dell Latitude laptops still available?",
        )
        self.assertEqual(title, "💬 Sharma Computers")
        self.assertEqual(body, "Are all 20 Dell Latitude laptops still available?")

    def test_new_lot_uses_per_unit_only_when_priced_that_way(self):
        title, body = render(
            "new_lot",
            "en",
            product_name="Dell Latitude 5420",
            quantity=25,
            price="₹18,500/unit",
            city="Delhi",
            per_unit=True,
        )
        self.assertEqual(title, "🔥 New Lot: Dell Latitude 5420")
        self.assertIn("25 units", body)
        self.assertIn("₹18,500/unit", body)
        _, lot_body = render(
            "new_lot",
            "en",
            product_name="Mixed lot",
            quantity=10,
            price="₹1,20,000",
            city="Pune",
            per_unit=False,
        )
        self.assertNotIn("/unit", lot_body)

    def test_hindi_new_lot_keeps_model_name(self):
        title, _ = render("new_lot", "hi", product_name="Dell Latitude 5420", quantity=25, price="₹18,500/unit", city="Delhi", per_unit=True)
        self.assertEqual(title, "🔥 नया लॉट: Dell Latitude 5420")

    def test_rotate_cycles_three_messages(self):
        self.assertEqual(rotate_index(0), 0)
        self.assertEqual(rotate_index(1), 1)
        self.assertEqual(rotate_index(2), 2)
        self.assertEqual(rotate_index(3), 0)

    def test_daily_engagement_is_personal_and_keeps_shop_name(self):
        delhi = personal_daily_copy(
            {"shop_name": "Sharma Computers", "location": "Delhi"},
            {
                "lot_count": 12,
                "requirement_count": 3,
                "match_buyers": 2,
                "match_stock": 0,
                "city_lot_count": 4,
                "unread_count": 0,
                "own_lots": 5,
            },
            "en",
        )
        mumbai = personal_daily_copy(
            {"shop_name": "Patel Systems", "location": "Mumbai"},
            {
                "lot_count": 12,
                "requirement_count": 3,
                "match_buyers": 0,
                "match_stock": 0,
                "city_lot_count": 1,
                "unread_count": 0,
                "own_lots": 2,
            },
            "en",
        )
        self.assertIsNotNone(delhi)
        self.assertIsNotNone(mumbai)
        self.assertIn("Sharma Computers", delhi[0])
        self.assertIn("Patel Systems", mumbai[0])
        self.assertNotEqual(delhi, mumbai)
        hindi = personal_daily_copy(
            {"shop_name": "Sharma Computers", "location": "Delhi"},
            {
                "lot_count": 12,
                "requirement_count": 3,
                "match_buyers": 2,
                "own_lots": 5,
            },
            "hi",
        )
        self.assertIn("Sharma Computers", hindi[0])
        self.assertIn("मेल खाती", hindi[1])

    def test_daily_engagement_skips_quiet_days(self):
        self.assertIsNone(
            personal_daily_copy(
                {"shop_name": "Sharma Computers", "location": "Delhi"},
                {"lot_count": 0, "requirement_count": 0, "unread_count": 0},
                "en",
            )
        )

    def test_engagement_reminders_wait_until_7pm_ist(self):
        from unittest.mock import patch

        morning = datetime(2026, 12, 28, 5, 30, tzinfo=timezone.utc)
        with patch("notification_engine.engagement_settings", return_value={"production_enabled": False, "test_vendor_ids": [22]}), patch(
            "notification_engine._daily_summary"
        ) as summary:
            result = run_engagement_reminders(now=morning, force=False)
        self.assertTrue(result["skipped"])
        summary.assert_not_called()

    def test_forced_engagement_test_stays_off_after_production_activation(self):
        from unittest.mock import patch

        morning = datetime(2026, 12, 28, 5, 30, tzinfo=timezone.utc)
        with patch("notification_engine.engagement_settings", return_value={"production_enabled": True, "test_vendor_ids": [22]}), patch(
            "notification_engine._daily_summary"
        ) as summary:
            result = run_engagement_reminders(now=morning, force=True)
        self.assertTrue(result["skipped"])
        summary.assert_not_called()


class MatchTests(unittest.TestCase):
    def test_matches_same_model(self):
        self.assertTrue(
            lots_match_requirement(
                product_name="Dell Latitude 5420",
                product_category="Laptops",
                requirement_title="Need 30 Dell Latitude 5420 laptops",
                requirement_category="Laptops",
            )
        )

    def test_does_not_match_on_category_alone(self):
        self.assertFalse(
            lots_match_requirement(
                product_name="HP EliteBook 840 G8",
                product_category="Laptops",
                requirement_title="Need Dell Latitude 5420",
                requirement_category="Laptops",
            )
        )

    def test_requires_enough_product_information(self):
        self.assertFalse(
            lots_match_requirement(
                product_name="Laptop",
                product_category="Laptops",
                requirement_title="Need stock",
                requirement_category="Laptops",
            )
        )


class EngineHelpersTests(unittest.TestCase):
    def test_badge_and_units(self):
        self.assertEqual(badge_label(0), "")
        self.assertEqual(badge_label(7), "7")
        self.assertEqual(badge_label(100), "99+")
        self.assertEqual(unit_label(1), "1 unit")
        self.assertEqual(unit_label(2), "2 units")

    def test_quiet_hours_ist(self):
        night = datetime(2026, 12, 18, 21, 0, tzinfo=IST)
        morning = datetime(2026, 12, 18, 8, 59, tzinfo=IST)
        day = datetime(2026, 12, 18, 11, 0, tzinfo=IST)
        self.assertTrue(in_quiet_hours(night))
        self.assertTrue(in_quiet_hours(morning))
        self.assertFalse(in_quiet_hours(day))
        nxt = next_allowed_time(night)
        self.assertEqual(nxt.astimezone(IST).hour, 9)
        self.assertEqual(nxt.astimezone(IST).day, 19)


if __name__ == "__main__":
    unittest.main()
