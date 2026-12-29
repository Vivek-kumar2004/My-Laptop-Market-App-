import SwiftUI

struct AdminMarketplaceView: View {
    var body: some View {
        List {
            Section("Listings") {
                NavigationLink(value: AdminRoute.stock) {
                    Label("Stock listings", systemImage: "laptopcomputer")
                }
                NavigationLink(value: AdminRoute.requirements) {
                    Label("Buyer requirements", systemImage: "cart")
                }
                NavigationLink(value: AdminRoute.shorts) {
                    Label("Shorts", systemImage: "play.rectangle")
                }
            }
            Section("Review") {
                NavigationLink(value: AdminRoute.corrections) {
                    Label("Correction requests", systemImage: "pencil")
                }
                NavigationLink(value: AdminRoute.reports) {
                    Label("Reported listings", systemImage: "flag")
                }
                NavigationLink(value: AdminRoute.warnings) {
                    Label("Warnings", systemImage: "exclamationmark.bubble")
                }
            }
        }
        .navigationTitle("Marketplace")
    }
}

enum AdminStockMode {
    case all, corrections, reports
}

struct AdminStockListView: View {
    let mode: AdminStockMode
    @EnvironmentObject private var model: AdminAppModel
    @State private var items: [AdminProduct] = []
    @State private var query = ""
    @State private var loading = true
    @State private var error = ""
    @State private var pendingDelete: AdminProduct?
    @State private var reason = ""
    @State private var visibleCount = 40

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading listings")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else if filtered.isEmpty {
                AdminEmptyState(title: "No listings", systemImage: "shippingbox", detail: "Nothing matches this view.")
                    .listRowBackground(Color.clear)
            } else {
                ForEach(Array(filtered.prefix(visibleCount))) { item in
                    VStack(alignment: .leading, spacing: 6) {
                        Text(item.name).font(.body.weight(.semibold))
                        Text([item.vendorName, item.category, item.price.isEmpty ? "" : "₹\(item.price)"].filter { !$0.isEmpty }.joined(separator: " · "))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                        AdminStatusLabel(text: item.moderation.isEmpty ? (item.status == 1 ? "Visible" : "Hidden") : item.moderation, tone: item.status == 1 ? .success : .warning)
                        HStack {
                            if item.vendorId > 0 {
                                NavigationLink("Dealer", value: AdminRoute.dealer(item.vendorId))
                                    .adminHitTarget()
                            }
                            Spacer()
                            if item.status == 1 {
                                Button("Hide") { Task { await hide(item) } }
                                    .adminHitTarget()
                            } else {
                                Button("Restore") { Task { await restore(item) } }
                                    .adminHitTarget()
                            }
                            Button("Delete", role: .destructive) { pendingDelete = item }
                                .adminHitTarget()
                        }
                        .font(.subheadline)
                    }
                    .padding(.vertical, 4)
                }
                if filtered.count > visibleCount {
                    Button("Load more") { visibleCount += 40 }
                }
            }
        }
        .navigationTitle(title)
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search listings")
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await load() }
        .task { await load() }
        .alert("Delete listing", isPresented: Binding(
            get: { pendingDelete != nil },
            set: { if !$0 { pendingDelete = nil } }
        )) {
            TextField("Reason", text: $reason)
            Button("Delete", role: .destructive) {
                if let pendingDelete { Task { await delete(pendingDelete) } }
            }
            Button("Cancel", role: .cancel) { pendingDelete = nil }
        } message: {
            Text("This removes the listing from the marketplace.")
        }
    }

    private var title: String {
        switch mode {
        case .all: return "Stock listings"
        case .corrections: return "Correction requests"
        case .reports: return "Reported listings"
        }
    }

    private var filtered: [AdminProduct] {
        items.filter { item in
            let matchesQuery = query.isEmpty || item.name.localizedCaseInsensitiveContains(query) || item.vendorName.localizedCaseInsensitiveContains(query)
            switch mode {
            case .all: return matchesQuery
            case .corrections: return matchesQuery && item.moderation.lowercased().contains("correct")
            case .reports: return matchesQuery && (item.moderation.lowercased().contains("report") || item.moderation.lowercased().contains("flag"))
            }
        }
    }

    private func load() async {
        if items.isEmpty { loading = true }
        do {
            items = try await AdminAPI.shared.products()
            visibleCount = 40
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func hide(_ item: AdminProduct) async {
        _ = try? await AdminAPI.shared.hideProduct(item.id, reason: "Hidden by administrator")
        await load()
    }

    private func restore(_ item: AdminProduct) async {
        _ = try? await AdminAPI.shared.restoreProduct(item.id)
        await load()
    }

    private func delete(_ item: AdminProduct) async {
        _ = try? await AdminAPI.shared.deleteProduct(item.id, reason: reason.ifEmpty("Deleted by administrator"))
        pendingDelete = nil
        reason = ""
        await load()
    }
}

struct AdminRequirementsListView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var items: [AdminRequirement] = []
    @State private var query = ""
    @State private var loading = true
    @State private var error = ""
    @State private var pendingDelete: AdminRequirement?
    @State private var reason = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading requirements")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else {
                ForEach(filtered) { item in
                    VStack(alignment: .leading, spacing: 6) {
                        Text(item.title).font(.body.weight(.semibold))
                        Text([item.vendorName, item.quantity.isEmpty ? "" : "Qty \(item.quantity)", item.status].filter { !$0.isEmpty }.joined(separator: " · "))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                        if item.id > 0 {
                            HStack {
                                if item.vendorId > 0 {
                                    NavigationLink("Dealer", value: AdminRoute.dealer(item.vendorId))
                                        .adminHitTarget()
                                }
                                Spacer()
                                if item.status.lowercased() == "hidden" {
                                    Button("Restore") { Task { _ = try? await AdminAPI.shared.restoreRequirement(item.id); await load() } }
                                        .adminHitTarget()
                                } else {
                                    Button("Hide") { Task { _ = try? await AdminAPI.shared.hideRequirement(item.id); await load() } }
                                        .adminHitTarget()
                                }
                                Button("Delete", role: .destructive) {
                                    pendingDelete = item
                                }
                                .adminHitTarget()
                            }
                            .font(.subheadline)
                        }
                    }
                }
            }
        }
        .navigationTitle("Buyer requirements")
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search requirements")
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await load() }
        .task { await load() }
        .alert("Delete requirement", isPresented: Binding(
            get: { pendingDelete != nil },
            set: { if !$0 { pendingDelete = nil } }
        )) {
            TextField("Reason", text: $reason)
            Button("Delete", role: .destructive) {
                if let pendingDelete {
                    Task {
                        _ = try? await AdminAPI.shared.deleteRequirement(pendingDelete.id, reason: reason.isEmpty ? "Deleted by administrator" : reason)
                        self.pendingDelete = nil
                        reason = ""
                        await load()
                    }
                }
            }
            Button("Cancel", role: .cancel) { pendingDelete = nil }
        } message: {
            Text("This removes the buyer requirement from the marketplace.")
        }
    }

    private var filtered: [AdminRequirement] {
        items.filter { query.isEmpty || $0.title.localizedCaseInsensitiveContains(query) || $0.vendorName.localizedCaseInsensitiveContains(query) }
    }

    private func load() async {
        if items.isEmpty { loading = true }
        do {
            items = try await AdminAPI.shared.requirements()
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}

struct AdminShortsListView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var items: [AdminShort] = []
    @State private var query = ""
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading Shorts")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else {
                ForEach(filtered) { item in
                    VStack(alignment: .leading, spacing: 6) {
                        Text(item.caption.isEmpty ? item.productName : item.caption)
                            .font(.body.weight(.semibold))
                        Text(item.vendorName).font(.subheadline).foregroundStyle(.secondary)
                        AdminStatusLabel(text: item.status.capitalized, tone: item.status == "hidden" ? .warning : .success)
                        HStack {
                            if item.status == "hidden" {
                                Button("Restore") { Task { _ = try? await AdminAPI.shared.restoreShort(item.id); await load() } }
                                    .adminHitTarget()
                            } else {
                                Button("Hide") { Task { _ = try? await AdminAPI.shared.hideShort(item.id, reason: "Hidden by administrator"); await load() } }
                                    .adminHitTarget()
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("Shorts")
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search Shorts")
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await load() }
        .task { await load() }
    }

    private var filtered: [AdminShort] {
        items.filter { query.isEmpty || $0.caption.localizedCaseInsensitiveContains(query) || $0.vendorName.localizedCaseInsensitiveContains(query) }
    }

    private func load() async {
        if items.isEmpty { loading = true }
        do {
            items = try await AdminAPI.shared.shorts()
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}

struct AdminWarningsView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var items: [AdminRecordItem] = []
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading warnings")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else if items.isEmpty {
                AdminEmptyState(title: "No warnings", systemImage: "exclamationmark.bubble", detail: "Issued dealer warnings will appear here.")
                    .listRowBackground(Color.clear)
            } else {
                ForEach(items) { item in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.title.isEmpty ? item.body : item.title)
                            .font(.body)
                            .bold()
                        if !item.body.isEmpty && item.body != item.title {
                            Text(item.body)
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        Text([item.status, item.at].filter { !$0.isEmpty }.joined(separator: " · "))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 4)
                }
            }
        }
        .navigationTitle("Warnings")
        .refreshable { await load() }
        .task { await load() }
    }

    private func load() async {
        if items.isEmpty { loading = true }
        do {
            items = try await AdminAPI.shared.warnings()
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String { isEmpty ? fallback : self }
}
