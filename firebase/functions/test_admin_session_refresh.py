import time
import unittest
from unittest.mock import patch

from admin_api import ACCESS_TTL_SECONDS, REFRESH_TTL_SECONDS, current_admin, login, logout_session, refresh_session


class _Doc:
    def __init__(self, store, key):
        self.store = store
        self.key = key
        self.reference = self

    @property
    def exists(self):
        return self.key in self.store

    def to_dict(self):
        return dict(self.store.get(self.key) or {})

    def get(self):
        return self

    def set(self, data, merge=False):
        current = dict(self.store.get(self.key) or {}) if merge else {}
        current.update(data)
        self.store[self.key] = current

    def delete(self):
        self.store.pop(self.key, None)

    @property
    def id(self):
        return self.key


class _Query:
    def __init__(self, store, field, value):
        self.store = store
        self.field = field
        self.value = value

    def limit(self, _n):
        return self

    def stream(self):
        for key, row in list(self.store.items()):
            if row.get(self.field) == self.value:
                yield _Doc(self.store, key)


class _Collection:
    def __init__(self, store):
        self.store = store

    def document(self, key):
        return _Doc(self.store, str(key))

    def where(self, field, _op, value):
        return _Query(self.store, field, value)


class _Client:
    def __init__(self):
        self.admins = {"1": {"id": 1, "username": "faiz", "pwd": "hashed"}}
        self.admin_tokens = {}
        self.admin_refresh_tokens = {}

    def collection(self, name):
        return _Collection(getattr(self, name))


class _Req:
    def __init__(self, token="", body=None):
        self.headers = {"Authorization": f"Bearer {token}"} if token else {}
        self.args = {}
        self._body = body or {}

    def get_json(self, silent=True):
        return self._body


class AdminSessionRefreshTest(unittest.TestCase):
    def setUp(self):
        self.client = _Client()
        self.patches = [
            patch("admin_api.firestore.client", return_value=self.client),
            patch("admin_api._password_matches", return_value=True),
        ]
        for item in self.patches:
            item.start()

    def tearDown(self):
        for item in self.patches:
            item.stop()

    def test_login_issues_short_access_token_and_ninety_day_refresh_token(self):
        payload, status = login("faiz", "secret")
        self.assertEqual(200, status)
        self.assertTrue(payload["success"])
        self.assertEqual(ACCESS_TTL_SECONDS, payload["expires_in"])
        self.assertEqual(REFRESH_TTL_SECONDS, payload["refresh_expires_in"])
        self.assertTrue(payload["refresh_token"])
        self.assertEqual(1, len(self.client.admin_tokens))
        self.assertEqual(1, len(self.client.admin_refresh_tokens))
        self.assertNotIn(payload["refresh_token"], self.client.admin_refresh_tokens)

    def test_refresh_rotates_tokens_and_rejects_reuse(self):
        first, _ = login("faiz", "secret")
        second, status = refresh_session(first["refresh_token"])
        self.assertEqual(200, status)
        self.assertNotEqual(first["token"], second["token"])
        self.assertNotEqual(first["refresh_token"], second["refresh_token"])
        reused, reused_status = refresh_session(first["refresh_token"])
        self.assertEqual(401, reused_status)
        self.assertFalse(reused["success"])
        self.assertIsNone(current_admin(_Req(first["token"])))
        self.assertIsNotNone(current_admin(_Req(second["token"])))

    def test_expired_access_token_is_rejected_until_refresh(self):
        payload, _ = login("faiz", "secret")
        token = payload["token"]
        self.client.admin_tokens[token]["expires_at"] = time.time() - 5
        self.assertIsNone(current_admin(_Req(token)))
        refreshed, status = refresh_session(payload["refresh_token"])
        self.assertEqual(200, status)
        self.assertIsNotNone(current_admin(_Req(refreshed["token"])))

    def test_disabled_admin_cannot_refresh(self):
        payload, _ = login("faiz", "secret")
        self.client.admins["1"]["status"] = "disabled"
        refreshed, status = refresh_session(payload["refresh_token"])
        self.assertEqual(401, status)
        self.assertFalse(refreshed["success"])

    def test_logout_revokes_access_and_refresh_tokens(self):
        payload, _ = login("faiz", "secret")
        logout_session(_Req(payload["token"], {"refresh_token": payload["refresh_token"]}))
        self.assertIsNone(current_admin(_Req(payload["token"])))
        refreshed, status = refresh_session(payload["refresh_token"])
        self.assertEqual(401, status)
        self.assertFalse(refreshed["success"])

    def test_legacy_token_without_expiry_still_authenticates(self):
        self.client.admin_tokens["legacy-token"] = {"admin_id": 1, "username": "faiz"}
        row = current_admin(_Req("legacy-token"))
        self.assertIsNotNone(row)
        self.assertEqual(1, row["admin_id"])


if __name__ == "__main__":
    unittest.main()
