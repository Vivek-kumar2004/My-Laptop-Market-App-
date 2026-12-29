import Foundation
import Combine

@MainActor
final class AdminAppModel: ObservableObject {
    @Published var session: AdminSession?
    @Published var tab: AdminTab = .home
    @Published var homePath: [AdminRoute] = []
    @Published var dealersPath: [AdminRoute] = []
    @Published var marketplacePath: [AdminRoute] = []
    @Published var messagesPath: [AdminRoute] = []
    @Published var morePath: [AdminRoute] = []
    @Published var banner: String?

    init() {
        session = AdminSessionStore.shared.load()
    }

    func signedIn(_ session: AdminSession) {
        AdminSessionStore.shared.save(session)
        self.session = session
    }

    func signOut() {
        AdminSessionStore.shared.clear()
        session = nil
        tab = .home
        homePath = []
        dealersPath = []
        marketplacePath = []
        messagesPath = []
        morePath = []
    }

    func handleUnauthorized() {
        signOut()
        banner = "Your administrator session expired. Sign in again."
    }

    func openPush(type: String, targetId: String) {
        let dealerId = Int(targetId) ?? 0
        switch type {
        case "vendor_register", "pending_reminder", "gst_review":
            tab = .dealers
            if dealerId > 0 { dealersPath = [.dealer(dealerId)] }
            else { dealersPath = [.approvals] }
        case "support_message":
            tab = .messages
            if dealerId > 0 { messagesPath = [.chat(dealerId)] }
        case "inquiry":
            tab = .more
            morePath = [.inquiries]
        case "new_stock", "listing_report", "correction":
            tab = .marketplace
            marketplacePath = [.stock]
        case "new_requirement":
            tab = .marketplace
            marketplacePath = [.requirements]
        case "new_short":
            tab = .marketplace
            marketplacePath = [.shorts]
        default:
            tab = .home
        }
    }
}
