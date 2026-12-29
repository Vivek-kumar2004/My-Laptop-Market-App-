import SwiftUI

struct AdminRootView: View {
    @StateObject private var model = AdminAppModel()

    var body: some View {
        Group {
            if model.session == nil {
                AdminLoginView()
            } else {
                AdminTabView()
            }
        }
        .environmentObject(model)
        .tint(AdminTheme.accent)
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
            }
        }
        .adminPushedScreen()
    }
}

extension Notification.Name {
    static let adminPushOpen = Notification.Name("mlm.admin.push.open")
    static let adminPushToken = Notification.Name("mlm.admin.push.token")
}
