import SwiftUI

struct AdminLoginView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var username = ""
    @State private var password = ""
    @State private var loading = false
    @State private var error = ""
    @FocusState private var focused: Field?

    private enum Field { case username, password }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text("Sign in to manage dealers, messages, and campaigns.")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Section {
                    TextField("Username", text: $username)
                        .textContentType(.username)
                        .textInputAutocapitalization(.never)
                        .focused($focused, equals: .username)
                    SecureField("Password", text: $password)
                        .textContentType(.password)
                        .focused($focused, equals: .password)
                } footer: {
                    Text("Use your MLM Admin account.")
                }
                if !error.isEmpty {
                    Section {
                        Text(error).foregroundStyle(AdminTheme.danger)
                    }
                }
                Section {
                    Button(action: signIn) {
                        if loading {
                            ProgressView()
                                .frame(maxWidth: .infinity)
                        } else {
                            Text("Sign In")
                                .frame(maxWidth: .infinity)
                        }
                    }
                    .disabled(loading || username.isEmpty || password.isEmpty)
                }
            }
            .navigationTitle("MLM Admin")
            .scrollDismissesKeyboard(.interactively)
            .onSubmit {
                if focused == .username { focused = .password }
                else { signIn() }
            }
        }
    }

    private func signIn() {
        guard !loading else { return }
        loading = true
        error = ""
        Task {
            do {
                let session = try await AdminAPI.shared.login(username: username, password: password)
                AdminHaptics.success()
                model.signedIn(session)
            } catch {
                self.error = error.localizedDescription
                AdminHaptics.warning()
            }
            loading = false
        }
    }
}
