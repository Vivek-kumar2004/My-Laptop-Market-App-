import SwiftUI

struct AdminAvatarView: View {
    let url: String
    let name: String
    var size: CGFloat = 40

    var body: some View {
        Group {
            if let imageURL = URL(string: url), !url.isEmpty {
                AsyncImage(url: imageURL) { phase in
                    switch phase {
                    case .success(let image):
                        image.resizable().scaledToFill()
                    default:
                        initials
                    }
                }
            } else {
                initials
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .accessibilityHidden(true)
    }

    private var initials: some View {
        ZStack {
            Circle().fill(Color(.tertiarySystemFill))
            Text(letters)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
        }
    }

    private var letters: String {
        let parts = name.split(separator: " ").prefix(2)
        let value = parts.compactMap { $0.first }.map(String.init).joined()
        return value.isEmpty ? "D" : value.uppercased()
    }
}
