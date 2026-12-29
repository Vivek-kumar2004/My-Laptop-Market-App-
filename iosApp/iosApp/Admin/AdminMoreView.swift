import SwiftUI

struct AdminMoreView: View {
    @EnvironmentObject private var model: AdminAppModel

    var body: some View {
        List {
            Section("Business records") {
                NavigationLink(value: AdminRoute.invoices) { Label("Invoices", systemImage: "doc.text") }
                NavigationLink(value: AdminRoute.gst) { Label("GST management", systemImage: "checkmark.seal") }
                NavigationLink(value: AdminRoute.inquiries) { Label("Business inquiries", systemImage: "tray") }
            }
            Section("Communication") {
                NavigationLink(value: AdminRoute.campaigns) { Label("Campaigns", systemImage: "megaphone") }
                NavigationLink(value: AdminRoute.campaignComposer) { Label("Create campaign", systemImage: "square.and.pencil") }
                NavigationLink(value: AdminRoute.engagement) { Label("Daily engagement reminders", systemImage: "bell.badge") }
            }
            Section("App and security") {
                NavigationLink(value: AdminRoute.security) { Label("Security", systemImage: "lock.shield") }
                NavigationLink(value: AdminRoute.appUpdate) { Label("App updates", systemImage: "arrow.down.app") }
                NavigationLink(value: AdminRoute.notify) { Label("Administrator notifications", systemImage: "bell") }
                NavigationLink(value: AdminRoute.audit) { Label("Audit log", systemImage: "list.bullet.rectangle") }
            }
            Section {
                Button("Sign out", role: .destructive, action: model.signOut)
            }
        }
        .navigationTitle("More")
    }
}

struct AdminInvoicesView: View {
    @State private var items: [AdminInvoice] = []
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading invoices").frame(height: 120).listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } }).listRowBackground(Color.clear)
            } else {
                ForEach(items) { item in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.number.isEmpty ? "Invoice #\(item.id)" : item.number).font(.body.weight(.semibold))
                        Text([item.vendorName, item.amount.isEmpty ? "" : "₹\(item.amount)"].filter { !$0.isEmpty }.joined(separator: " · "))
                            .foregroundStyle(.secondary)
                    }
                }
            }
        }
        .navigationTitle("Invoices")
        .task { await load() }
    }

    private func load() async {
        do { items = try await AdminAPI.shared.invoices(); error = "" }
        catch { self.error = error.localizedDescription }
        loading = false
    }
}

struct AdminInquiriesView: View {
    @State private var items: [AdminInquiry] = []
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading inquiries").frame(height: 120).listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } }).listRowBackground(Color.clear)
            } else {
                ForEach(items) { item in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.subject.isEmpty ? item.name : item.subject).font(.body.weight(.semibold))
                        Text(item.message).font(.subheadline).foregroundStyle(.secondary).lineLimit(3)
                    }
                }
            }
        }
        .navigationTitle("Inquiries")
        .task { await load() }
    }

    private func load() async {
        do { items = try await AdminAPI.shared.inquiries(); error = "" }
        catch { self.error = error.localizedDescription }
        loading = false
    }
}

struct AdminGSTView: View {
    @State private var items: [AdminDealer] = []
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading GST queue").frame(height: 120).listRowBackground(Color.clear)
            } else if items.isEmpty {
                AdminEmptyState(title: "No pending GST", systemImage: "checkmark.seal", detail: error.isEmpty ? "The verification queue is empty." : error)
                    .listRowBackground(Color.clear)
            } else {
                ForEach(items) { dealer in
                    NavigationLink(value: AdminRoute.dealer(dealer.id)) {
                        AdminDealerRow(dealer: dealer)
                    }
                }
            }
        }
        .navigationTitle("GST")
        .task { await load() }
    }

    private func load() async {
        do { items = try await AdminAPI.shared.gstQueue(); error = "" }
        catch { self.error = error.localizedDescription }
        loading = false
    }
}

struct AdminAuditView: View {
    @State private var items: [AdminRecordItem] = []
    @State private var loading = true

    var body: some View {
        List(items) { item in
            VStack(alignment: .leading, spacing: 4) {
                Text(item.title.isEmpty ? item.body : item.title)
                Text(item.at).font(.caption).foregroundStyle(.secondary)
            }
        }
        .overlay {
            if loading { AdminLoadingState(title: "Loading audit log") }
        }
        .navigationTitle("Audit log")
        .task {
            items = (try? await AdminAPI.shared.auditLog()) ?? []
            loading = false
        }
    }
}

struct AdminNotifyPrefsView: View {
    var body: some View {
        List {
            Text("New dealer alerts open the dealer profile. Support messages open the conversation.")
                .foregroundStyle(.secondary)
        }
        .navigationTitle("Notifications")
    }
}

struct AdminEngagementView: View {
    var body: some View {
        List {
            Text("Daily reminders stay off until you enable them on the server. This screen does not send a broadcast.")
                .foregroundStyle(.secondary)
        }
        .navigationTitle("Engagement")
    }
}
