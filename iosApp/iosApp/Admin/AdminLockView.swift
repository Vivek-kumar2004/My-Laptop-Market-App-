import SwiftUI

struct AdminLockView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var username = ""
    @State private var password = ""
    @State private var showPassword = false
    @State private var loading = false
    @State private var error = ""
    @FocusState private var focused: Field?

    private enum Field { case username, password }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text("Unlock MLM Admin to continue.")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                if AdminBiometricAuth.isAvailable && !showPassword {
                    Section {
                        Button("Unlock with \(AdminBiometricAuth.biometryName)") {
                            Task { await unlockWithBiometrics() }
                        }
                        Button("Try \(AdminBiometricAuth.biometryName) again") {
                            Task { await unlockWithBiometrics() }
                        }
                        Button("Use password") {
                            showPassword = true
                            username = model.session?.username ?? ""
                        }
                    }
                } else {
                    Section {
                        TextField("Username", text: $username)
                            .textContentType(.username)
                            .textInputAutocapitalization(.never)
                            .focused($focused, equals: .username)
                        SecureField("Password", text: $password)
                            .textContentType(.password)
                            .focused($focused, equals: .password)
                    } footer: {
                        Text("Your password is checked by the server and is never stored on this iPhone.")
                    }
                    Section {
                        Button(action: unlockWithPassword) {
                            if loading {
                                ProgressView().frame(maxWidth: .infinity)
                            } else {
                                Text("Unlock").frame(maxWidth: .infinity)
                            }
                        }
                        .disabled(loading || username.isEmpty || password.isEmpty)
                        if AdminBiometricAuth.isAvailable {
                            Button("Try \(AdminBiometricAuth.biometryName) again") {
                                showPassword = false
                                Task { await unlockWithBiometrics() }
                            }
                        }
                    }
                }
                if !error.isEmpty {
                    Section {
                        Text(error).foregroundStyle(AdminTheme.danger)
                    }
                }
            }
            .navigationTitle("MLM Admin")
            .scrollDismissesKeyboard(.interactively)
            .task {
                username = model.session?.username ?? ""
                if AdminBiometricAuth.isAvailable {
                    await unlockWithBiometrics()
                } else {
                    showPassword = true
                }
            }
        }
    }

    private func unlockWithBiometrics() async {
        error = ""
        let ok = await AdminBiometricAuth.authenticate(reason: "Unlock MLM Admin")
        if ok {
            AdminFaceIDSettings.isEnabled = true
            AdminFaceIDSettings.hasOffered = true
            model.unlock()
            AdminHaptics.success()
            await model.restoreSessionIfNeeded()
        } else {
            error = "\(AdminBiometricAuth.biometryName) did not succeed. Try again or use your password."
            AdminHaptics.warning()
        }
    }

    private func unlockWithPassword() {
        guard !loading else { return }
        loading = true
        error = ""
        Task {
            do {
                let session = try await AdminAPI.shared.login(username: username, password: password)
                password = ""
                model.signedIn(session)
                model.unlock()
                AdminHaptics.success()
            } catch {
                self.error = error.localizedDescription
                AdminHaptics.warning()
            }
            loading = false
        }
    }
}
