import SwiftUI

struct AdminCampaignsView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var items: [AdminCampaign] = []
    @State private var status = ""
    @State private var loading = true
    @State private var error = ""

    var body: some View {
        List {
            Picker("Status", selection: $status) {
                Text("All").tag("")
                Text("Drafts").tag("draft")
                Text("Scheduled").tag("scheduled")
                Text("Sent").tag("sent")
            }
            .pickerStyle(.segmented)
            .listRowBackground(Color.clear)

            if loading && items.isEmpty {
                AdminLoadingState(title: "Loading campaigns")
                    .frame(height: 120)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && items.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else if items.isEmpty {
                AdminEmptyState(title: "No campaigns", systemImage: "megaphone", detail: "Create a campaign to notify dealers.")
                    .listRowBackground(Color.clear)
            } else {
                ForEach(items) { item in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.title).font(.body.weight(.semibold))
                        Text(item.body).font(.subheadline).foregroundStyle(.secondary).lineLimit(2)
                        Text("\(item.status.capitalized) · \(item.recipients) recipients · \(item.sent) sent")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 4)
                }
            }
        }
        .navigationTitle("Campaigns")
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                NavigationLink("Create", value: AdminRoute.campaignComposer)
            }
        }
        .refreshable { await load() }
        .task(id: status) { await load() }
    }

    private func load() async {
        if items.isEmpty { loading = true }
        do {
            items = try await AdminAPI.shared.campaigns(status: status)
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}

struct AdminCampaignComposerView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var step = 1
    @State private var audience = "all"
    @State private var dealerQuery = ""
    @State private var selectedDealers: [AdminDealer] = []
    @State private var city = ""
    @State private var state = ""
    @State private var messageType = "promotional"
    @State private var title = ""
    @State private var message = ""
    @State private var recipientCount: Int?
    @State private var schedule = false
    @State private var scheduleDate = Date().addingTimeInterval(3600)
    @State private var status = ""
    @State private var busy = false
    @State private var confirmSend = false

    private let audiences = [
        ("all", "All eligible dealers"),
        ("individual", "Individual dealer"),
        ("selected", "Selected dealers"),
        ("city", "City"),
        ("state", "State"),
        ("verified", "Verified dealers"),
        ("inactive_7", "Inactive dealers"),
        ("never_stock", "Dealers without stock listings"),
        ("never_requirements", "Dealers without requirements"),
    ]

    private let types = [
        ("promotional", "Promotional announcement"),
        ("new_feature", "New feature"),
        ("app_update", "App update"),
        ("general", "Important announcement"),
        ("inactive_dealer", "Engagement reminder"),
        ("custom", "Custom message"),
    ]

    var body: some View {
        Form {
            Section {
                Text("Step \(step) of 5")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            switch step {
            case 1: audienceStep
            case 2: typeStep
            case 3: copyStep
            case 4: previewStep
            default: confirmStep
            }
            if !status.isEmpty {
                Section { Text(status) }
            }
            Section {
                HStack {
                    Button("Back") { step = max(1, step - 1) }
                        .disabled(step == 1 || busy)
                    Spacer()
                    Button(step == 5 ? "Review send" : "Continue") {
                        Task { await advance() }
                    }
                    .disabled(busy || !canContinue)
                }
            }
        }
        .navigationTitle("New campaign")
        .scrollDismissesKeyboard(.interactively)
        .confirmationDialog("Send this campaign?", isPresented: $confirmSend, titleVisibility: .visible) {
            Button(schedule ? "Schedule" : "Send") { Task { await submit(schedule ? "schedule" : "send") } }
            Button("Save draft") { Task { await submit("draft") } }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This will reach \(recipientCount ?? 0) dealers. Duplicate sends are blocked by the server.")
        }
    }

    private var audienceStep: some View {
        Section("Audience") {
            Picker("Who should receive this?", selection: $audience) {
                ForEach(audiences, id: \.0) { item in
                    Text(item.1).tag(item.0)
                }
            }
            .pickerStyle(.inline)
            if audience == "individual" || audience == "selected" {
                TextField("Search dealers", text: $dealerQuery)
                Button("Search") { Task { await searchDealers() } }
                ForEach(selectedDealers) { dealer in
                    Text(dealer.title)
                }
            }
            if audience == "city" { TextField("City", text: $city) }
            if audience == "state" { TextField("State", text: $state) }
        }
    }

    private var typeStep: some View {
        Section("Message type") {
            Picker("Type", selection: $messageType) {
                ForEach(types, id: \.0) { item in
                    Text(item.1).tag(item.0)
                }
            }
            .pickerStyle(.inline)
        }
    }

    private var copyStep: some View {
        Section("Message") {
            TextField("Title", text: $title)
            TextField("Message", text: $message, axis: .vertical)
                .lineLimit(4...)
        }
    }

    private var previewStep: some View {
        Section("Preview") {
            VStack(alignment: .leading, spacing: 8) {
                Label("My Laptop Market", systemImage: "checkmark.seal.fill")
                    .foregroundStyle(AdminTheme.accent)
                Text(title.isEmpty ? "Notification title" : title)
                    .font(.headline)
                Text(message.isEmpty ? "Notification message" : message)
                    .foregroundStyle(.secondary)
            }
            .padding(.vertical, 6)
        }
    }

    private var confirmStep: some View {
        Section("Confirm") {
            LabeledContent("Audience", value: audiences.first(where: { $0.0 == audience })?.1 ?? audience)
            LabeledContent("Recipients", value: recipientCount.map(String.init) ?? "—")
            Toggle("Schedule for later", isOn: $schedule)
            if schedule {
                DatePicker("Send at", selection: $scheduleDate)
            }
            Button("Save draft") { Task { await submit("draft") } }
        }
    }

    private var canContinue: Bool {
        switch step {
        case 3: return !title.trimmingCharacters(in: .whitespaces).isEmpty && !message.trimmingCharacters(in: .whitespaces).isEmpty
        case 1:
            if audience == "individual" || audience == "selected" { return !selectedDealers.isEmpty }
            if audience == "city" { return !city.isEmpty }
            if audience == "state" { return !state.isEmpty }
            return true
        default: return true
        }
    }

    private func advance() async {
        if step == 4 {
            busy = true
            do {
                recipientCount = try await AdminAPI.shared.previewCampaign(payload("preview"))
                step = 5
            } catch {
                status = error.localizedDescription
            }
            busy = false
            return
        }
        if step == 5 {
            confirmSend = true
            return
        }
        step += 1
    }

    private func searchDealers() async {
        let found = (try? await AdminAPI.shared.suggestDealers(dealerQuery)) ?? []
        if audience == "individual" {
            selectedDealers = Array(found.prefix(1))
        } else {
            for dealer in found where !selectedDealers.contains(dealer) {
                selectedDealers.append(dealer)
            }
        }
    }

    private func submit(_ action: String) async {
        busy = true
        do {
            status = try await AdminAPI.shared.saveCampaign(payload(action))
            AdminHaptics.success()
        } catch {
            status = error.localizedDescription
        }
        busy = false
    }

    private func payload(_ action: String) -> [String: Any] {
        let formatter = ISO8601DateFormatter()
        return [
            "action": action,
            "campaign_type": messageType,
            "delivery_method": "both",
            "audience": audience,
            "filters": [audience],
            "dealer_ids": selectedDealers.map(\.id),
            "city": city,
            "state": state,
            "title": title,
            "body_en": message,
            "body_hi": message,
            "send_push": true,
            "allow_replies": true,
            "schedule_at": schedule ? formatter.string(from: scheduleDate) : "",
            "confirm_broadcast": action == "send" || action == "schedule",
        ]
    }
}
