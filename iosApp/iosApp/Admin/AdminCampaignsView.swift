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
                Text("Queued").tag("queued")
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
                        Text(historyLine(item))
                            .font(.caption)
                            .foregroundStyle(item.failed > 0 || item.status == "failed" ? AdminTheme.danger : .secondary)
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

    private func historyLine(_ item: AdminCampaign) -> String {
        var parts = [
            item.statusLabel,
            "\(item.recipients) recipients",
            "\(item.sent) successful",
        ]
        if item.delivered > 0 {
            parts.append("\(item.delivered) delivered")
        }
        if item.failed > 0 {
            parts.append("\(item.failed) failed")
        }
        return parts.joined(separator: " · ")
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
    @State private var searchResults: [AdminDealer] = []
    @State private var selectedDealers: [AdminDealer] = []
    @State private var city = ""
    @State private var state = ""
    @State private var messageType = "promotional"
    @State private var deliveryMethod = "both"
    @State private var title = ""
    @State private var message = ""
    @State private var recipientCount: Int?
    @State private var schedule = false
    @State private var scheduleDate = Date().addingTimeInterval(3600)
    @State private var status = ""
    @State private var busy = false
    @State private var confirmSend = false
    @State private var searchTask: Task<Void, Never>?
    @State private var idempotencyKey = UUID().uuidString
    @FocusState private var focusedField: Field?

    private enum Field { case dealer, city, state, title, message }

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

    private let deliveryMethods = [
        ("push", "Push notification only"),
        ("in_app", "Official in-app message only"),
        ("both", "Both push and official message"),
    ]

    var body: some View {
        Form {
            Section {
                Text("Step \(step) of 5")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            if step == 1 { audienceStep }
            if step == 2 { typeStep }
            if step == 3 { copyStep }
            if step == 4 { previewStep }
            if step == 5 { confirmStep }
            if !status.isEmpty {
                Section { Text(status).foregroundStyle(AdminTheme.danger) }
            }
        }
        .navigationTitle("New campaign")
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            HStack {
                Button("Back") {
                    focusedField = nil
                    status = ""
                    step = max(1, step - 1)
                }
                .disabled(step == 1 || busy)
                Spacer()
                Button(step == 5 ? "Review send" : "Continue") {
                    focusedField = nil
                    Task { await advance() }
                }
                .disabled(busy || !canContinue)
                .fontWeight(.semibold)
                if busy {
                    ProgressView()
                        .padding(.leading, 8)
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .background(.bar)
        }
        .confirmationDialog("Send this campaign?", isPresented: $confirmSend, titleVisibility: .visible) {
            Button(schedule ? "Schedule" : "Send") { Task { await submit(schedule ? "schedule" : "send") } }
            Button("Save draft") { Task { await submit("draft") } }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This will reach \(recipientCount ?? 0) dealers. Duplicate sends are blocked by the server.")
        }
        .onChange(of: dealerQuery) { _, _ in
            searchTask?.cancel()
            searchTask = Task {
                try? await Task.sleep(nanoseconds: 350_000_000)
                guard !Task.isCancelled else { return }
                await searchDealers()
            }
        }
    }

    private var audienceStep: some View {
        Section("Audience") {
            ForEach(audiences, id: \.0) { item in
                Button {
                    audience = item.0
                    status = ""
                    if item.0 != "individual" && item.0 != "selected" {
                        selectedDealers = []
                        searchResults = []
                    }
                } label: {
                    HStack {
                        Text(item.1).foregroundStyle(.primary)
                        Spacer()
                        if audience == item.0 {
                            Image(systemName: "checkmark")
                                .foregroundStyle(AdminTheme.accent)
                        }
                    }
                }
            }
            if audience == "individual" || audience == "selected" {
                TextField("Search name, business, mobile, city or state", text: $dealerQuery)
                    .focused($focusedField, equals: .dealer)
                    .textInputAutocapitalization(.never)
                if selectedDealers.isEmpty {
                    Text("Select at least one dealer.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                } else {
                    ForEach(selectedDealers) { dealer in
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(dealer.title)
                                Text(dealer.place).font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Button("Remove") {
                                selectedDealers.removeAll { $0.id == dealer.id }
                            }
                        }
                    }
                }
                ForEach(searchResults.filter { result in !selectedDealers.contains(where: { $0.id == result.id }) }) { dealer in
                    Button {
                        selectDealer(dealer)
                    } label: {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(dealer.title).foregroundStyle(.primary)
                            Text([dealer.mobile, dealer.place].filter { !$0.isEmpty }.joined(separator: " · "))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }
            if audience == "city" {
                TextField("City", text: $city)
                    .focused($focusedField, equals: .city)
            }
            if audience == "state" {
                TextField("State", text: $state)
                    .focused($focusedField, equals: .state)
            }
        }
    }

    private var typeStep: some View {
        Section("Message type") {
            ForEach(types, id: \.0) { item in
                Button {
                    messageType = item.0
                    status = ""
                } label: {
                    HStack {
                        Text(item.1).foregroundStyle(.primary)
                        Spacer()
                        if messageType == item.0 {
                            Image(systemName: "checkmark")
                                .foregroundStyle(AdminTheme.accent)
                        }
                    }
                }
            }
        }
    }

    private var copyStep: some View {
        Section("Message") {
            TextField("Title", text: $title)
                .focused($focusedField, equals: .title)
            TextField("Message", text: $message, axis: .vertical)
                .lineLimit(4...)
                .focused($focusedField, equals: .message)
        }
    }

    private var previewStep: some View {
        Group {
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
            Section("Delivery") {
                ForEach(deliveryMethods, id: \.0) { item in
                    Button {
                        deliveryMethod = item.0
                    } label: {
                        HStack {
                            Text(item.1).foregroundStyle(.primary)
                            Spacer()
                            if deliveryMethod == item.0 {
                                Image(systemName: "checkmark")
                                    .foregroundStyle(AdminTheme.accent)
                            }
                        }
                    }
                }
            }
        }
    }

    private var confirmStep: some View {
        Section("Confirm") {
            LabeledContent("Audience", value: audiences.first(where: { $0.0 == audience })?.1 ?? audience)
            LabeledContent("Type", value: types.first(where: { $0.0 == messageType })?.1 ?? messageType)
            LabeledContent("Delivery", value: deliveryMethods.first(where: { $0.0 == deliveryMethod })?.1 ?? deliveryMethod)
            LabeledContent("Recipients", value: recipientCount.map(String.init) ?? "—")
            if !selectedDealers.isEmpty {
                LabeledContent("Dealers", value: selectedDealers.map(\.title).joined(separator: ", "))
            }
            Toggle("Schedule for later", isOn: $schedule)
            if schedule {
                DatePicker("Send at", selection: $scheduleDate)
            }
            Button("Save draft") { Task { await submit("draft") } }
                .disabled(busy)
        }
    }

    private var canContinue: Bool {
        switch step {
        case 3:
            return !title.trimmingCharacters(in: .whitespaces).isEmpty && !message.trimmingCharacters(in: .whitespaces).isEmpty
        case 1:
            if audience == "individual" { return selectedDealers.count == 1 }
            if audience == "selected" { return !selectedDealers.isEmpty }
            if audience == "city" { return !city.trimmingCharacters(in: .whitespaces).isEmpty }
            if audience == "state" { return !state.trimmingCharacters(in: .whitespaces).isEmpty }
            return true
        default:
            return true
        }
    }

    private func advance() async {
        status = ""
        if step == 4 {
            busy = true
            do {
                recipientCount = try await AdminAPI.shared.previewCampaign(payload("preview"))
                if (recipientCount ?? 0) <= 0 {
                    status = "No eligible dealers match this audience."
                } else {
                    step = 5
                }
            } catch AdminAPIError.unauthorized {
                model.handleUnauthorized()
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
        if step == 1 && !canContinue {
            status = "Finish the audience selection before continuing."
            return
        }
        step += 1
    }

    private func selectDealer(_ dealer: AdminDealer) {
        if audience == "individual" {
            selectedDealers = [dealer]
        } else if !selectedDealers.contains(dealer) {
            selectedDealers.append(dealer)
        }
        dealerQuery = ""
        searchResults = []
        focusedField = nil
    }

    private func searchDealers() async {
        let trimmed = dealerQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard audience == "individual" || audience == "selected", trimmed.count >= 1 else {
            searchResults = []
            return
        }
        do {
            searchResults = try await AdminAPI.shared.suggestDealers(trimmed)
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            status = error.localizedDescription
        }
    }

    private func submit(_ action: String) async {
        guard !busy else { return }
        busy = true
        if action == "send" || action == "schedule" {
            let allowed = await model.confirmSensitiveAction(reason: "Confirm this campaign send")
            guard allowed else {
                status = "Face ID is required before sending a campaign."
                AdminHaptics.warning()
                busy = false
                return
            }
        }
        do {
            let saved = try await AdminAPI.shared.saveCampaign(payload(action))
            if action == "draft" {
                status = "Draft saved."
                AdminHaptics.success()
            } else if action == "schedule" {
                status = "Campaign scheduled."
                AdminHaptics.success()
                model.openCampaignHistory()
            } else {
                resetForm()
                model.completeCampaignSubmit(saved)
            }
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            status = error.localizedDescription
        }
        busy = false
    }

    private func payload(_ action: String) -> [String: Any] {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Asia/Kolkata")
        formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
        var body: [String: Any] = [
            "action": action,
            "campaign_type": messageType,
            "delivery_method": deliveryMethod,
            "audience": audience,
            "dealer_ids": selectedDealers.map(\.id),
            "city": city,
            "state": state,
            "title": title,
            "body_en": message,
            "body_hi": message,
            "send_push": deliveryMethod != "in_app",
            "allow_replies": true,
            "schedule_at": schedule ? formatter.string(from: scheduleDate) : "",
            "confirm_broadcast": action == "send" || action == "schedule",
            "idempotency_key": idempotencyKey,
        ]
        if audience != "individual" && audience != "selected" {
            body["filters"] = [audience]
        }
        return body
    }

    private func resetForm() {
        step = 1
        audience = "all"
        dealerQuery = ""
        searchResults = []
        selectedDealers = []
        city = ""
        state = ""
        messageType = "promotional"
        deliveryMethod = "both"
        title = ""
        message = ""
        recipientCount = nil
        schedule = false
        scheduleDate = Date().addingTimeInterval(3600)
        status = ""
        confirmSend = false
        idempotencyKey = UUID().uuidString
    }
}
