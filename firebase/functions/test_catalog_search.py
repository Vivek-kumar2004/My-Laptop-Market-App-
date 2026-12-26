import unittest

from catalog_search import matches_search, search_rank


class CatalogSearchTests(unittest.TestCase):
    def setUp(self):
        self.vendor = {
            "shop_name": "A S Traders",
            "username": "astraders",
            "location": "Delhi",
            "state": "Delhi",
        }

    def product(self, name, brand="HP", **extra):
        row = {
            "id": extra.pop("id", 1),
            "product_name": name,
            "brand": brand,
            "category": "Laptops",
            "description": extra.pop("description", "Business laptop"),
            "processor": extra.pop("processor", "i5"),
            "generation": extra.pop("generation", "11th Gen"),
            "ram": extra.pop("ram", "8 GB"),
            "ssd": extra.pop("ssd", "512 GB"),
            "condition": extra.pop("condition", "Grade A — Excellent"),
        }
        row.update(extra)
        return row

    def test_hp_search_is_case_insensitive(self):
        rows = [
            self.product("HP EliteBook 840", id=1),
            self.product("Hp ProBook", brand="Hp", id=2),
            self.product("hp notebook", brand="hp", id=3),
            self.product("hP ZBook", brand="hP", id=4),
            self.product("Dell Latitude", brand="Dell", id=5),
        ]
        hits = [row["id"] for row in rows if matches_search(row, self.vendor, "hp")]
        self.assertEqual(hits, [1, 2, 3, 4])
        self.assertTrue(matches_search(rows[0], self.vendor, "HP"))
        self.assertTrue(matches_search(rows[1], self.vendor, "Hp"))

    def test_combined_queries_cover_city_specs_and_dealer(self):
        hp = self.product("HP EliteBook 840", ram="16 GB")
        dell = self.product("Dell Latitude", brand="Dell", processor="i7", ssd="512 GB")
        mumbai = {"shop_name": "West Shop", "username": "west", "location": "Mumbai", "state": "Maharashtra"}
        self.assertTrue(matches_search(hp, self.vendor, "hp delhi"))
        self.assertTrue(matches_search(dell, mumbai, "dell mumbai"))
        self.assertTrue(matches_search(self.product("Lenovo ThinkPad", brand="Lenovo"), self.vendor, "lenovo i5"))
        self.assertTrue(matches_search(self.product("MacBook Pro", brand="Apple", ram="16 GB"), self.vendor, "macbook 16gb"))
        self.assertTrue(matches_search(hp, self.vendor, "hp elitebook 840"))
        self.assertTrue(matches_search(hp, self.vendor, "A S Traders"))
        self.assertTrue(matches_search(dell, mumbai, "laptop maharashtra"))
        self.assertTrue(matches_search(dell, mumbai, "dell i7 512gb"))

    def test_exact_brand_ranks_ahead_of_partial_description(self):
        exact = self.product("HP EliteBook", id=2)
        partial = self.product("Office laptop", brand="Dell", description="Works like HP", id=9)
        ranked = sorted([partial, exact], key=lambda row: search_rank(row, self.vendor, "hp"))
        self.assertEqual(ranked[0]["id"], 2)
