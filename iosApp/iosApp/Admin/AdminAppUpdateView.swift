import SwiftUI

struct AdminAppUpdateView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var config = AdminUpdateConfig()
    @State private var loading = true
    @State private var error = ""
    @State private var status = ""
    @State private var confirmForce = false
    @State private var saving = false

    var body: some View {
        Form {
            if loading {
                AdminLoadingState(title: "Loading update settings")
            } else if !error.isEmpty && config.iosLatest.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
            } else {
                Section {
                    Text("An announcement shows a notice in the dealer app. A mandatory update blocks older versions until people install the new one. Mandatory update stays off until you turn it on.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Section("iOS") {
                    LabeledContent("Latest version") {
                        TextField("1.1.25", text: $config.iosLatest)
                            .multilineTextAlignment(.trailing)
                    }
                    LabeledContent("Minimum supported") {
                        TextField("1.0.0", text: $config.iosMinimum)
                            .multilineTextAlignment(.trailing)
                    }
                    LabeledContent("Store URL") {
                        TextField("App Store URL", text: $config.iosStore)
                            .multilineTextAlignment(.trailing)
                            .textInputAutocapitalization(.never)
                            .keyboardType(.URL)
                    }
                    Toggle("Mandatory iOS update", isOn: $config.iosForce)
                }
                Section("Android") {
                    LabeledContent("Latest version") {
                        TextField("1.1.25", text: $config.androidLatest)
                            .multilineTextAlignment(.trailing)
                    }
                    LabeledContent("Minimum supported") {
                        TextField("1.0.0", text: $config.androidMinimum)
                            .multilineTextAlignment(.trailing)
                    }
                    LabeledContent("Store URL") {
                        TextField("Play Store URL", text: $config.androidStore)
                            .multilineTextAlignment(.trailing)
                            .textInputAutocapitalization(.never)
                            .keyboardType(.URL)
                    }
                    Toggle("Mandatory Android update", isOn: $config.androidForce)
                }
                Section("Announcement") {
                    Toggle("Show optional update notice", isOn: $config.popupEnabled)
                    TextField("Title", text: $config.title)
                    TextField("Message", text: $config.message, axis: .vertical)
                        .lineLimit(3...)
                }
                Section("Preview") {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(config.title.isEmpty ? "Update available" : config.title).font(.headline)
                        Text(config.message.isEmpty ? "A new version is available." : config.message)
                            .foregroundStyle(.secondary)
                        Text(config.iosForce || config.androidForce ? "Mandatory update" : "Optional update")
                            .font(.footnote)
                            .foregroundStyle(config.iosForce || config.androidForce ? AdminTheme.danger : AdminTheme.accent)
                    }
                }
                if !status.isEmpty { Section { Text(status) } }
                Section {
                    Button("Save update settings") {
                        if config.iosForce || config.androidForce { confirmForce = true }
                        else { Task { await save() } }
                    }
                    .disabled(saving)
                }
            }
        }
        .navigationTitle("App updates")
        .scrollDismissesKeyboard(.interactively)
        .task { await load() }
        .confirmationDialog("Turn on a mandatory update?", isPresented: $confirmForce, titleVisibility: .visible) {
            Button("Save mandatory update", role: .destructive) { Task { await save() } }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Dealers on older versions will be required to update before they can continue.")
        }
    }

    private func load() async {
        do {
            config = try await AdminAPI.shared.appUpdateConfig()
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func save() async {
        saving = true
        do {
            try await AdminAPI.shared.saveAppUpdate(config)
            status = "Update settings saved. No store release was published."
            AdminHaptics.success()
        } catch {
            status = error.localizedDescription
        }
        saving = false
    }
}
