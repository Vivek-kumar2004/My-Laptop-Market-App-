import unittest

from products_write import (
    IMAGE_REQUIRED_MESSAGE,
    add_product,
    listing_requires_images,
    product_image_count,
)


class FakeFiles:
    def getlist(self, name):
        return []

    def get(self, name):
        return None


class FakeReq:
    def __init__(self, form):
        self.form = form
        self.files = FakeFiles()
        self.args = {}
        self.is_json = False

    def get_json(self, silent=True):
        return None


class StockImageRequirementTests(unittest.TestCase):
    def test_new_listing_without_images_is_rejected(self):
        self.assertEqual(product_image_count([], ""), 0)
        self.assertTrue(listing_requires_images(status=1, images=[], front=""))

    def test_stock_sheet_or_video_does_not_count_as_an_image(self):
        self.assertEqual(product_image_count([], "", sheet=True, video="https://example/video.mp4"), 0)
        self.assertTrue(listing_requires_images(status=1, images=[], front="", sheet=True, video="clip.mp4"))

    def test_one_product_image_or_front_photo_satisfies_requirement(self):
        self.assertEqual(product_image_count(["https://cdn/a.jpg"], ""), 1)
        self.assertEqual(product_image_count([], "https://cdn/front.jpg"), 1)
        self.assertFalse(listing_requires_images(status=1, images=["https://cdn/a.jpg"], front=""))
        self.assertFalse(listing_requires_images(status=1, images=[], front="https://cdn/front.jpg"))

    def test_edit_cannot_remove_every_image_from_an_active_listing(self):
        self.assertTrue(listing_requires_images(status=1, images=[], front=""))

    def test_sold_or_historical_imageless_listing_is_not_deleted_by_status_change(self):
        self.assertFalse(listing_requires_images(status=0, images=[], front=""))

    def test_required_message_matches_apps(self):
        self.assertEqual(IMAGE_REQUIRED_MESSAGE, "Please upload at least one product image to continue.")

    def test_add_product_rejects_listing_without_images_before_save(self):
        payload, status = add_product(
            FakeReq(
                {
                    "vendor_id": "3",
                    "product_name": "HP EliteBook",
                    "category": "Laptops",
                    "description": "Office laptops",
                    "price": "24500",
                    "stock": "4",
                    "stock_sheet": "sheet.xlsx",
                    "youtube_video": "clip.mp4",
                }
            )
        )
        self.assertEqual(status, 422)
        self.assertEqual(payload["message"], IMAGE_REQUIRED_MESSAGE)


if __name__ == "__main__":
    unittest.main()
