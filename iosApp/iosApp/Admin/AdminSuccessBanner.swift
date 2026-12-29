import SwiftUI

struct AdminSuccessBanner: View {
    let notice: AdminSuccessNotice
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .font(.title2)
                .foregroundStyle(.white)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(notice.title)
                    .font(.headline)
                    .foregroundStyle(.white)
                Text(notice.detail)
                    .font(.subheadline)
                    .foregroundStyle(.white.opacity(0.92))
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .background(AdminTheme.success, in: RoundedRectangle(cornerRadius: AdminTheme.tileRadius))
        .padding(.horizontal, AdminTheme.screenPadding)
        .safeAreaPadding(.top, 8)
        .transition(reduceMotion ? .opacity : .move(edge: .top).combined(with: .opacity))
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(notice.title) \(notice.detail)")
    }
}
