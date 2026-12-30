import Foundation

struct AdminSession: Codable, Equatable {
    var id: Int
    var username: String
    var token: String
    var savedAt: Int64
    var refreshToken: String
    var accessExpiresAt: Int64
    var sessionExpiresAt: Int64
    var sessionId: String

    static let persistentMilliseconds: Int64 = 90 * 24 * 60 * 60 * 1000
    static let accessRefreshLeewayMilliseconds: Int64 = 60 * 1000

    init(
        id: Int,
        username: String,
        token: String,
        savedAt: Int64,
        refreshToken: String = "",
        accessExpiresAt: Int64 = 0,
        sessionExpiresAt: Int64 = 0,
        sessionId: String = ""
    ) {
        self.id = id
        self.username = username
        self.token = token
        self.savedAt = savedAt
        self.refreshToken = refreshToken
        self.accessExpiresAt = accessExpiresAt
        self.sessionExpiresAt = sessionExpiresAt
        self.sessionId = sessionId
    }

    var isExpired: Bool {
        let deadline = sessionExpiresAt > 0 ? sessionExpiresAt : (savedAt > 0 ? savedAt + Self.persistentMilliseconds : 0)
        guard deadline > 0 else { return false }
        return Self.nowMilliseconds > deadline
    }

    var accessTokenNeedsRefresh: Bool {
        guard !refreshToken.isEmpty else { return false }
        if accessExpiresAt <= 0 { return false }
        return Self.nowMilliseconds + Self.accessRefreshLeewayMilliseconds >= accessExpiresAt
    }

    static var nowMilliseconds: Int64 {
        Int64(Date().timeIntervalSince1970 * 1000)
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
            stamped.savedAt = AdminSession.nowMilliseconds
        }
        if stamped.sessionExpiresAt <= 0 {
            stamped.sessionExpiresAt = stamped.savedAt + AdminSession.persistentMilliseconds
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
        guard let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let token = AdminJSON.string(object["token"])
        guard !token.isEmpty else { return nil }
        return AdminSession(
            id: AdminJSON.int(object["id"]),
            username: AdminJSON.string(object["username"]),
            token: token,
            savedAt: Int64(AdminJSON.int(object["savedAt"])),
            refreshToken: AdminJSON.string(object["refreshToken"]),
            accessExpiresAt: Int64(AdminJSON.int(object["accessExpiresAt"])),
            sessionExpiresAt: Int64(AdminJSON.int(object["sessionExpiresAt"])),
            sessionId: AdminJSON.string(object["sessionId"])
        )
    }
}
