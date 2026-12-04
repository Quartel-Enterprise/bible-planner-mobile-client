import SwiftUI

/// The Books tab while the books load: the testament picker and two groups of rows.
struct BooksSkeleton: View {
    let label: String
    let maxWidth: CGFloat

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                SkeletonBlock(height: 36, cornerRadius: 18)
                SkeletonBlock(height: 300, cornerRadius: GroupedCard.cornerRadius)
                SkeletonBlock(height: 300, cornerRadius: GroupedCard.cornerRadius)
            }
            .padding()
            .frame(maxWidth: maxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollDisabled(true)
        .background(Color(uiColor: .systemGroupedBackground))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}
