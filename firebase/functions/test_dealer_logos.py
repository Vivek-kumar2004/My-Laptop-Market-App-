import unittest

from auth import uploaded_dealer_logo_url, vendor_payload


class DealerLogoTests(unittest.TestCase):
    def test_missing_logo_stays_empty(self):
        self.assertEqual(uploaded_dealer_logo_url(""), "")
        self.assertEqual(uploaded_dealer_logo_url(None), "")

    def test_placeholder_logos_are_removed(self):
        self.assertEqual(
            uploaded_dealer_logo_url("https://storage.googleapis.com/mylaptopmarket-app-web/images/refurbit-logo.jpg"),
            "",
        )
        self.assertEqual(
            uploaded_dealer_logo_url("https://storage.googleapis.com/mylaptopmarket-app-web/images/mylaptoplogo.png"),
            "",
        )

    def test_uploaded_logo_is_kept(self):
        url = "https://mylaptopmarket.com/mylaptop/assets/uploads/vendors/vendor_1.jpg"
        self.assertEqual(uploaded_dealer_logo_url(url), url)

    def test_profile_payload_does_not_invent_a_logo(self):
        payload = vendor_payload({"id": 9, "shop_name": "Test Shop", "username": "testshop", "status": 1})
        self.assertFalse(payload.get("logo_url"))


if __name__ == "__main__":
    unittest.main()
