import Charts
import SwiftUI

struct AdminHomeView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var analytics = AdminAnalytics()
    @State private var loading = true
    @State private var error = ""
    @State private var range = "today"
    @State private var customStart = Date()
    @State private var customEnd = Date()
    @State private var showCustom = false

    private let ranges = [
        ("today", "Today"),
        ("yesterday", "Yesterday"),
        ("last_7", "Last 7 Days"),
        ("last_30", "Last 30 Days"),
        ("custom", "Custom"),
    ]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: AdminTheme.sectionSpacing) {
                if loading && !analytics.loaded {
                    AdminLoadingState(title: "Loading overview")
                        .frame(height: 180)
                } else if !error.isEmpty && !analytics.loaded {
                    AdminErrorState(message: error, retry: { Task { await load() } })
                } else {
                    attentionBlock
                    metricsBlock
                    actionsBlock
                    periodBlock
                    lifetimeBlock
                    recentBlock
                }
            }
            .padding(.horizontal, AdminTheme.screenPadding)
            .padding(.bottom, 96)
        }
        .adminScreenBackground()
        .navigationTitle("Home")
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Menu("Account", systemImage: "person.crop.circle") {
                    Button("Sign Out", role: .destructive, action: model.signOut)
                }
            }
        }
        .refreshable { await load() }
        .task { await load() }
        .onChange(of: range) { _, _ in
            if range != "custom" { Task { await load() } }
        }
        .sheet(isPresented: $showCustom) {
            NavigationStack {
                Form {
                    DatePicker("From", selection: $customStart, displayedComponents: .date)
                    DatePicker("To", selection: $customEnd, displayedComponents: .date)
                }
                .navigationTitle("Custom dates")
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Apply") {
                            range = "custom"
                            showCustom = false
                            Task { await load() }
                        }
                    }
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancel") { showCustom = false }
                    }
                }
            }
            .presentationDetents([.medium])
        }
    }

    private var attentionBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Needs attention")
            NavigationLink(value: AdminRoute.approvals) {
                attentionRow("Pending approvals", value: analytics.pendingApprovals, symbol: "person.badge.clock")
            }
            Button {
                model.tab = .messages
            } label: {
                attentionRow("Unread support messages", value: analytics.unreadSupport, symbol: "envelope.badge")
            }
            .buttonStyle(.plain)
            if let dealer = analytics.pendingDealers.first {
                NavigationLink(value: AdminRoute.dealer(dealer.id)) {
                    HStack(spacing: 12) {
                        AdminAvatarView(url: dealer.logoUrl, name: dealer.title)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(dealer.title).bold()
                            Text(dealer.accountLabel)
                                .font(.footnote)
                                .foregroundStyle(AdminTheme.warning)
                        }
                        Spacer()
                        Image(systemName: "chevron.right")
                            .font(.footnote)
                            .foregroundStyle(.tertiary)
                    }
                    .padding(12)
                    .frame(minHeight: AdminTheme.rowMinHeight)
                    .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var metricsBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Today")
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                metricLink("New registrations", value: analytics.newRegistrationsToday, route: .approvals)
                Button { model.tab = .dealers } label: {
                    AdminMetricTile(title: "Total dealers", value: analytics.totalDealers)
                }
                .buttonStyle(.plain)
                Button { model.tab = .dealers } label: {
                    AdminMetricTile(title: "Recently active", value: analytics.recentlyActive)
                }
                .buttonStyle(.plain)
                metricLink("Stock listings", value: analytics.activeStock, route: .stock)
                metricLink("Buyer requirements", value: analytics.activeRequirements, route: .requirements)
                Button { model.tab = .messages } label: {
                    AdminMetricTile(title: "Unread messages", value: analytics.unreadSupport, urgent: true)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var actionsBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Quick actions")
            VStack(spacing: 0) {
                actionLink("Approve dealers", symbol: "checkmark.seal", route: .approvals)
                Divider().padding(.leading, 44)
                Button {
                    model.tab = .dealers
                } label: {
                    actionLabel("Find a dealer", symbol: "magnifyingglass")
                }
                .buttonStyle(.plain)
                Divider().padding(.leading, 44)
                actionLink("Send notification", symbol: "bell", route: .campaignComposer)
                Divider().padding(.leading, 44)
                actionLink("Create campaign", symbol: "megaphone", route: .campaignComposer)
                Divider().padding(.leading, 44)
                actionLink("Publish app update", symbol: "arrow.down.app", route: .appUpdate)
            }
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
        }
    }

    private var periodBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Selected period")
            VStack(alignment: .leading, spacing: 12) {
                Picker("Range", selection: $range) {
                    ForEach(ranges, id: \.0) { item in
                        Text(item.1).tag(item.0)
                    }
                }
                .pickerStyle(.menu)
                if range == "custom" {
                    Button("Change custom dates") { showCustom = true }
                }
                HStack {
                    periodStat("Registrations", analytics.newRegistrationsPeriod)
                    periodStat("New stock", analytics.newStockPeriod)
                    periodStat("Requirements", analytics.newRequirementsPeriod)
                }
                if !analytics.registrationPoints.isEmpty {
                    Chart(analytics.registrationPoints) { point in
                        BarMark(
                            x: .value("Date", point.date),
                            y: .value("Registrations", point.count)
                        )
                        .foregroundStyle(AdminTheme.accent)
                    }
                    .frame(height: 120)
                    .chartXAxis(.hidden)
                    .accessibilityLabel("Registrations chart")
                }
                if !analytics.updatedAt.isEmpty {
                    Text("Updated \(analytics.updatedAt)")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .padding(12)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
        }
    }

    private var lifetimeBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Lifetime")
            VStack(spacing: 0) {
                lifetimeRow("Registered dealers", analytics.totalDealers)
                Divider()
                lifetimeRow("Pending approvals", analytics.pendingApprovals)
                Divider()
                lifetimeRow("Active stock", analytics.activeStock)
            }
            .padding(.horizontal, 12)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
            Text("These totals stay the same when you change the date range.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private var recentBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            AdminSectionHeader(title: "Recently active")
            if analytics.recentlyActiveDealers.isEmpty {
                Button {
                    model.tab = .dealers
                } label: {
                    HStack {
                        Text((analytics.recentlyActive ?? 0) > 0 ? "View recently active dealers" : "No recent dealer activity in this view.")
                            .foregroundStyle((analytics.recentlyActive ?? 0) > 0 ? AdminTheme.accent : .secondary)
                        Spacer()
                        if (analytics.recentlyActive ?? 0) > 0 {
                            Image(systemName: "chevron.right")
                                .font(.footnote)
                                .foregroundStyle(.tertiary)
                        }
                    }
                    .padding(12)
                    .frame(maxWidth: .infinity, minHeight: AdminTheme.rowMinHeight, alignment: .leading)
                    .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
                }
                .buttonStyle(.plain)
            } else {
                VStack(spacing: 0) {
                    ForEach(Array(analytics.recentlyActiveDealers.prefix(6).enumerated()), id: \.element.id) { index, dealer in
                        NavigationLink(value: AdminRoute.dealer(dealer.id)) {
                            AdminDealerRow(dealer: dealer)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 8)
                        }
                        .buttonStyle(.plain)
                        if index < min(5, analytics.recentlyActiveDealers.count - 1) {
                            Divider().padding(.leading, 64)
                        }
                    }
                }
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
            }
        }
    }

    private func attentionRow(_ title: String, value: Int?, symbol: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .foregroundStyle((value ?? 0) > 0 ? AdminTheme.warning : AdminTheme.accent)
                .frame(width: 28)
            Text(title)
                .foregroundStyle(.primary)
            Spacer()
            Text(value.map { $0.formatted() } ?? "—")
                .bold()
                .monospacedDigit()
                .foregroundStyle((value ?? 0) > 0 ? AdminTheme.warning : .secondary)
            Image(systemName: "chevron.right")
                .font(.footnote)
                .foregroundStyle(.tertiary)
        }
        .padding(.horizontal, 12)
        .frame(minHeight: AdminTheme.rowMinHeight)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
        .accessibilityElement(children: .combine)
    }

    private func metricLink(_ title: String, value: Int?, route: AdminRoute) -> some View {
        NavigationLink(value: route) {
            AdminMetricTile(title: title, value: value)
        }
        .buttonStyle(.plain)
    }

    private func actionLink(_ title: String, symbol: String, route: AdminRoute) -> some View {
        NavigationLink(value: route) {
            actionLabel(title, symbol: symbol)
        }
        .buttonStyle(.plain)
    }

    private func actionLabel(_ title: String, symbol: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .foregroundStyle(AdminTheme.accent)
                .frame(width: 28)
            Text(title)
                .foregroundStyle(.primary)
            Spacer()
            Image(systemName: "chevron.right")
                .font(.footnote)
                .foregroundStyle(.tertiary)
        }
        .padding(.horizontal, 12)
        .frame(minHeight: AdminTheme.rowMinHeight)
        .contentShape(Rectangle())
    }

    private func periodStat(_ title: String, _ value: Int?) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(value.map { $0.formatted() } ?? "—")
                .font(.title3)
                .bold()
                .monospacedDigit()
            Text(title)
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func lifetimeRow(_ title: String, _ value: Int?) -> some View {
        HStack {
            Text(title)
            Spacer()
            Text(value.map { $0.formatted() } ?? "—")
                .bold()
                .monospacedDigit()
        }
        .frame(minHeight: AdminTheme.rowMinHeight)
    }

    private func load() async {
        if !analytics.loaded { loading = true }
        error = ""
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.timeZone = TimeZone(identifier: "Asia/Kolkata")
        formatter.dateFormat = "yyyy-MM-dd"
        do {
            analytics = try await AdminAPI.shared.analytics(
                range: range,
                start: range == "custom" ? formatter.string(from: customStart) : "",
                end: range == "custom" ? formatter.string(from: customEnd) : ""
            )
            if analytics.recentlyActiveDealers.isEmpty {
                analytics.recentlyActiveDealers = (try? await AdminAPI.shared.dealers(tab: "recently_active", query: "", page: 1)).map(\.dealers) ?? []
            }
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}
