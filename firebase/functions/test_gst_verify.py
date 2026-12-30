import unittest

from gst_verify import (
    SUCCESS_MESSAGE,
    apply_gst,
    batch_verify,
    check_gstin,
    classify,
    names_match,
    valid_gstin,
)


ACTIVE = {
    "gstin": "07DIBPM1446L1Z5",
    "legal_name": "FAIZ MALIK",
    "trade_name": "My Laptop Market",
    "status": "Active",
    "state": "Delhi",
}


def _lookup(details=None, found=True, ok=True, unavailable=False):
    def inner(_gstin):
        if unavailable:
            return {"ok": False, "found": False, "unavailable": True, "message": "busy"}
        if not found:
            return {"ok": True, "found": False, "unavailable": False, "message": "This GSTIN is not registered."}
        return {"ok": ok, "found": True, "unavailable": False, "details": details or dict(ACTIVE)}

    return inner


class GstVerifyTest(unittest.TestCase):
    def test_checksum_rejects_format_only_guesses(self):
        self.assertTrue(valid_gstin("07DIBPM1446L1Z5"))
        self.assertFalse(valid_gstin("07AAAAA0000A1Z5"))
        self.assertFalse(valid_gstin("27BBBBB0000B1Z5"))

    def test_names_match_trade_or_legal(self):
        self.assertTrue(names_match("My Laptop Market", "FAIZ MALIK", "My Laptop Market"))
        self.assertTrue(names_match("Faiz Malik", "FAIZ MALIK", ""))
        self.assertFalse(names_match("City Laptops", "FAIZ MALIK", "My Laptop Market"))

    def test_active_matching_profile_is_verified(self):
        result = classify("07DIBPM1446L1Z5", "My Laptop Market", "Delhi", lookup=_lookup())
        self.assertEqual(result["state"], "verified")
        self.assertTrue(result["verified"])
        self.assertEqual(result["message"], SUCCESS_MESSAGE)

    def test_format_valid_without_registry_is_not_verified(self):
        result = classify("07DIBPM1446L1Z5", "My Laptop Market", "Delhi", lookup=_lookup(found=False))
        self.assertEqual(result["state"], "invalid")
        self.assertFalse(result["verified"])

    def test_contact_person_can_match_legal_name(self):
        result = classify(
            "07DIBPM1446L1Z5",
            "My Laptop Market",
            "Delhi",
            "Faiz Malik",
            lookup=_lookup(dict(ACTIVE, trade_name="")),
        )
        self.assertEqual(result["state"], "verified")

    def test_mismatch_needs_review(self):
        result = classify("07DIBPM1446L1Z5", "City Laptops", "Delhi", lookup=_lookup())
        self.assertEqual(result["state"], "needs_review")
        self.assertFalse(result["verified"])

    def test_inactive_is_invalid(self):
        details = dict(ACTIVE, status="Cancelled")
        result = classify("07DIBPM1446L1Z5", "My Laptop Market", "Delhi", lookup=_lookup(details))
        self.assertEqual(result["state"], "invalid")
        self.assertFalse(result["verified"])

    def test_unavailable_is_retryable(self):
        result = classify("07DIBPM1446L1Z5", "My Laptop Market", "Delhi", lookup=_lookup(unavailable=True))
        self.assertEqual(result["state"], "unavailable")
        self.assertFalse(result["verified"])

    def test_check_gstin_duplicate(self):
        payload = check_gstin(
            "07DIBPM1446L1Z5",
            "My Laptop Market",
            "Delhi",
            lookup=_lookup(),
            taken_fn=lambda *_: True,
        )
        self.assertFalse(payload["verified"])
        self.assertIn("already used", payload["message"])

    def test_apply_gst_saves_unavailable_without_badge(self):
        vendor = {"id": 9, "shop_name": "My Laptop Market", "state": "Delhi"}
        error = apply_gst(
            vendor,
            "07DIBPM1446L1Z5",
            force=True,
            lookup=_lookup(unavailable=True),
            claim_fn=lambda *_: "ok",
            release_fn=lambda *_: None,
        )
        self.assertIsNone(error)
        self.assertEqual(vendor["gst_verification_state"], "unavailable")
        self.assertEqual(int(vendor["gst_verified"]), 0)
        self.assertTrue(vendor.get("gst_retry_at"))

    def test_batch_only_approves_matching_active_gstins(self):
        rows = [
            {"id": 1, "shop_name": "My Laptop Market", "state": "Delhi", "gstin": "07DIBPM1446L1Z5", "gst_verified": 0},
            {"id": 2, "shop_name": "City Laptops", "state": "Delhi", "gstin": "07DIBPM1446L1Z5", "gst_verified": 0},
            {"id": 3, "shop_name": "No GST", "state": "Delhi", "gstin": "", "gst_verified": 0},
        ]
        summary = batch_verify(rows, lookup=_lookup(), limit=10)
        self.assertEqual(len(summary["approved"]), 1)
        self.assertEqual(summary["approved"][0]["id"], 1)
        self.assertEqual(len(summary["needs_review"]), 1)
        self.assertEqual(int(rows[0]["gst_verified"]), 1)
        self.assertEqual(int(rows[1]["gst_verified"]), 0)

    def test_lookup_failure_never_marks_verified(self):
        result = classify("07DIBPM1446L1Z5", "Faiz Malik", "Delhi", lookup=_lookup(unavailable=True))
        self.assertFalse(result["verified"])
        self.assertEqual(result["state"], "unavailable")

    def test_cancelled_gst_is_invalid_not_verified(self):
        details = dict(ACTIVE, status="Cancelled", legal_name="RAJKUMAR KAUSHIK", trade_name="")
        result = classify("23ESJPK9554A1ZQ", "Kaushik Pc", "Madhya Pradesh", lookup=_lookup(details))
        self.assertEqual(result["state"], "invalid")
        self.assertFalse(result["verified"])
        self.assertIn("Cancelled", result["message"])

    def test_published_app_tick_only_after_verified_payload(self):
        mismatch = classify("07DIBPM1446L1Z5", "City Laptops", "Delhi", lookup=_lookup())
        payload = _published_payload(mismatch)
        self.assertFalse(_published_shows_tick(payload))
        verified = classify("07DIBPM1446L1Z5", "My Laptop Market", "Delhi", lookup=_lookup())
        payload = _published_payload(verified)
        self.assertTrue(_published_shows_tick(payload))
        self.assertEqual(payload["gst_details"]["status"].lower(), "active")


    def test_invalid_gst_is_not_open_queue(self):
        try:
            from admin_data import gst_index_fields, gst_is_open_queue
        except Exception:
            self.skipTest("admin_data requires firebase_admin")
        row = gst_index_fields(
            {
                "gstin": "23ESJPK9554A1ZQ",
                "gst_verified": 0,
                "gst_verification_state": "invalid",
                "gst_status": "Cancelled",
                "gst_failure_reason": "This GSTIN is Cancelled.",
                "gst_verification_log": [{"message": "This GSTIN is Cancelled."}],
            }
        )
        self.assertEqual(row["gst_verification_state"], "invalid")
        self.assertEqual(row["gst_failure_reason"], "This GSTIN is Cancelled.")
        self.assertFalse(gst_is_open_queue({"gstin": "23ESJPK9554A1ZQ", "gst_verified": 0, **row}))
        self.assertTrue(gst_is_open_queue({"gstin": "07DIBPM1446L1Z5", "gst_verified": 0, "gst_verification_state": ""}))


def _published_payload(result: dict) -> dict:
    verified = bool(result.get("verified"))
    return {
        "gst_verified": verified,
        "gst_details": result.get("details") if verified else None,
        "shop_trusted": verified,
    }


def _published_shows_tick(payload: dict) -> bool:
    details = payload.get("gst_details") or {}
    status = str(details.get("status") or "").strip()
    if status.lower() == "active":
        return True
    if status:
        return False
    return bool(payload.get("gst_verified")) and bool(details.get("legal_name") or details.get("trade_name"))


if __name__ == "__main__":
    unittest.main()
