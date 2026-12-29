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
    private let key = "admin_session"

    func load() -> AdminSession? {
        let raw: String?
        if let text = UserDefaults.standard.string(forKey: key) {
            raw = text
        } else if let data = UserDefaults.standard.data(forKey: key) {
            raw = String(data: data, encoding: .utf8)
        } else {
            raw = nil
        }
        guard let raw, let data = raw.data(using: .utf8) else { return nil }
        let session: AdminSession?
        if let decoded = try? JSONDecoder().decode(AdminSession.self, from: data) {
            session = decoded
        } else if let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            let token = AdminJSON.string(object["token"])
            session = token.isEmpty ? nil : AdminSession(
                id: AdminJSON.int(object["id"]),
                username: AdminJSON.string(object["username"]),
                token: token,
                savedAt: Int64(AdminJSON.int(object["savedAt"]))
            )
        } else {
            session = nil
        }
        guard let session else { return nil }
        if session.isExpired {
            clear()
            return nil
        }
        return session
    }

    func save(_ session: AdminSession) {
        var stamped = session
        if stamped.savedAt <= 0 {
            stamped.savedAt = Int64(Date().timeIntervalSince1970 * 1000)
        }
        guard let data = try? JSONEncoder().encode(stamped),
              let raw = String(data: data, encoding: .utf8) else { return }
        UserDefaults.standard.set(raw, forKey: key)
    }

    func clear() {
        UserDefaults.standard.removeObject(forKey: key)
    }
}
