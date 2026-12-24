import sys
import unittest
from pathlib import Path
from unittest import mock

import bcrypt
from flask import Flask

ROOT = Path(__file__).resolve().parent
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

import accounts
import auth
import catalog
import web_session


class _FakeSnap:
    def __init__(self, doc_id: str, data: dict | None):
        self.id = doc_id
        self._data = dict(data) if data is not None else None
        self.exists = data is not None
        self.reference = None

    def to_dict(self):
        return dict(self._data) if self._data is not None else None


class _FakeDocRef:
    def __init__(self, store: dict, doc_id: str):
        self._store = store
        self.id = doc_id

    def get(self, transaction=None):
        snap = _FakeSnap(self.id, self._store.get(self.id))
        snap.reference = self
        return snap

    def set(self, data: dict, merge: bool = False):
        if merge and self.id in self._store:
            merged = dict(self._store[self.id])
            merged.update(data)
            self._store[self.id] = merged
        else:
            self._store[self.id] = dict(data)

    def create(self, data: dict):
        self._store[self.id] = dict(data)

    def update(self, data: dict):
        merged = dict(self._store.get(self.id) or {})
        merged.update(data)
        self._store[self.id] = merged

    def delete(self):
        self._store.pop(self.id, None)


class _FakeQuery:
    def __init__(self, store: dict, field: str, op: str, value):
        self._store = store
        self._field = field
        self._op = op
        self._value = value
        self._limit = None

    def limit(self, n: int):
        self._limit = n
        return self

    def stream(self):
        results = []
        for doc_id, row in list(self._store.items()):
            if self._op == "==" and row.get(self._field) == self._value:
                snap = _FakeSnap(doc_id, row)
                snap.reference = _FakeDocRef(self._store, doc_id)
                results.append(snap)
                if self._limit is not None and len(results) >= self._limit:
                    break
        return results


class _FakeCollection:
    def __init__(self, store: dict):
        self._store = store

    def document(self, doc_id: str):
        return _FakeDocRef(self._store, str(doc_id))

    def where(self, field: str, op: str, value):
        return _FakeQuery(self._store, field, op, value)

    def stream(self):
        results = []
        for doc_id, row in list(self._store.items()):
            snap = _FakeSnap(doc_id, row)
            snap.reference = _FakeDocRef(self._store, doc_id)
            results.append(snap)
        return results


class _FakeClient:
    def __init__(self):
        self._collections: dict[str, dict[str, dict]] = {}

    def collection(self, name: str):
        self._collections.setdefault(name, {})
        return _FakeCollection(self._collections[name])


class DealerAutoActivationTests(unittest.TestCase):
    def setUp(self):
        self.db = _FakeClient()

    def test_register_activates_dealer_and_allows_immediate_login(self):
        with (
            mock.patch("accounts.firestore.client", return_value=self.db),
            mock.patch("auth.firestore.client", return_value=self.db),
            mock.patch("accounts._next_vendor_id", return_value=101),
            mock.patch("accounts.hold_vendor_keys", return_value=None),
            mock.patch("feature_flags.SHOW_VENDOR_OTP", False),
            mock.patch("admin_notify.notify_registration"),
        ):
            reg = accounts.register(
                {
                    "shop_name": "Sunrise Laptops",
                    "username": "sunriselaptops",
                    "city": "Pune",
                    "state": "Maharashtra",
                    "mobile": "9876543210",
                    "email": "sunrise@example.com",
                    "password": "secretpassword",
                }
            )
            self.assertTrue(reg["success"])
            self.assertEqual(reg["vendor_id"], 101)
            self.assertEqual(reg["vendor"]["status"], 1)
            self.assertTrue(reg["vendor"]["verified"])

            stored = self.db._collections["vendors"]["101"]
            self.assertEqual(stored["status"], 1)
            self.assertEqual(stored["application_status"], "approved")
            self.assertTrue(bool(stored.get("approved_at")))
            self.assertTrue(catalog._active_vendor(stored, "2026-12-24"))

            logged_in = auth.login("sunriselaptops", "secretpassword")
            self.assertTrue(logged_in["success"])
            self.assertEqual(logged_in["vendor"]["id"], 101)
            self.assertTrue(logged_in["vendor"]["verified"])

    def test_google_signup_complete_profile_activates_dealer(self):
        self.db._collections.setdefault("google_signups", {})["tok-1"] = {
            "email": "googledealer@example.com",
            "firebase_uid": "uid-123",
            "display_name": "Google Dealer",
        }
        with (
            mock.patch("accounts.firestore.client", return_value=self.db),
            mock.patch("accounts._next_vendor_id", return_value=102),
            mock.patch("accounts.hold_vendor_keys", return_value=None),
            mock.patch("feature_flags.SHOW_VENDOR_OTP", False),
            mock.patch("admin_notify.notify_registration"),
        ):
            res = accounts.complete_google_profile(
                0,
                {
                    "signup_token": "tok-1",
                    "shop_name": "Metro Systems",
                    "username": "metrosystems",
                    "city": "Delhi",
                    "state": "Delhi",
                    "mobile": "9811223344",
                    "password": "password123",
                },
            )
            self.assertTrue(res["success"])
            self.assertEqual(res["vendor"]["status"], 1)
            self.assertTrue(res["vendor"]["verified"])
            stored = self.db._collections["vendors"]["102"]
            self.assertEqual(stored["status"], 1)
            self.assertEqual(stored["application_status"], "approved")

    def test_existing_approved_dealer_continues_logging_in(self):
        hashed = bcrypt.hashpw(b"mypassword", bcrypt.gensalt()).decode()
        self.db._collections.setdefault("vendors", {})["50"] = {
            "id": 50,
            "username": "existingdealer",
            "password": hashed,
            "shop_name": "Existing Shop",
            "email": "existing@example.com",
            "mobile": "9900112233",
            "status": 1,
            "profile_complete": True,
        }
        with mock.patch("auth.firestore.client", return_value=self.db):
            res = auth.login("existingdealer", "mypassword")
        self.assertTrue(res["success"])
        self.assertEqual(res["vendor"]["id"], 50)

    def test_suspended_dealer_remains_blocked_without_pending_code(self):
        hashed = bcrypt.hashpw(b"mypassword", bcrypt.gensalt()).decode()
        self.db._collections.setdefault("vendors", {})["51"] = {
            "id": 51,
            "username": "suspendeddealer",
            "password": hashed,
            "shop_name": "Suspended Shop",
            "email": "suspended@example.com",
            "mobile": "9900112244",
            "status": 0,
            "application_status": "suspended",
            "profile_complete": True,
        }
        with mock.patch("auth.firestore.client", return_value=self.db):
            res = auth.login("suspendeddealer", "mypassword")
        self.assertFalse(res["success"])
        self.assertEqual(res["code"], "account_inactive")
        self.assertNotEqual(res["code"], "pending_verification")

    def test_web_register_store_logs_in_and_redirects_to_dashboard(self):
        app = Flask(__name__)
        with (
            mock.patch("accounts.firestore.client", return_value=self.db),
            mock.patch("web_session.firestore.client", return_value=self.db),
            mock.patch("accounts._next_vendor_id", return_value=103),
            mock.patch("accounts.hold_vendor_keys", return_value=None),
            mock.patch("feature_flags.SHOW_VENDOR_OTP", False),
            mock.patch("web_session.SHOW_VENDOR_PAYMENT", False),
            mock.patch("admin_notify.notify_registration"),
        ):
            with app.test_request_context(
                "/vendor/registerStore",
                method="POST",
                data={
                    "shop_name": "Web Laptops",
                    "username": "weblaptops",
                    "city": "Mumbai",
                    "state": "Maharashtra",
                    "mobile": "9820112233",
                    "email": "weblaptops@example.com",
                    "password": "password123",
                },
            ):
                from flask import request

                resp = web_session.register_store(request)
        self.assertEqual(resp.status_code, 302)
        self.assertEqual(resp.headers["Location"], "dashboard")
        self.assertIn("mlm_vendor=", resp.headers.get("Set-Cookie", ""))
        self.assertEqual(len(self.db._collections.get("vendor_sessions", {})), 1)

    def test_blocked_incomplete_google_dealer_cannot_complete_profile_or_login(self):
        for app_state in ("rejected", "suspended", "deactivated"):
            self.db._collections.setdefault("vendors", {})["60"] = {
                "id": 60,
                "username": "blocked_google",
                "shop_name": "",
                "email": "blocked@example.com",
                "mobile": "",
                "status": 0,
                "application_status": app_state,
                "profile_complete": False,
                "auth_provider": "google",
            }
            with (
                mock.patch("accounts.firestore.client", return_value=self.db),
                mock.patch("auth.firestore.client", return_value=self.db),
                mock.patch("feature_flags.SHOW_VENDOR_OTP", False),
                mock.patch(
                    "auth.firebase_auth.verify_id_token",
                    return_value={
                        "uid": "uid-60",
                        "email": "blocked@example.com",
                        "name": "Blocked User",
                        "firebase": {"sign_in_provider": "google.com"},
                    },
                ),
            ):
                google_res = auth.login_with_firebase("fake-token")
                self.assertFalse(google_res["success"], msg=app_state)
                self.assertEqual(google_res["code"], "account_inactive", msg=app_state)

                complete_res = accounts.complete_google_profile(
                    60,
                    {
                        "shop_name": "Try Bypass Shop",
                        "username": "trybypass",
                        "city": "Pune",
                        "state": "Maharashtra",
                        "mobile": "9876500000",
                    },
                )
                self.assertFalse(complete_res["success"], msg=app_state)
                self.assertEqual(complete_res["code"], "account_inactive", msg=app_state)
                self.assertEqual(self.db._collections["vendors"]["60"]["status"], 0)

    def test_register_respects_show_vendor_payment_flag(self):
        with (
            mock.patch("accounts.firestore.client", return_value=self.db),
            mock.patch("accounts._next_vendor_id", return_value=104),
            mock.patch("accounts.hold_vendor_keys", return_value=None),
            mock.patch("feature_flags.SHOW_VENDOR_OTP", False),
            mock.patch("subscription.SHOW_VENDOR_PAYMENT", True),
            mock.patch("admin_notify.notify_registration"),
        ):
            reg = accounts.register(
                {
                    "shop_name": "Paid Gate Laptops",
                    "username": "paidgatelaptops",
                    "city": "Surat",
                    "state": "Gujarat",
                    "mobile": "9876543299",
                    "email": "paidgate@example.com",
                    "password": "secretpassword",
                }
            )
            self.assertTrue(reg["success"])
            stored = self.db._collections["vendors"]["104"]
            self.assertEqual(stored["status"], 0)
            self.assertEqual(stored["application_status"], "pending")
            self.assertIsNone(stored["approved_at"])


if __name__ == "__main__":
    unittest.main()
