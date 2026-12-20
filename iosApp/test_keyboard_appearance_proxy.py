import pathlib
import unittest


ROOT = pathlib.Path(__file__).resolve().parent


class KeyboardAppearanceProxyTests(unittest.TestCase):
    def test_ios_host_does_not_set_keyboard_appearance_through_uiappearance(self):
        source = (ROOT / "iosApp" / "iOSApp.swift").read_text()
        self.assertNotIn(
            "appearance().keyboardAppearance",
            source,
            "UIAppearance keyboardAppearance crashes the keyboard assistant UITextView on iOS 26.",
        )


if __name__ == "__main__":
    unittest.main()
