import unittest

from messages import official_push_body


class OfficialPushPreviewTests(unittest.TestCase):
    def test_uses_actual_english_message(self):
        self.assertEqual(
            official_push_body("Please update your product images."),
            "Please update your product images.",
        )

    def test_preserves_hindi_and_emoji(self):
        self.assertEqual(
            official_push_body("कृपया उत्पाद की तस्वीरें अपडेट करें ✅"),
            "कृपया उत्पाद की तस्वीरें अपडेट करें ✅",
        )

    def test_truncates_long_messages(self):
        text = "A" * 120
        preview = official_push_body(text)
        self.assertTrue(preview.endswith("..."))
        self.assertLessEqual(len(preview), 80)

    def test_hides_preview_when_privacy_setting_is_off(self):
        self.assertEqual(
            official_push_body("Please update your product images.", hide_preview=True),
            "New message",
        )
        self.assertEqual(
            official_push_body("Please update your product images.", hide_preview=True, language="hi"),
            "नया संदेश",
        )

    def test_warning_preview_stays_private_when_hidden(self):
        self.assertEqual(
            official_push_body("GST mismatch on listing 12", hide_preview=True, warning=True),
            "Official notice",
        )

    def test_attachment_descriptions(self):
        self.assertEqual(official_push_body("", image_url="https://cdn.example/a.jpg"), "Photo")
        self.assertEqual(official_push_body("", pdf_url="https://cdn.example/a.pdf"), "PDF")
        self.assertEqual(official_push_body("", product_id=44), "Listing")


if __name__ == "__main__":
    unittest.main()
