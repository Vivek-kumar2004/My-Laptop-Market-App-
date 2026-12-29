import SwiftUI

struct AdminMessagesView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var conversations: [AdminConversation] = []
    @State private var query = ""
    @State private var filter = "open"
    @State private var loading = true
    @State private var error = ""
    @State private var suggestions: [AdminDealer] = []
    @State private var searchingDealers = false

    var body: some View {
        List {
            if !query.isEmpty {
                Section("Start a conversation") {
                    if searchingDealers {
                        ProgressView()
                    } else if suggestions.isEmpty {
                        Text("No dealers match that search.")
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(suggestions) { dealer in
                            NavigationLink(value: AdminRoute.chat(dealer.id)) {
                                AdminDealerRow(dealer: dealer)
                            }
                        }
                    }
                }
            }
            Section {
                Picker("Filter", selection: $filter) {
                    Text("Open").tag("open")
                    Text("Unread").tag("unread")
                    Text("Resolved").tag("resolved")
                }
                .pickerStyle(.segmented)
                .listRowBackground(Color.clear)
            }
            if loading && conversations.isEmpty {
                AdminLoadingState(title: "Loading messages")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && conversations.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else if filtered.isEmpty {
                AdminEmptyState(title: "No conversations", systemImage: "envelope", detail: "Search for a dealer to start an official chat.")
                    .listRowBackground(Color.clear)
            } else {
                ForEach(filtered) { item in
                    NavigationLink(value: AdminRoute.chat(item.id)) {
                        HStack(alignment: .top, spacing: 12) {
                            AdminAvatarView(url: item.logoUrl, name: item.name)
                            VStack(alignment: .leading, spacing: 4) {
                                HStack {
                                    Text(item.name).font(.body.weight(.semibold))
                                    Spacer()
                                    Text(readableTime(item.time))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Text(item.preview)
                                    .font(.subheadline)
                                    .foregroundStyle(.secondary)
                                    .lineLimit(2)
                                if item.gstVerified {
                                    AdminStatusLabel(text: "GST verified", tone: .success)
                                }
                            }
                            if item.unread > 0 {
                                Text("\(item.unread)")
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 7)
                                    .padding(.vertical, 3)
                                    .background(AdminTheme.accent, in: Capsule())
                                    .accessibilityLabel("\(item.unread) unread")
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Messages")
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search dealers or conversations")
        .scrollDismissesKeyboard(.interactively)
        .refreshable { await load() }
        .task { await load() }
        .onChange(of: query) { _, value in
            Task { await searchDealers(value) }
        }
    }

    private var filtered: [AdminConversation] {
        conversations.filter { item in
            let matchesQuery = query.isEmpty || item.name.localizedCaseInsensitiveContains(query) || item.preview.localizedCaseInsensitiveContains(query)
            let matchesFilter: Bool
            switch filter {
            case "unread": matchesFilter = item.unread > 0
            case "resolved": matchesFilter = item.status.lowercased() == "resolved"
            default: matchesFilter = item.status.lowercased() != "resolved"
            }
            return matchesQuery && matchesFilter
        }
    }

    private func load() async {
        if conversations.isEmpty { loading = true }
        do {
            conversations = try await AdminAPI.shared.officialInbox()
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func searchDealers(_ value: String) async {
        let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else {
            suggestions = []
            return
        }
        searchingDealers = true
        suggestions = (try? await AdminAPI.shared.suggestDealers(trimmed)) ?? []
        searchingDealers = false
    }

    private func readableTime(_ raw: String) -> String {
        let iso = ISO8601DateFormatter()
        iso.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        let date = iso.date(from: raw) ?? ISO8601DateFormatter().date(from: raw)
        guard let date else {
            return raw.count >= 16 ? String(raw.prefix(16)).replacingOccurrences(of: "T", with: " ") : raw
        }
        let formatter = DateFormatter()
        formatter.timeZone = TimeZone(identifier: "Asia/Kolkata")
        formatter.dateFormat = "d MMM, h:mm a"
        return formatter.string(from: date)
    }
}
