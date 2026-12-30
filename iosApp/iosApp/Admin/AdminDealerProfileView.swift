import SwiftUI

struct AdminDealerProfileView: View {
    let dealerId: Int
    @EnvironmentObject private var model: AdminAppModel
    @State private var dealer: AdminDealer?
    @State private var records = AdminDealerRecords()
    @State private var loading = true
    @State private var error = ""
    @State private var note = ""
    @State private var editing = false
    @State private var confirmSuspend = false
    @State private var confirmReset = false
    @State private var adminPassword = ""
    @State private var actionMessage = ""
    @State private var busy = false

    var body: some View {
        Group {
            if loading && dealer == nil {
                AdminLoadingState(title: "Loading dealer")
            } else if let dealer {
                List {
                    Section {
                        HStack(spacing: 12) {
                            AdminAvatarView(url: dealer.logoUrl, name: dealer.title, size: 56)
                            VStack(alignment: .leading, spacing: 4) {
                                Text(dealer.title).font(.title3.weight(.semibold))
                                Text("Dealer #\(dealer.id)")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                                AdminStatusLabel(text: dealer.accountLabel, tone: dealer.status == 1 ? .success : .warning)
                            }
                        }
                    }
                    Section("Contact") {
                        labeled("Owner", dealer.contactPerson)
                        labeled("Mobile", dealer.mobile)
                        labeled("WhatsApp", dealer.whatsapp)
                        labeled("Email", dealer.email)
                        labeled("City", dealer.location)
                        labeled("State", dealer.state)
                        labeled("Address", dealer.billingAddress)
                    }
                    Section("Business") {
                        labeled("Username", dealer.username)
                        labeled("Business type", dealer.businessType)
                        labeled("PIN", dealer.pinCode)
                        labeled("About", dealer.descriptionText)
                    }
                    Section("GST") {
                        labeled("GSTIN", dealer.gstin)
                        labeled("Legal name", dealer.gstLegalName)
                        labeled("Status", dealer.gstVerified ? "Verified" : dealer.gstVerificationState.ifEmpty(dealer.gstStatus.ifEmpty("Not verified")))
                    }
                    Section("Subscription") {
                        labeled("Status", dealer.subscriptionStatus)
                        labeled("Ends", dealer.subscriptionEnd)
                    }
                    recordSection("Stock listings", records.products)
                    recordSection("Requirements", records.requirements)
                    recordSection("Shorts", records.shorts)
                    recordSection("Messages", records.official)
                    recordSection("Warnings", records.warnings)
                    recordSection("Invoices", records.invoices)
                    recordSection("History", records.history + records.timeline)
                    Section("Internal notes") {
                        ForEach(records.notes) { item in
                            VStack(alignment: .leading, spacing: 4) {
                                Text(item.body.isEmpty ? item.title : item.body)
                                Text(item.at).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                        TextField("Add a note", text: $note, axis: .vertical)
                        Button("Save note") { Task { await saveNote() } }
                            .disabled(note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || busy)
                    }
                    if !actionMessage.isEmpty {
                        Section { Text(actionMessage) }
                    }
                    Section("Actions") {
                        Button("Edit", action: { editing = true })
                        if let url = URL(string: "tel://\(dealer.mobile)"), !dealer.mobile.isEmpty {
                            Link("Call", destination: url)
                        }
                        NavigationLink("Message", value: AdminRoute.chat(dealer.id))
                        if dealer.applicationStatus.lowercased() == "pending" || dealer.status != 1 {
                            Button("Approve") { Task { await approve() } }
                        }
                        Button("Suspend", role: .destructive) { confirmSuspend = true }
                        Button("Reset password") { Task { await requestPasswordReset() } }
                    }
                }
            } else {
                AdminErrorState(message: error, retry: { Task { await load() } })
            }
        }
        .navigationTitle(dealer?.title ?? "Dealer")
        .navigationBarTitleDisplayMode(.inline)
        .task { await load() }
        .sheet(isPresented: $editing) {
            if let dealer {
                AdminDealerEditView(dealer: dealer) {
                    editing = false
                    Task { await load() }
                }
            }
        }
        .confirmationDialog("Suspend this dealer?", isPresented: $confirmSuspend, titleVisibility: .visible) {
            Button("Suspend", role: .destructive) { Task { await suspend() } }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("The dealer will not be able to use the marketplace until the account is restored.")
        }
        .alert("Send password reset", isPresented: $confirmReset) {
            Button("Send reset") { Task { await resetPassword() } }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("A reset link is sent to the dealer. The current password is never shown.")
        }
    }

    private func labeled(_ title: String, _ value: String) -> some View {
        LabeledContent(title, value: value.isEmpty ? "Not recorded" : value)
    }

    @ViewBuilder
    private func recordSection(_ title: String, _ items: [AdminRecordItem]) -> some View {
        Section(title) {
            if items.isEmpty {
                Text("None").foregroundStyle(.secondary)
            } else {
                ForEach(items.prefix(12)) { item in
                    VStack(alignment: .leading, spacing: 3) {
                        Text(item.title.isEmpty ? item.body : item.title)
                        if !item.status.isEmpty || !item.at.isEmpty {
                            Text([item.status, item.at].filter { !$0.isEmpty }.joined(separator: " · "))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }
        }
    }

    private func load() async {
        if dealer == nil { loading = true }
        do {
            let result = try await AdminAPI.shared.dealerProfile(dealerId)
            dealer = result.0
            records = result.1
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func saveNote() async {
        busy = true
        do {
            actionMessage = try await AdminAPI.shared.saveNote(dealerId, note: note)
            note = ""
            await load()
        } catch {
            actionMessage = error.localizedDescription
        }
        busy = false
    }

    private func approve() async {
        do {
            actionMessage = try await AdminAPI.shared.approveDealer(dealerId)
            AdminHaptics.success()
            await load()
        } catch {
            actionMessage = error.localizedDescription
        }
    }

    private func suspend() async {
        do {
            actionMessage = try await AdminAPI.shared.dealerAccount(dealerId, action: "suspend", reason: "Suspended by administrator", adminPassword: "")
            AdminHaptics.warning()
            await load()
        } catch {
            actionMessage = error.localizedDescription
        }
    }

    private func requestPasswordReset() async {
        let allowed = await model.confirmSensitiveAction(reason: "Confirm this dealer password reset")
        guard allowed else {
            actionMessage = "Face ID is required before sending a password reset."
            AdminHaptics.warning()
            return
        }
        confirmReset = true
    }

    private func resetPassword() async {
        do {
            actionMessage = try await AdminAPI.shared.sendPasswordReset(dealerId)
            AdminHaptics.success()
        } catch {
            actionMessage = error.localizedDescription
        }
    }
}

struct AdminDealerEditView: View {
    let dealer: AdminDealer
    var onSaved: () -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var shopName: String
    @State private var contact: String
    @State private var mobile: String
    @State private var email: String
    @State private var city: String
    @State private var state: String
    @State private var address: String
    @State private var adminPassword = ""
    @State private var reason = "Updated by administrator"
    @State private var error = ""
    @State private var saving = false

    init(dealer: AdminDealer, onSaved: @escaping () -> Void) {
        self.dealer = dealer
        self.onSaved = onSaved
        _shopName = State(initialValue: dealer.shopName)
        _contact = State(initialValue: dealer.contactPerson)
        _mobile = State(initialValue: dealer.mobile)
        _email = State(initialValue: dealer.email)
        _city = State(initialValue: dealer.location)
        _state = State(initialValue: dealer.state)
        _address = State(initialValue: dealer.billingAddress)
    }

    var body: some View {
        NavigationStack {
            Form {
                LabeledContent("Business name") { TextField("Business name", text: $shopName) }
                LabeledContent("Owner name") { TextField("Owner name", text: $contact) }
                LabeledContent("Mobile") { TextField("Mobile", text: $mobile).keyboardType(.phonePad) }
                LabeledContent("Email") { TextField("Email", text: $email).keyboardType(.emailAddress) }
                LabeledContent("City") { TextField("City", text: $city) }
                LabeledContent("State") { TextField("State", text: $state) }
                LabeledContent("Address") { TextField("Address", text: $address) }
                SecureField("Your admin password", text: $adminPassword)
                TextField("Reason", text: $reason)
                if !error.isEmpty { Text(error).foregroundStyle(AdminTheme.danger) }
            }
            .navigationTitle("Edit dealer")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { Task { await save() } }
                        .disabled(saving)
                }
            }
        }
    }

    private func save() async {
        saving = true
        do {
            try await AdminAPI.shared.updateDealer(dealer.id, fields: [
                "shop_name": shopName,
                "contact_person": contact,
                "mobile": mobile,
                "email": email,
                "location": city,
                "state": state,
                "billing_address": address,
            ], adminPassword: adminPassword, reason: reason)
            AdminHaptics.success()
            onSaved()
        } catch {
            self.error = error.localizedDescription
        }
        saving = false
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String { isEmpty ? fallback : self }
}
