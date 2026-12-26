import unittest
from unittest.mock import patch

from products_write import MAX_BYTES, stored_image_urls, upload_product_image


class FakeReq:
    def __init__(self, form=None, files=None):
        self.form = form or {}
        self.files = files
        self.args = {}
        self.is_json = False

    def get_json(self, silent=True):
        return None


class FakeUpload:
    def __init__(self, data, filename="photo.jpg", mimetype="image/jpeg"):
        self._data = data
        self.filename = filename
        self.mimetype = mimetype

    def read(self):
        return self._data


class FakeFiles:
    def __init__(self, upload):
        self.upload = upload

    def get(self, name):
        if name in {"image", "images[]", "front_image"}:
            return self.upload
        return None

    def getlist(self, name):
        return [self.upload] if self.upload else []


class ProductImageUploadTests(unittest.TestCase):
    def test_stored_urls_keep_only_this_media_host(self):
        req = FakeReq(
            {
                "image_urls": '["https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/a.jpg","https://evil.example/x.jpg"]'
            }
        )
        self.assertEqual(
            stored_image_urls(req),
            ["https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/a.jpg"],
        )

    def test_upload_rejects_photos_over_8_mb(self):
        upload = FakeUpload(b"x" * (MAX_BYTES + 1))
        req = FakeReq({"vendor_id": "3"}, FakeFiles(upload))
        with patch("products_write._vendor", return_value={"id": 3}):
            payload, status = upload_product_image(req)
        self.assertEqual(status, 422)
        self.assertIn("8 MB", payload["message"])

    def test_upload_returns_stored_url(self):
        upload = FakeUpload(b"jpeg-bytes")
        req = FakeReq({"vendor_id": "3"}, FakeFiles(upload))
        with patch("products_write._vendor", return_value={"id": 3}), patch(
            "products_write._save_image",
            return_value=("https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/media/products/a.jpg", None),
        ):
            payload, status = upload_product_image(req)
        self.assertEqual(status, 200)
        self.assertTrue(payload["status"])
        self.assertTrue(payload["data"]["url"].endswith("/a.jpg"))


if __name__ == "__main__":
    unittest.main()
