import SwiftUI

struct AdminChatView: View {
    let dealerId: Int
    @EnvironmentObject private var model: AdminAppModel
    @State private var messages: [AdminChatMessage] = []
    @State private var dealerName = "Dealer"
    @State private var draft = ""
    @State private var loading = true
    @State private var error = ""
    @State private var sending = false

    var body: some View {
        VStack(spacing: 0) {
            if loading && messages.isEmpty {
                AdminLoadingState(title: "Loading conversation")
            } else if !error.isEmpty && messages.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
            } else {
                ScrollViewReader { proxy in
                    ScrollView {
                        LazyVStack(alignment: .leading, spacing: 10) {
                            ForEach(messages) { message in
                                bubble(message)
                                    .id(message.id)
                            }
                        }
                        .padding(16)
                    }
                    .onChange(of: messages.count) { _, _ in
                        if let last = messages.last {
                            proxy.scrollTo(last.id, anchor: .bottom)
                        }
                    }
                }
            }
            composer
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(dealerName)
        .navigationBarTitleDisplayMode(.inline)
        .scrollDismissesKeyboard(.interactively)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                NavigationLink("Profile", value: AdminRoute.dealer(dealerId))
            }
        }
        .task { await load() }
    }

    private func bubble(_ message: AdminChatMessage) -> some View {
        HStack {
            if message.isOfficial { Spacer(minLength: 40) }
            VStack(alignment: message.isOfficial ? .trailing : .leading, spacing: 4) {
                if message.isOfficial {
                    Label("My Laptop Market", systemImage: "checkmark.seal.fill")
                        .font(.caption)
                        .foregroundStyle(AdminTheme.accent)
                }
                Text(message.message)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 8)
                    .background(message.isOfficial ? AdminTheme.accent : Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .foregroundStyle(message.isOfficial ? Color.white : Color.primary)
                Text(readableTime(message.createdAt))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            if !message.isOfficial { Spacer(minLength: 40) }
        }
    }

    private var composer: some View {
        HStack(alignment: .bottom, spacing: 8) {
            TextField("Reply", text: $draft, axis: .vertical)
                .lineLimit(1...5)
                .textFieldStyle(.roundedBorder)
            Button("Send", action: send)
                .bold()
                .disabled(sending || draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        }
        .padding(12)
        .background(.bar)
    }

    private func load() async {
        if messages.isEmpty { loading = true }
        do {
            messages = try await AdminAPI.shared.officialThread(dealerId)
            if let profile = try? await AdminAPI.shared.dealerProfile(dealerId) {
                dealerName = profile.0.title
            }
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func send() {
        let text = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty, !sending else { return }
        sending = true
        Task {
            do {
                _ = try await AdminAPI.shared.officialReply(dealerId, message: text)
                draft = ""
                AdminHaptics.light()
                await load()
            } catch {
                self.error = error.localizedDescription
            }
            sending = false
        }
    }

    private func readableTime(_ raw: String) -> String {
        let iso = ISO8601DateFormatter()
        iso.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        let fallback = ISO8601DateFormatter()
        let date = iso.date(from: raw) ?? fallback.date(from: raw)
        guard let date else { return raw }
        let formatter = DateFormatter()
        formatter.timeZone = TimeZone(identifier: "Asia/Kolkata")
        formatter.dateFormat = "d MMM, h:mm a"
        return formatter.string(from: date) + " IST"
    }
}
