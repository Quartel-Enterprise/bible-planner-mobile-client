import Shared
import SwiftUI

/// The frame both studies share: a spinner until the first state, the grouped background, and a navigation bar with
/// back and a title over the study's reference.
struct StudyScreenChrome<Content: View>: View {
    let isLoaded: Bool
    let title: String
    let subtitle: String?
    let backLabel: String
    let locale: Locale
    @ViewBuilder let content: () -> Content

    var body: some View {
        Group {
            if isLoaded {
                content()
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .background(Color(.systemGroupedBackground))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button {
                    NativeNavigator.shared.navigateBack()
                } label: {
                    Image(systemName: "chevron.backward")
                }
                .accessibilityLabel(backLabel)
            }
            ToolbarItem(placement: .principal) {
                VStack(spacing: 0) {
                    Text(title)
                        .font(.headline)
                    if let subtitle {
                        Text(subtitle)
                            .font(.caption)
                            .foregroundStyle(Color.accentColor)
                    }
                }
                .accessibilityElement(children: .combine)
                .accessibilityAddTraits(.isHeader)
            }
        }
        .environment(\.locale, locale)
    }
}
