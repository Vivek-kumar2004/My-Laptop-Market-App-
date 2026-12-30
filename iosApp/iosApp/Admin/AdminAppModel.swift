import Foundation
import Combine
import SwiftUI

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
    @Published var successNotice: AdminSuccessNotice?
    @Published var isLocked = false
    @Published var offerFaceID = false
    private var successNoticeTask: Task<Void, Never>?

    private var backgroundedAt: Date?
    private let backgroundLockInterval: TimeInterval = 5 * 60

    init() {
        session = AdminSessionStore.shared.load()
        isLocked = session != nil
    }

    func signedIn(_ session: AdminSession) {
        AdminSessionStore.shared.save(session)
        self.session = session
        isLocked = false
        if AdminBiometricAuth.isAvailable {
            AdminFaceIDSettings.isEnabled = true
            AdminFaceIDSettings.hasOffered = true
        } else if !AdminFaceIDSettings.hasOffered {
            offerFaceID = false
        }
    }

    func offerFaceIDIfNeeded() {
        guard session != nil, !isLocked else { return }
        if AdminBiometricAuth.isAvailable && !AdminFaceIDSettings.isEnabled && !AdminFaceIDSettings.hasOffered {
            offerFaceID = true
        }
    }

    func enableFaceIDFromOffer() async {
        AdminFaceIDSettings.hasOffered = true
        offerFaceID = false
        let ok = await AdminBiometricAuth.authenticate(reason: "Enable \(AdminBiometricAuth.biometryName) for MLM Admin")
        if ok {
            AdminFaceIDSettings.isEnabled = true
            banner = "\(AdminBiometricAuth.biometryName) is on. MLM Admin will ask for it the next time you open the app."
            AdminHaptics.success()
        }
    }

    func skipFaceIDOffer() {
        AdminFaceIDSettings.hasOffered = true
        offerFaceID = false
    }

    func unlock() {
        isLocked = false
        backgroundedAt = nil
    }

    func lockIfNeeded() {
        guard session != nil else { return }
        isLocked = true
    }

    func handleScenePhase(_ phase: ScenePhase) {
        switch phase {
        case .background:
            backgroundedAt = Date()
        case .active:
            if session != nil, let backgroundedAt, Date().timeIntervalSince(backgroundedAt) >= backgroundLockInterval {
                isLocked = true
            }
            self.backgroundedAt = nil
            if let stored = AdminSessionStore.shared.load() {
                session = stored
                if stored.isExpired {
                    handleUnauthorized()
                } else {
                    Task { await restoreSessionIfNeeded() }
                }
            } else if session != nil, AdminSessionStore.shared.load() == nil, AdminKeychainStore.shared.load() == nil {
                handleUnauthorized()
            }
        default:
            break
        }
    }

    func confirmSensitiveAction(reason: String) async -> Bool {
        if AdminBiometricAuth.isAvailable {
            return await AdminBiometricAuth.authenticate(reason: reason)
        }
        return true
    }

    func restoreSessionIfNeeded() async {
        guard session != nil else { return }
        guard let stored = AdminSessionStore.shared.load() else { return }
        if stored.isExpired {
            handleUnauthorized()
            return
        }
        guard stored.accessTokenNeedsRefresh else { return }
        do {
            session = try await AdminAPI.shared.refreshSession()
        } catch AdminAPIError.unauthorized {
            handleUnauthorized()
        } catch {
            return
        }
    }

    func signOut() {
        let current = session ?? AdminSessionStore.shared.load()
        Task { await AdminAPI.shared.logout(current) }
        AdminSessionStore.shared.clear()
        session = nil
        isLocked = false
        offerFaceID = false
        tab = .home
        homePath = []
        dealersPath = []
        marketplacePath = []
        messagesPath = []
        morePath = []
        backgroundedAt = nil
    }

    func handleUnauthorized() {
        signOut()
        banner = "Your administrator session expired. Sign in again."
    }

    func openCampaignHistory() {
        if tab == .home {
            homePath = [.campaigns]
        } else {
            tab = .more
            morePath = [.campaigns]
        }
    }

    func completeCampaignSubmit(_ campaign: AdminCampaign) {
        tab = .home
        homePath = []
        morePath = []
        let recipients = max(campaign.recipients, 0)
        let completed = campaign.status.lowercased() == "sent"
        let title = completed ? "Campaign sent successfully!" : "Campaign submitted successfully!"
        let detail = completed
            ? "Your notification reached \(recipients) dealers."
            : "Your notification is being sent to \(recipients) dealers."
        successNoticeTask?.cancel()
        successNotice = AdminSuccessNotice(title: title, detail: detail)
        AdminHaptics.success()
        successNoticeTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 4_000_000_000)
            guard !Task.isCancelled else { return }
            self?.successNotice = nil
        }
    }

    func openPush(type: String, targetId: String) {
        let dealerId = Int(targetId) ?? 0
        switch type {
        case "vendor_register", "pending_reminder", "gst_review":
            tab = .dealers
            if dealerId > 0 { dealersPath = [.dealer(dealerId)] }
            else { dealersPath = [] }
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
