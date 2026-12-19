import unittest

from app_update import (
    compare_versions,
    decide_update,
    is_outdated,
    normalize_config,
    valid_version,
    validate_save,
)


class VersionCompareTests(unittest.TestCase):
    def test_numeric_order(self):
        self.assertEqual(compare_versions("1.1.9", "1.1.22"), -1)
        self.assertEqual(compare_versions("1.1.22", "1.1.22"), 0)
        self.assertEqual(compare_versions("1.2.0", "1.1.22"), 1)
        self.assertEqual(compare_versions("1.1", "1.1.0"), 0)

    def test_invalid_versions_are_rejected(self):
        self.assertFalse(valid_version(""))
        self.assertFalse(valid_version("1.1.22-beta"))
        self.assertFalse(valid_version("latest"))
        self.assertEqual(compare_versions("abc", "1.1.22"), 0)


class DecisionTests(unittest.TestCase):
    def test_current_version_shows_nothing(self):
        self.assertEqual(
            decide_update("1.1.22", "1.1.22", "1.0.0", False, True, False, True, "1.1.22"),
            "none",
        )

    def test_optional_when_newer_store_build_exists(self):
        self.assertEqual(
            decide_update("1.1.21", "1.1.22", "1.0.0", False, True, False, True, "1.1.22"),
            "optional",
        )

    def test_mandatory_only_when_force_and_below_minimum(self):
        self.assertEqual(
            decide_update("1.0.0", "1.1.22", "1.1.0", True, True, False, True, "1.1.22"),
            "mandatory",
        )
        self.assertEqual(
            decide_update("1.0.0", "1.1.22", "1.1.0", False, True, False, True, "1.1.22"),
            "optional",
        )

    def test_never_blocks_without_store_or_with_bad_config(self):
        self.assertEqual(
            decide_update("1.0.0", "1.1.22", "1.1.0", True, True, False, False, "1.1.22"),
            "none",
        )
        self.assertEqual(
            decide_update("1.0.0", "nope", "1.1.0", True, True, False, True, "1.1.22"),
            "none",
        )
        self.assertEqual(
            decide_update("1.0.0", "1.1.22", "1.1.0", True, True, True, True, "1.1.22"),
            "none",
        )
        self.assertEqual(
            decide_update("1.0.0", "1.1.22", "1.1.0", True, False, False, True, "1.1.22"),
            "none",
        )

    def test_store_must_offer_the_minimum_before_blocking(self):
        self.assertEqual(
            decide_update("1.0.0", "1.2.0", "1.2.0", True, True, False, True, "1.1.22"),
            "optional",
        )


class ConfigTests(unittest.TestCase):
    def test_defaults_keep_force_update_off(self):
        config = normalize_config({})
        self.assertFalse(config["android_force_update"])
        self.assertFalse(config["ios_force_update"])
        self.assertTrue(config["update_popup_enabled"])
        self.assertFalse(config["update_notification_enabled"])
        self.assertEqual(config["ios_latest_version"], "1.1.21")
        self.assertEqual(config["update_reminder_hours"], 24)

    def test_invalid_saved_versions_fall_back(self):
        config = normalize_config({"android_latest_version": "beta", "update_reminder_hours": 0})
        self.assertEqual(config["android_latest_version"], "1.1.21")
        self.assertEqual(config["update_reminder_hours"], 1)

    def test_validate_save_rejects_bad_versions(self):
        cleaned, error = validate_save({"android_latest_version": "v2"})
        self.assertIsNone(cleaned)
        self.assertIn("numeric version", error)

    def test_outdated_requires_known_versions(self):
        self.assertTrue(is_outdated("1.1.21", "1.1.22"))
        self.assertFalse(is_outdated("", "1.1.22"))
        self.assertFalse(is_outdated("1.1.22", "1.1.22"))


if __name__ == "__main__":
    unittest.main()
