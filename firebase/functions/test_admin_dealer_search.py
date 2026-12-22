import unittest
from unittest.mock import patch

from admin_data import dealer_suggest, filter_dealers
from admin_mobile import dealers_payload
from official_messages import resolve_recipients


DEALERS = [
    {
        "id": 21,
        "shop_name": "Sharma Computers",
        "username": "sharma",
        "contact_person": "Rahul Sharma",
        "mobile": "9876543210",
        "email": "rahul@example.com",
        "location": "Delhi",
        "city": "",
        "state": "Delhi",
        "gstin": "07AAAAA0000A1Z5",
        "gst_verified": 1,
        "status": 1,
        "application_status": "approved",
        "created_at": "2026-12-20 10:00:00",
        "last_active": "2026-12-21 10:00:00",
        "platforms": ["ios"],
        "logo": "https://example.com/a.png",
        "stock_count": 1,
        "requirements_count": 0,
        "warning_count": 0,
        "app_version": "1.1.23",
    },
    {
        "id": 88,
        "shop_name": "A S Traders",
        "username": "astraders",
        "contact_person": "Asha Singh",
        "mobile": "9123456780",
        "email": "asha@example.com",
        "location": "Mumbai",
        "city": "",
        "state": "Maharashtra",
        "gstin": "27BBBBB0000B1Z5",
        "gst_verified": 0,
        "status": 1,
        "application_status": "approved",
        "created_at": "2026-12-21 10:00:00",
        "last_active": "2026-12-10 10:00:00",
        "platforms": ["android"],
        "logo": "https://example.com/b.png",
        "stock_count": 0,
        "requirements_count": 0,
        "warning_count": 0,
        "app_version": "1.1.23",
    },
    {
        "id": 140,
        "shop_name": "Pune Hub",
        "username": "punehub",
        "contact_person": "Kiran Patil",
        "mobile": "9988776655",
        "email": "kiran@example.com",
        "location": "",
        "city": "Pune",
        "state": "Maharashtra",
        "gstin": "",
        "gst_verified": 0,
        "status": 1,
        "application_status": "approved",
        "created_at": "2026-12-22 10:00:00",
        "last_active": "2026-12-22 09:00:00",
        "platforms": ["ios"],
        "logo": "https://example.com/c.png",
        "stock_count": 2,
        "requirements_count": 1,
        "warning_count": 0,
        "app_version": "1.1.23",
    },
]


def _snapshot():
    return {"dealers": DEALERS}


class AdminDealerSearchTests(unittest.TestCase):
    def test_search_matches_state_owner_and_historical_city(self):
        with patch("admin_data._load_snapshot", return_value=_snapshot()):
            by_state = filter_dealers({"q": "  Maharashtra  "})
            by_owner = filter_dealers({"q": "rahul sharma"})
            by_city = filter_dealers({"q": "pune"})
            by_business = filter_dealers({"q": "A S Traders"})
        self.assertEqual(sorted(row["id"] for row in by_state), [88, 140])
        self.assertEqual([row["id"] for row in by_owner], [21])
        self.assertEqual([row["id"] for row in by_city], [140])
        self.assertEqual([row["id"] for row in by_business], [88])

    def test_search_normalizes_mobile_digits(self):
        with patch("admin_data._load_snapshot", return_value=_snapshot()):
            rows = filter_dealers({"q": "98765 43210"})
        self.assertEqual([row["id"] for row in rows], [21])

    def test_dealers_payload_defaults_to_all_and_pages_the_full_set(self):
        rows = []
        for index in range(30):
            row = dict(DEALERS[index % 3])
            row["id"] = 200 + index
            rows.append(row)
        with patch("admin_mobile.filter_dealers", return_value=rows):
            first = dealers_payload({"size": "25"})
            second = dealers_payload({"page": "2", "size": "25"})
            pending = dealers_payload({"tab": "pending", "size": "25"})
        self.assertEqual(first["total"], 30)
        self.assertEqual(len(first["dealers"]), 25)
        self.assertEqual(len(second["dealers"]), 5)
        self.assertEqual(first.get("page"), 1)
        self.assertEqual(first.get("size"), 25)
        self.assertEqual(pending["total"], 0)

    def test_suggest_returns_picker_fields_for_state_search(self):
        suggest_rows = [
            {
                "id": row["id"],
                "shop_name": row["shop_name"],
                "username": row["username"],
                "contact_person": row["contact_person"],
                "mobile": row["mobile"],
                "email": row["email"],
                "location": row["location"] or row["city"],
                "state": row["state"],
                "gstin": row["gstin"],
                "gst_verified": row["gst_verified"],
                "status": row["status"],
                "logo": row["logo"],
            }
            for row in DEALERS
        ]
        with patch("admin_data._search_dealers", return_value=suggest_rows):
            payload = dealer_suggest("maharashtra")
        ids = [row["id"] for row in payload["dealers"]]
        self.assertEqual(ids, [88, 140])
        first = payload["dealers"][0]
        self.assertEqual(first["logo"], "https://example.com/b.png")
        self.assertEqual(first["gst_verified"], 0)
        self.assertEqual(first["status"], 1)
        self.assertIn("contact_person", first)

    def test_suggest_returns_every_match_beyond_the_old_cap(self):
        rows = []
        for index in range(90):
            row = dict(DEALERS[2])
            row["id"] = 300 + index
            row["shop_name"] = f"Maharashtra Shop {index}"
            rows.append(row)
        with patch("admin_data._search_dealers", return_value=rows):
            payload = dealer_suggest("maharashtra", limit=600)
        self.assertEqual(payload["total"], 90)
        self.assertEqual(len(payload["dealers"]), 90)

    def test_campaign_recipients_accept_multiple_cities_and_states(self):
        vendors = [
            {"id": 21, "shop_name": "Sharma Computers", "status": 1, "location": "Delhi", "state": "Delhi", "gst_verified": 1},
            {"id": 88, "shop_name": "A S Traders", "status": 1, "location": "Mumbai", "state": "Maharashtra", "gst_verified": 0},
            {"id": 140, "shop_name": "Pune Hub", "status": 1, "location": "Pune", "state": "Maharashtra", "gst_verified": 1},
        ]
        with patch("official_messages._vendor_rows", return_value=vendors), patch(
            "official_messages._promotional_allowed", return_value=True
        ):
            cities = resolve_recipients({"audience": "city", "city": "Mumbai,Pune"})
            states = resolve_recipients({"audience": "state", "state": "Delhi,Maharashtra", "filters": ["verified"]})
        self.assertEqual(sorted(row["id"] for row in cities), [88, 140])
        self.assertEqual(sorted(row["id"] for row in states), [21, 140])


if __name__ == "__main__":
    unittest.main()
