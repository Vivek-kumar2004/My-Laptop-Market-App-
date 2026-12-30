import SwiftUI

struct AdminSecurityView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var faceIDEnabled = AdminFaceIDSettings.isEnabled
    @State private var message = ""
    @State private var busy = false

    var body: some View {
        Form {
            Section {
                Toggle("Unlock with \(AdminBiometricAuth.biometryName)", isOn: $faceIDEnabled)
                    .disabled(busy || !AdminBiometricAuth.isAvailable)
                    .onChange(of: faceIDEnabled) { _, enabled in
                        Task { await updateFaceID(enabled) }
                    }
            } footer: {
                Text(footerText)
            }
            Section("Session") {
                LabeledContent("Signed in as", value: model.session?.username ?? "—")
                Text("The administrator session is stored in the iPhone Keychain. Passwords are never saved.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                Text("MLM Admin stays signed in for up to 90 days, asks for \(AdminBiometricAuth.biometryName) at launch, and locks after five minutes in the background.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            if !message.isEmpty {
                Section { Text(message) }
            }
        }
        .navigationTitle("Security")
        .onAppear { faceIDEnabled = AdminFaceIDSettings.isEnabled }
    }

    private var footerText: String {
        if !AdminBiometricAuth.isAvailable {
            return "\(AdminBiometricAuth.biometryName) is not available on this iPhone. Sign in with your username and password."
        }
        return "When this is on, MLM Admin asks for \(AdminBiometricAuth.biometryName) at launch, after a background lock, and before password resets or campaign sends."
    }

    private func updateFaceID(_ enabled: Bool) async {
        guard enabled != AdminFaceIDSettings.isEnabled else { return }
        busy = true
        if enabled {
            let ok = await AdminBiometricAuth.authenticate(reason: "Enable \(AdminBiometricAuth.biometryName) for MLM Admin")
            if ok {
                AdminFaceIDSettings.isEnabled = true
                AdminFaceIDSettings.hasOffered = true
                message = "\(AdminBiometricAuth.biometryName) is on."
                AdminHaptics.success()
            } else {
                faceIDEnabled = false
                message = "\(AdminBiometricAuth.biometryName) was not enabled."
                AdminHaptics.warning()
            }
        } else {
            let ok = AdminBiometricAuth.isAvailable
                ? await AdminBiometricAuth.authenticate(reason: "Turn off \(AdminBiometricAuth.biometryName) for MLM Admin")
                : true
            if ok {
                AdminFaceIDSettings.isEnabled = false
                message = "\(AdminBiometricAuth.biometryName) is off."
            } else {
                faceIDEnabled = true
                message = "\(AdminBiometricAuth.biometryName) is still on."
            }
        }
        busy = false
    }
}
