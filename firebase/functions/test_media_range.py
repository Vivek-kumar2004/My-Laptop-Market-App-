import unittest

from products_write import normalize_price_type, parse_byte_range


class MediaRangeTests(unittest.TestCase):
    def test_open_ended_and_closed_ranges(self):
        self.assertEqual(parse_byte_range("bytes=0-99", 1000), (0, 99))
        self.assertEqual(parse_byte_range("bytes=100-", 1000), (100, 999))
        self.assertEqual(parse_byte_range("bytes=0-5000", 1000), (0, 999))

    def test_suffix_range_uses_the_end_of_the_file(self):
        self.assertEqual(parse_byte_range("bytes=-200", 1000), (800, 999))

    def test_invalid_ranges_are_rejected(self):
        self.assertEqual(parse_byte_range("bytes=1000-1001", 1000), "invalid")
        self.assertEqual(parse_byte_range("bytes=-0", 1000), "invalid")
        self.assertIsNone(parse_byte_range("", 1000))

    def test_price_type_normalizes_unit_and_lot(self):
        self.assertEqual(normalize_price_type("Total Lot Price"), None)
        self.assertEqual(normalize_price_type("lot"), "lot")
        self.assertEqual(normalize_price_type("unit"), "unit")
        self.assertEqual(normalize_price_type(""), None)


if __name__ == "__main__":
    unittest.main()
