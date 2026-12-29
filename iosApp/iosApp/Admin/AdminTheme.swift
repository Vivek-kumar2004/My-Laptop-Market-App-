import SwiftUI
import UIKit

enum AdminTheme {
    static let accent = Color(red: 7 / 255, green: 103 / 255, blue: 216 / 255)
    static let success = Color(red: 22 / 255, green: 128 / 255, blue: 74 / 255)
    static let warning = Color(red: 180 / 255, green: 83 / 255, blue: 9 / 255)
    static let danger = Color(red: 185 / 255, green: 28 / 255, blue: 28 / 255)
    static let pending = Color(red: 161 / 255, green: 98 / 255, blue: 7 / 255)

    static let rowMinHeight: CGFloat = 44
    static let screenPadding: CGFloat = 16
    static let tileRadius: CGFloat = 12
    static let sectionSpacing: CGFloat = 20
}

enum AdminHaptics {
    static func light() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    static func success() {
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }

    static func warning() {
        UINotificationFeedbackGenerator().notificationOccurred(.warning)
    }
}

struct AdminStatusLabel: View {
    let text: String
    let tone: Tone

    enum Tone {
        case neutral, success, warning, danger, accent
    }

    var body: some View {
        Text(text)
            .font(.caption)
            .foregroundStyle(color)
            .accessibilityLabel(text)
    }

    private var color: Color {
        switch tone {
        case .neutral: return .secondary
        case .success: return AdminTheme.success
        case .warning: return AdminTheme.warning
        case .danger: return AdminTheme.danger
        case .accent: return AdminTheme.accent
        }
    }
}

struct AdminEmptyState: View {
    let title: String
    let systemImage: String
    let detail: String

    var body: some View {
        ContentUnavailableView(title, systemImage: systemImage, description: Text(detail))
    }
}

struct AdminErrorState: View {
    let message: String
    let retry: () -> Void

    var body: some View {
        ContentUnavailableView {
            Label("Could not load", systemImage: "exclamationmark.triangle")
        } description: {
            Text(message)
        } actions: {
            Button("Try Again", action: retry)
        }
    }
}

struct AdminLoadingState: View {
    let title: String

    var body: some View {
        VStack(spacing: 12) {
            ProgressView()
            Text(title)
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}

struct AdminMetricTile: View {
    let title: String
    let value: Int?
    var urgent: Bool = false

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(valueText)
                .font(.title2)
                .bold()
                .monospacedDigit()
                .foregroundStyle(urgent && (value ?? 0) > 0 ? AdminTheme.warning : Color.primary)
            Text(title)
                .font(.footnote)
                .foregroundStyle(.secondary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, minHeight: 64, alignment: .leading)
        .padding(10)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title), \(valueText)")
    }

    private var valueText: String {
        guard let value else { return "—" }
        return value.formatted()
    }
}

struct AdminSectionHeader: View {
    let title: String

    var body: some View {
        Text(title)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 4)
    }
}

extension View {
    func adminScreenBackground() -> some View {
        background(Color(.systemGroupedBackground))
    }

    func adminPushedScreen() -> some View {
        toolbar(.hidden, for: .tabBar)
            .scrollDismissesKeyboard(.interactively)
    }

    func adminHitTarget() -> some View {
        frame(minWidth: AdminTheme.rowMinHeight, minHeight: AdminTheme.rowMinHeight)
            .contentShape(Rectangle())
    }
}
