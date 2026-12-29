import Foundation

struct AdminSession: Codable, Equatable {
    var id: Int
    var username: String
    var token: String
    var savedAt: Int64

    static let ttlMilliseconds: Int64 = 12 * 60 * 60 * 1000

    var isExpired: Bool {
        guard savedAt > 0 else { return false }
        let now = Int64(Date().timeIntervalSince1970 * 1000)
        return now - savedAt > Self.ttlMilliseconds
    }
}

final class AdminSessionStore {
    static let shared = AdminSessionStore()
    private let legacyKey = "admin_session"

    func load() -> AdminSession? {
        if let data = AdminKeychainStore.shared.load(), let session = decode(data) {
            return validated(session)
        }
        if let migrated = migrateLegacySession() {
            return validated(migrated)
        }
        return nil
    }

    func save(_ session: AdminSession) {
        var stamped = session
        if stamped.savedAt <= 0 {
            stamped.savedAt = Int64(Date().timeIntervalSince1970 * 1000)
        }
        guard let data = try? JSONEncoder().encode(stamped) else { return }
        AdminKeychainStore.shared.save(data)
        UserDefaults.standard.removeObject(forKey: legacyKey)
    }

    func clear() {
        AdminKeychainStore.shared.clear()
        UserDefaults.standard.removeObject(forKey: legacyKey)
    }

    private func validated(_ session: AdminSession) -> AdminSession? {
        if session.token.isEmpty || session.isExpired {
            clear()
            return nil
        }
        return session
    }

    private func migrateLegacySession() -> AdminSession? {
        let raw: String?
        if let text = UserDefaults.standard.string(forKey: legacyKey) {
            raw = text
        } else if let data = UserDefaults.standard.data(forKey: legacyKey) {
            raw = String(data: data, encoding: .utf8)
        } else {
            raw = nil
        }
        guard let raw, let data = raw.data(using: .utf8), let session = decode(data) else {
            UserDefaults.standard.removeObject(forKey: legacyKey)
            return nil
        }
        save(session)
        return session
    }

    private func decode(_ data: Data) -> AdminSession? {
        if let decoded = try? JSONDecoder().decode(AdminSession.self, from: data) {
            return decoded
        }
        guard let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let token = AdminJSON.string(object["token"])
        guard !token.isEmpty else { return nil }
        return AdminSession(
            id: AdminJSON.int(object["id"]),
            username: AdminJSON.string(object["username"]),
            token: token,
            savedAt: Int64(AdminJSON.int(object["savedAt"]))
        )
    }
}
