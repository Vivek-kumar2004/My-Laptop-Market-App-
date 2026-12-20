import unittest

from products_write import listing_id_for_save, remember_listing_request, youtube_video_for_update


class FakeReq:
    def __init__(self, form=None):
        self.form = form or {}
        self.args = {}
        self.is_json = False

    def get_json(self, silent=True):
        return None


class ListingIdempotencyTests(unittest.TestCase):
    def test_repeated_create_with_the_same_request_key_keeps_the_original_id(self):
        store = {}
        created = []

        def create():
            created.append(len(created) + 100)
            return created[-1]

        first = remember_listing_request(store, vendor_id=12, request_key="sell-1", create=create)
        second = remember_listing_request(store, vendor_id=12, request_key="sell-1", create=create)

        self.assertEqual(first, 100)
        self.assertEqual(second, 100)
        self.assertEqual(created, [100])

    def test_a_new_request_key_creates_a_separate_listing(self):
        store = {}
        ids = iter([201, 202])

        first = remember_listing_request(store, vendor_id=12, request_key="sell-a", create=lambda: next(ids))
        second = remember_listing_request(store, vendor_id=12, request_key="sell-b", create=lambda: next(ids))

        self.assertEqual(first, 201)
        self.assertEqual(second, 202)

    def test_editing_keeps_the_original_listing_id(self):
        self.assertEqual(listing_id_for_save(existing_id=55, created_id=90), 55)
        self.assertEqual(listing_id_for_save(existing_id=None, created_id=90), 90)

    def test_editing_keeps_the_linked_short_when_the_client_omits_the_video_field(self):
        existing = "https://cdn.example/clip.mp4"
        self.assertEqual(youtube_video_for_update(FakeReq({}), existing), existing)

    def test_editing_replaces_the_linked_short_when_the_client_sends_a_new_url(self):
        req = FakeReq({"youtube_video": "https://cdn.example/new.mp4"})
        self.assertEqual(youtube_video_for_update(req, "https://cdn.example/old.mp4"), "https://cdn.example/new.mp4")


if __name__ == "__main__":
    unittest.main()
