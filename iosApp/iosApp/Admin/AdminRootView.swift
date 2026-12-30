import SwiftUI

struct AdminRootView: View {
    @StateObject private var model = AdminAppModel()
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        Group {
            if model.session == nil {
                AdminLoginView()
            } else if model.isLocked {
                AdminLockView()
            } else {
                AdminTabView()
            }
        }
        .environmentObject(model)
        .tint(AdminTheme.accent)
        .overlay(alignment: .top) {
            if let notice = model.successNotice {
                AdminSuccessBanner(notice: notice)
            }
        }
        .animation(.easeOut(duration: 0.22), value: model.successNotice)
        .onChange(of: scenePhase) { _, phase in
            model.handleScenePhase(phase)
        }
        .task {
            model.offerFaceIDIfNeeded()
            await model.restoreSessionIfNeeded()
        }
        .onReceive(NotificationCenter.default.publisher(for: .adminPushOpen)) { note in
            let type = note.userInfo?["type"] as? String ?? ""
            let target = note.userInfo?["target_id"] as? String ?? ""
            model.openPush(type: type, targetId: target)
        }
        .onReceive(NotificationCenter.default.publisher(for: .adminPushToken)) { note in
            let token = note.userInfo?["token"] as? String ?? ""
            let environment = note.userInfo?["environment"] as? String ?? "production"
            guard model.session != nil, !token.isEmpty else { return }
            Task { await AdminAPI.shared.registerPushToken(token, environment: environment) }
        }
        .alert("Session", isPresented: Binding(
            get: { model.banner != nil },
            set: { if !$0 { model.banner = nil } }
        )) {
            Button("OK", role: .cancel) { model.banner = nil }
        } message: {
            Text(model.banner ?? "")
        }
        .alert("Enable \(AdminBiometricAuth.biometryName)?", isPresented: $model.offerFaceID) {
            Button("Enable") {
                Task { await model.enableFaceIDFromOffer() }
            }
            Button("Not now", role: .cancel) {
                model.skipFaceIDOffer()
            }
        } message: {
            Text("Unlock MLM Admin with \(AdminBiometricAuth.biometryName) next time. Your password stays off this iPhone.")
        }
    }
}

struct AdminTabView: View {
    @EnvironmentObject private var model: AdminAppModel

    var body: some View {
        TabView(selection: $model.tab) {
            NavigationStack(path: $model.homePath) {
                AdminHomeView()
                    .navigationDestination(for: AdminRoute.self, destination: AdminDestination.init)
            }
            .tabItem { Label("Home", systemImage: "house") }
            .tag(AdminTab.home)

            NavigationStack(path: $model.dealersPath) {
                AdminDealersView()
                    .navigationDestination(for: AdminRoute.self, destination: AdminDestination.init)
            }
            .tabItem { Label("Dealers", systemImage: "person.2") }
            .tag(AdminTab.dealers)

            NavigationStack(path: $model.marketplacePath) {
                AdminMarketplaceView()
                    .navigationDestination(for: AdminRoute.self, destination: AdminDestination.init)
            }
            .tabItem { Label("Marketplace", systemImage: "shippingbox") }
            .tag(AdminTab.marketplace)

            NavigationStack(path: $model.messagesPath) {
                AdminMessagesView()
                    .navigationDestination(for: AdminRoute.self, destination: AdminDestination.init)
            }
            .tabItem { Label("Messages", systemImage: "envelope") }
            .tag(AdminTab.messages)

            NavigationStack(path: $model.morePath) {
                AdminMoreView()
                    .navigationDestination(for: AdminRoute.self, destination: AdminDestination.init)
            }
            .tabItem { Label("More", systemImage: "ellipsis") }
            .tag(AdminTab.more)
        }
    }
}

struct AdminDestination: View {
    let route: AdminRoute

    var body: some View {
        Group {
            switch route {
            case .dealer(let id): AdminDealerProfileView(dealerId: id)
            case .approvals: AdminApprovalsView()
            case .chat(let id): AdminChatView(dealerId: id)
            case .campaignComposer: AdminCampaignComposerView()
            case .campaigns: AdminCampaignsView()
            case .stock: AdminStockListView(mode: .all)
            case .requirements: AdminRequirementsListView()
            case .shorts: AdminShortsListView()
            case .corrections: AdminStockListView(mode: .corrections)
            case .reports: AdminStockListView(mode: .reports)
            case .warnings: AdminWarningsView()
            case .invoices: AdminInvoicesView()
            case .inquiries: AdminInquiriesView()
            case .gst: AdminGSTView()
            case .audit: AdminAuditView()
            case .notify: AdminNotifyPrefsView()
            case .engagement: AdminEngagementView()
            case .appUpdate: AdminAppUpdateView()
            case .security: AdminSecurityView()
            }
        }
        .adminPushedScreen()
    }
}

extension Notification.Name {
    static let adminPushOpen = Notification.Name("mlm.admin.push.open")
    static let adminPushToken = Notification.Name("mlm.admin.push.token")
}
