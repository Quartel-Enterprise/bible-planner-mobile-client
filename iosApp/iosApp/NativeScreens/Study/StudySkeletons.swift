import SwiftUI

/// Which study a loading screen stands for, so its skeleton has that study's shape.
enum StudySkeletonKind {
    case day
    case chapter
}

/// A study while it loads: blocks in the shape of the study it becomes, labelled once for VoiceOver.
struct StudySkeleton: View {
    private static let horizontalPadding: CGFloat = 16

    let kind: StudySkeletonKind
    let label: String

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                switch kind {
                case .day: day
                case .chapter: chapter
                }
            }
            .padding(.horizontal, Self.horizontalPadding)
            .padding(.top, 8)
            .frame(maxWidth: studyContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollDisabled(true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }

    /// The tabs, the overview's lines, a section label and the chapter and takeaway cards.
    @ViewBuilder
    private var day: some View {
        HStack(spacing: 12) {
            ForEach(0..<3, id: \.self) { _ in
                SkeletonBlock(height: 32)
            }
        }
        lines(widths: [1, 0.94, 0.72])
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: 110)
        SkeletonBlock(height: 132, cornerRadius: studyCardCornerRadius)
        SkeletonBlock(height: 56, cornerRadius: studyCardCornerRadius)
        SkeletonBlock(height: 150, cornerRadius: studyCardCornerRadius)
    }

    /// Two labelled paragraphs, the outline's card and the people and places chips.
    @ViewBuilder
    private var chapter: some View {
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: 90)
        lines(widths: [1, 0.95, 0.7])
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: 110)
        lines(widths: [0.88, 0.96, 0.54])
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: 110)
        SkeletonBlock(height: 196, cornerRadius: studyCardCornerRadius)
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: 170)
        HStack(spacing: 8) {
            ForEach([84, 92, 76] as [CGFloat], id: \.self) { width in
                SkeletonBlock(height: 32, cornerRadius: 16)
                    .frame(width: width)
            }
        }
    }

    /// Each line a share of the text column: the scroll view's width, kept to the column's and less its padding, so a
    /// line never runs past the blocks beside it on an iPad or a Mac.
    private func lines(widths: [CGFloat]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(Array(widths.enumerated()), id: \.offset) { _, width in
                SkeletonBlock(height: 14, cornerRadius: 7)
                    .containerRelativeFrame(.horizontal, alignment: .leading) { length, _ in
                        max((min(length, studyContentMaxWidth) - 2 * Self.horizontalPadding) * width, 0)
                    }
            }
        }
    }
}
