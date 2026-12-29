import SwiftUI

struct AdminApprovalsView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var dealers: [AdminDealer] = []
    @State private var loading = true
    @State private var error = ""
    @State private var selected: AdminDealer?
    @State private var rejectReason = ""
    @State private var infoRequest = ""
    @State private var actionError = ""
    @State private var busy = false

    var body: some View {
        List {
            if loading && dealers.isEmpty {
                AdminLoadingState(title: "Loading approvals")
                    .frame(height: 140)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && dealers.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load() } })
                    .listRowBackground(Color.clear)
            } else if dealers.isEmpty {
                AdminEmptyState(title: "Inbox clear", systemImage: "checkmark.circle", detail: "No dealers are waiting for approval.")
                    .listRowBackground(Color.clear)
            } else {
                ForEach(dealers) { dealer in
                    VStack(alignment: .leading, spacing: 10) {
                        NavigationLink(value: AdminRoute.dealer(dealer.id)) {
                            AdminDealerRow(dealer: dealer)
                        }
                        HStack(spacing: 8) {
                            Button("Approve") { Task { await approve(dealer) } }
                                .buttonStyle(.borderedProminent)
                                .adminHitTarget()
                            Button("Reject") { selected = dealer; rejectReason = "" }
                                .buttonStyle(.bordered)
                                .tint(AdminTheme.danger)
                                .adminHitTarget()
                            Button("Request info") { selected = dealer; infoRequest = "Please share the missing business details." }
                                .buttonStyle(.bordered)
                                .adminHitTarget()
                        }
                        .disabled(busy)
                    }
                    .padding(.vertical, 6)
                }
            }
            if !actionError.isEmpty {
                Text(actionError).foregroundStyle(AdminTheme.danger)
            }
        }
        .navigationTitle("Approvals")
        .refreshable { await load() }
        .task { await load() }
        .alert("Reject dealer", isPresented: Binding(
            get: { selected != nil && infoRequest.isEmpty },
            set: { if !$0 { selected = nil } }
        )) {
            TextField("Reason", text: $rejectReason)
            Button("Reject", role: .destructive) {
                if let selected { Task { await reject(selected) } }
            }
            Button("Cancel", role: .cancel) { selected = nil }
        } message: {
            Text("The dealer will see this reason.")
        }
        .sheet(isPresented: Binding(
            get: { selected != nil && !infoRequest.isEmpty },
            set: { if !$0 { selected = nil; infoRequest = "" } }
        )) {
            NavigationStack {
                Form {
                    TextField("What should the dealer send?", text: $infoRequest, axis: .vertical)
                        .lineLimit(4...)
                }
                .navigationTitle("Request information")
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Send") {
                            if let selected { Task { await requestInfo(selected) } }
                        }
                    }
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancel") { selected = nil; infoRequest = "" }
                    }
                }
            }
            .presentationDetents([.medium])
        }
    }

    private func load() async {
        if dealers.isEmpty { loading = true }
        do {
            let result = try await AdminAPI.shared.dealers(tab: "pending", query: "", page: 1)
            dealers = result.dealers
            error = ""
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }

    private func approve(_ dealer: AdminDealer) async {
        busy = true
        do {
            _ = try await AdminAPI.shared.approveDealer(dealer.id)
            AdminHaptics.success()
            await load()
        } catch {
            actionError = error.localizedDescription
        }
        busy = false
    }

    private func reject(_ dealer: AdminDealer) async {
        busy = true
        do {
            _ = try await AdminAPI.shared.rejectDealer(dealer.id, reason: rejectReason.ifEmpty("Application rejected"))
            selected = nil
            AdminHaptics.warning()
            await load()
        } catch {
            actionError = error.localizedDescription
        }
        busy = false
    }

    private func requestInfo(_ dealer: AdminDealer) async {
        busy = true
        do {
            _ = try await AdminAPI.shared.requestDealerInfo(dealer.id, instructions: infoRequest)
            selected = nil
            infoRequest = ""
            AdminHaptics.success()
            await load()
        } catch {
            actionError = error.localizedDescription
        }
        busy = false
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String { isEmpty ? fallback : self }
}
