import Foundation

enum AdminAPIError: LocalizedError {
    case message(String)
    case unauthorized

    var errorDescription: String? {
        switch self {
        case .message(let text): return text
        case .unauthorized: return "Please sign in again."
        }
    }
}

final class AdminAPI {
    static let shared = AdminAPI()
    private let base = URL(string: "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api/api/admin")!
    private let session = URLSession.shared

    func login(username: String, password: String) async throws -> AdminSession {
        let body = ["username": username, "password": password]
        let root = try await send(path: "login", method: "POST", body: body, authed: false)
        guard AdminJSON.bool(root["success"]),
              let token = root["token"] as? String, !token.isEmpty else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Invalid username or password"))
        }
        return Self.session(from: root, fallbackUsername: username)
    }

    func refreshSession() async throws -> AdminSession {
        guard let current = AdminSessionStore.shared.load(), !current.refreshToken.isEmpty else {
            throw AdminAPIError.unauthorized
        }
        let root = try await send(
            path: "refresh",
            method: "POST",
            body: ["refresh_token": current.refreshToken],
            authed: false,
            allowRefresh: false
        )
        guard AdminJSON.bool(root["success"]),
              let token = root["token"] as? String, !token.isEmpty else {
            throw AdminAPIError.unauthorized
        }
        let refreshed = Self.session(from: root, fallbackUsername: current.username, previous: current)
        AdminSessionStore.shared.save(refreshed)
        return refreshed
    }

    func logout(_ current: AdminSession?) async {
        guard let current else { return }
        _ = try? await send(
            path: "logout",
            method: "POST",
            body: ["refresh_token": current.refreshToken],
            authed: true,
            allowRefresh: false,
            tokenOverride: current.token
        )
    }

    private static func session(from root: [String: Any], fallbackUsername: String, previous: AdminSession? = nil) -> AdminSession {
        let admin = AdminJSON.dictionary(root["admin"])
        let now = AdminSession.nowMilliseconds
        let expiresIn = Int64(AdminJSON.int(root["expires_in"]))
        let refreshExpiresIn = Int64(AdminJSON.int(root["refresh_expires_in"]))
        return AdminSession(
            id: AdminJSON.int(admin["id"]) == 0 ? (previous?.id ?? 0) : AdminJSON.int(admin["id"]),
            username: AdminJSON.string(admin["username"]).ifEmpty(fallbackUsername),
            token: AdminJSON.string(root["token"]),
            savedAt: previous?.savedAt ?? now,
            refreshToken: AdminJSON.string(root["refresh_token"]).ifEmpty(previous?.refreshToken ?? ""),
            accessExpiresAt: expiresIn > 0 ? now + expiresIn * 1000 : 0,
            sessionExpiresAt: refreshExpiresIn > 0 ? now + refreshExpiresIn * 1000 : (previous?.sessionExpiresAt ?? (now + AdminSession.persistentMilliseconds)),
            sessionId: AdminJSON.string(root["session_id"]).ifEmpty(previous?.sessionId ?? "")
        )
    }

    func analytics(range: String, start: String = "", end: String = "") async throws -> AdminAnalytics {
        var query = ["range": range]
        if !start.isEmpty { query["start"] = start }
        if !end.isEmpty { query["end"] = end }
        let root = try await send(path: "analytics", query: query)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Could not load dashboard"))
        }
        return AdminAnalytics.parse(root)
    }

    func dealers(
        tab: String,
        query: String,
        page: Int,
        city: String = "",
        state: String = "",
        sort: String = "newest"
    ) async throws -> (dealers: [AdminDealer], total: Int, pages: Int) {
        let root = try await send(path: "dealers", query: [
            "tab": tab,
            "q": query,
            "page": String(page),
            "size": "50",
            "city": city,
            "state": state,
            "sort": sort,
        ])
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message("Could not load dealers")
        }
        return (
            AdminJSON.array(root["dealers"]).map(AdminDealer.parse),
            AdminJSON.int(root["total"]),
            max(AdminJSON.int(root["pages"]), 1)
        )
    }

    func suggestDealers(_ query: String) async throws -> [AdminDealer] {
        let root = try await send(path: "dealers/suggest", query: ["q": query, "limit": "40"])
        return AdminJSON.array(root["dealers"]).map(AdminDealer.parse)
    }

    func dealerPlaces() async throws -> [(state: String, cities: [String])] {
        let root = try await send(path: "dealers/places")
        return AdminJSON.array(root["states"]).map { row in
            let cities = (row["cities"] as? [Any] ?? []).map { AdminJSON.string($0) }.filter { !$0.isEmpty }
            return (AdminJSON.string(row["state"]), cities)
        }
    }

    func dealerProfile(_ id: Int) async throws -> (AdminDealer, AdminDealerRecords) {
        let root = try await send(path: "dealers/\(id)")
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Dealer not found"))
        }
        let dealer = AdminDealer.parse(AdminJSON.dictionary(root["dealer"]))
        var records = AdminDealerRecords.parse(AdminJSON.dictionary(root["records"]))
        if records.notes.isEmpty {
            records.notes = AdminJSON.array(root["notes"]).enumerated().map { AdminRecordItem.parse($0.element, fallback: "note-\($0.offset)") }
        }
        return (dealer, records)
    }

    func updateDealer(_ id: Int, fields: [String: String], adminPassword: String, reason: String) async throws {
        var body: [String: Any] = fields
        body["confirm"] = true
        body["preview"] = false
        body["admin_password"] = adminPassword
        body["reason"] = reason
        let root = try await send(path: "dealers/\(id)", method: "POST", body: body)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Could not update dealer"))
        }
    }

    func approveDealer(_ id: Int) async throws -> String {
        try await messageAction("dealers/\(id)/approve")
    }

    func rejectDealer(_ id: Int, reason: String) async throws -> String {
        try await messageAction("dealers/\(id)/reject", body: ["reason": reason])
    }

    func requestDealerInfo(_ id: Int, instructions: String) async throws -> String {
        try await messageAction("dealers/\(id)/request-info", body: ["instructions": instructions])
    }

    func dealerAccount(_ id: Int, action: String, reason: String, adminPassword: String) async throws -> String {
        try await messageAction("dealers/\(id)/account", body: [
            "action": action,
            "reason": reason,
            "admin_password": adminPassword,
            "confirm": true,
            "confirm_text": action.uppercased(),
        ])
    }

    func sendPasswordReset(_ id: Int) async throws -> String {
        try await messageAction("dealers/\(id)/password-reset", body: [:])
    }

    func saveNote(_ id: Int, note: String) async throws -> String {
        try await messageAction("dealers/\(id)/notes", body: ["note": note])
    }

    func officialInbox() async throws -> [AdminConversation] {
        let root = try await send(path: "official/inbox")
        return AdminJSON.array(root["data"]).map(AdminConversation.parse)
    }

    func officialThread(_ id: Int) async throws -> [AdminChatMessage] {
        let root = try await send(path: "official/inbox/\(id)")
        return AdminJSON.array(root["data"]).enumerated().map { AdminChatMessage.parse($0.element, index: $0.offset) }
    }

    func officialReply(_ id: Int, message: String) async throws -> String {
        try await messageAction("official/inbox/\(id)", body: [
            "message": message,
            "client_message_id": UUID().uuidString,
        ])
    }

    func products() async throws -> [AdminProduct] {
        let root = try await send(path: "products")
        return AdminJSON.array(root["data"]).map(AdminProduct.parse)
    }

    func hideProduct(_ id: Int, reason: String) async throws -> String {
        try await messageAction("products/\(id)/hide", body: ["reason": reason, "notify": false])
    }

    func restoreProduct(_ id: Int) async throws -> String {
        try await messageAction("products/\(id)/restore", body: ["notify": false])
    }

    func deleteProduct(_ id: Int, reason: String) async throws -> String {
        try await messageAction("products/\(id)/delete", body: ["reason": reason, "notify": false])
    }

    func requirements() async throws -> [AdminRequirement] {
        let root = try await send(path: "requirements")
        return AdminJSON.array(root["data"]).enumerated().flatMap { index, group -> [AdminRequirement] in
            let vendors = AdminJSON.array(group["vendors"])
            if vendors.isEmpty {
                var item = AdminRequirement.parse(group)
                if item.id == 0 { item.id = index + 1 }
                if item.title.isEmpty { item.title = AdminJSON.string(group["canonical_title"]) }
                return [item]
            }
            return vendors.enumerated().map { offset, vendor in
                AdminRequirement(
                    id: AdminJSON.int(vendor["requirement_id"]) == 0 ? AdminJSON.int(vendor["id"]) : AdminJSON.int(vendor["requirement_id"]),
                    title: AdminJSON.string(group["canonical_title"]).ifEmpty(AdminJSON.string(group["title"])),
                    vendorName: AdminJSON.string(vendor["vendor_name"]).ifEmpty(AdminJSON.string(vendor["shop_name"])),
                    vendorId: AdminJSON.int(vendor["vendor_id"]),
                    quantity: AdminJSON.string(vendor["quantity"]).ifEmpty(AdminJSON.string(group["quantity"])),
                    status: AdminJSON.string(vendor["status"]).ifEmpty("active"),
                    descriptionText: AdminJSON.string(group["description"])
                )
            }
        }
    }

    func hideRequirement(_ id: Int) async throws -> String {
        try await messageAction("requirements/\(id)/hide", body: ["notify": false])
    }

    func restoreRequirement(_ id: Int) async throws -> String {
        try await messageAction("requirements/\(id)/restore", body: ["notify": false])
    }

    func deleteRequirement(_ id: Int, reason: String) async throws -> String {
        try await messageAction("requirements/\(id)/delete", body: ["reason": reason, "notify": false])
    }

    func warnings() async throws -> [AdminRecordItem] {
        let root = try await send(path: "warnings")
        return AdminJSON.array(root["warnings"]).enumerated().map { index, row in
            let identifier = AdminJSON.string(row["id"])
            return AdminRecordItem(
                id: identifier.isEmpty ? "warning-\(index)" : identifier,
                title: AdminJSON.string(row["shop_name"]).ifEmpty(AdminJSON.string(row["category"])).ifEmpty("Warning"),
                status: AdminJSON.string(row["level"]).ifEmpty(AdminJSON.string(row["status"])),
                extra: AdminJSON.string(row["category"]),
                at: AdminJSON.string(row["created_at"]),
                body: AdminJSON.string(row["reason"]).ifEmpty(AdminJSON.string(row["message"]))
            )
        }
    }

    func shorts() async throws -> [AdminShort] {
        let root = try await send(path: "shorts")
        return AdminJSON.array(root["data"]).map(AdminShort.parse)
    }

    func hideShort(_ id: String, reason: String) async throws -> String {
        try await messageAction("shorts/\(id)/hide", body: ["reason": reason])
    }

    func restoreShort(_ id: String) async throws -> String {
        try await messageAction("shorts/\(id)/restore", body: [:])
    }

    func campaigns(status: String = "") async throws -> [AdminCampaign] {
        var query: [String: String] = [:]
        if !status.isEmpty { query["status"] = status }
        let root = try await send(path: "campaigns", query: query)
        return AdminJSON.array(root["data"]).map(AdminCampaign.parse)
    }

    func previewCampaign(_ body: [String: Any]) async throws -> Int {
        let root = try await send(path: "campaigns/preview", method: "POST", body: body)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Could not preview campaign"))
        }
        return AdminJSON.int(root["count"])
    }

    func saveCampaign(_ body: [String: Any]) async throws -> AdminCampaign {
        let root = try await send(path: "campaigns/save", method: "POST", body: body)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Could not save campaign"))
        }
        let row = AdminJSON.dictionary(root["data"])
        if row.isEmpty {
            return AdminCampaign(
                id: AdminJSON.string(root["id"]),
                title: "",
                body: AdminJSON.string(root["message"]),
                audience: "",
                status: "queued",
                recipients: AdminJSON.int(root["recipient_count"]),
                sent: 0,
                failed: 0,
                delivered: 0
            )
        }
        return AdminCampaign.parse(row)
    }

    func invoices() async throws -> [AdminInvoice] {
        let root = try await send(path: "invoices")
        return AdminJSON.array(root["data"]).map(AdminInvoice.parse)
    }

    func inquiries() async throws -> [AdminInquiry] {
        let root = try await send(path: "inquiries")
        return AdminJSON.array(root["data"]).map(AdminInquiry.parse)
    }

    func gstQueue() async throws -> [AdminDealer] {
        let root = try await send(path: "gst")
        let unresolved = AdminJSON.array(root["unresolved"]).isEmpty
            ? AdminJSON.array(root["pending"])
            : AdminJSON.array(root["unresolved"])
        let invalid = AdminJSON.array(root["invalid"])
        let verified = AdminJSON.array(root["verified"])
        return (unresolved + invalid + verified).map(AdminDealer.parse)
    }

    func auditLog() async throws -> [AdminRecordItem] {
        let root = try await send(path: "audit")
        return AdminJSON.array(root["events"]).enumerated().map { AdminRecordItem.parse($0.element, fallback: "audit-\($0.offset)") }
    }

    func appUpdateConfig() async throws -> AdminUpdateConfig {
        let root = try await send(path: "app-update")
        return AdminUpdateConfig.parse(AdminJSON.dictionary(root["data"]))
    }

    func saveAppUpdate(_ config: AdminUpdateConfig) async throws {
        let root = try await send(path: "app-update", method: "POST", body: config.payload)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Could not save update settings"))
        }
    }

    func registerPushToken(_ token: String, environment: String) async {
        _ = try? await send(path: "push-token", method: "POST", body: [
            "token": token,
            "environment": environment,
            "platform": "ios",
        ])
    }

    private func messageAction(_ path: String, body: [String: Any] = [:]) async throws -> String {
        let root = try await send(path: path, method: "POST", body: body)
        guard AdminJSON.bool(root["success"]) else {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Action failed"))
        }
        return AdminJSON.string(root["message"]).ifEmpty("Done")
    }

    private func send(
        path: String,
        method: String = "GET",
        query: [String: String] = [:],
        body: [String: Any]? = nil,
        authed: Bool = true,
        allowRefresh: Bool = true,
        tokenOverride: String? = nil
    ) async throws -> [String: Any] {
        if authed, allowRefresh, AdminSessionStore.shared.load()?.accessTokenNeedsRefresh == true {
            _ = try? await refreshSession()
        }
        let trimmed = base.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        var components = URLComponents(string: "\(trimmed)/\(path)")!
        var items = query.filter { !$0.value.isEmpty }.map { URLQueryItem(name: $0.key, value: $0.value) }
        var request = URLRequest(url: components.url!)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if authed {
            guard let token = tokenOverride ?? AdminSessionStore.shared.load()?.token, !token.isEmpty else {
                throw AdminAPIError.unauthorized
            }
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            request.setValue(token, forHTTPHeaderField: "X-Admin-Token")
            items.append(URLQueryItem(name: "token", value: token))
        }
        components.queryItems = items.isEmpty ? nil : items
        request.url = components.url
        if let body {
            request.httpBody = try JSONSerialization.data(withJSONObject: body)
        }
        let (data, response) = try await session.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        if status == 401, authed, allowRefresh {
            do {
                _ = try await refreshSession()
                return try await send(path: path, method: method, query: query, body: body, authed: authed, allowRefresh: false, tokenOverride: tokenOverride)
            } catch AdminAPIError.unauthorized {
                throw AdminAPIError.unauthorized
            } catch {
                throw error
            }
        }
        if status == 401 {
            throw AdminAPIError.unauthorized
        }
        let object = try JSONSerialization.jsonObject(with: data)
        guard let root = object as? [String: Any] else {
            throw AdminAPIError.message("Unexpected server response")
        }
        if status >= 400 {
            throw AdminAPIError.message(AdminJSON.string(root["message"]).ifEmpty("Request failed (\(status))"))
        }
        return root
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String {
        isEmpty ? fallback : self
    }
}
