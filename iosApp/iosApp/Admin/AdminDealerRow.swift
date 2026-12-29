import SwiftUI

struct AdminDealerRow: View {
    let dealer: AdminDealer

    var body: some View {
        HStack(alignment: .center, spacing: 12) {
            AdminAvatarView(url: dealer.logoUrl, name: dealer.title)
            VStack(alignment: .leading, spacing: 3) {
                Text(dealer.title)
                    .font(.body)
                    .bold()
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                Text(subtitle)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
                HStack(spacing: 8) {
                    AdminStatusLabel(text: dealer.accountLabel, tone: dealer.status == 1 ? .success : .warning)
                    AdminStatusLabel(text: dealer.verificationLabel, tone: dealer.gstVerified ? .success : .neutral)
                }
                if !meta.isEmpty {
                    Text(meta)
                        .font(.footnote)
                        .foregroundStyle(.tertiary)
                        .lineLimit(1)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    private var subtitle: String {
        [dealer.contactPerson, dealer.mobile, dealer.place]
            .filter { !$0.isEmpty }
            .joined(separator: " · ")
    }

    private var meta: String {
        var parts: [String] = []
        if !dealer.createdLabel.isEmpty { parts.append("Registered \(dealer.createdLabel)") }
        if !dealer.lastActiveLabel.isEmpty { parts.append("Active \(dealer.lastActiveLabel)") }
        return parts.joined(separator: " · ")
    }
}
