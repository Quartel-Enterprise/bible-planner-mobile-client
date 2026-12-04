import SwiftUI

/// The overview while the plan loads: blocks the size of today's reading and of the progress card.
struct ReadingPlanOverviewSkeleton: View {
    let label: String
    let isCompact: Bool

    var body: some View {
        ReadingPlanSkeletonSection(height: isCompact ? 150 : 186, label: label)
        ReadingPlanSkeletonSection(height: isCompact ? 88 : 150, label: nil)
    }
}

/// The weeks while the plan loads: the open week and a closed one after it.
struct ReadingPlanWeeksSkeleton: View {
    var body: some View {
        ReadingPlanSkeletonSection(height: 300, label: nil)
        ReadingPlanSkeletonSection(height: 64, label: nil)
    }
}

/// One placeholder in the place of a list section's card.
private struct ReadingPlanSkeletonSection: View {
    private let cornerRadius: CGFloat = 20

    let height: CGFloat
    /// What VoiceOver reads for the loading screen, on the one placeholder that speaks for all of them.
    let label: String?

    var body: some View {
        Section {
            row
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
        }
    }

    @ViewBuilder
    private var row: some View {
        let block = SkeletonBlock(height: height, cornerRadius: cornerRadius)
        if let label {
            // Around the block, which hides itself from VoiceOver.
            Color.clear
                .frame(height: height)
                .overlay { block }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(label)
        } else {
            block
        }
    }
}
