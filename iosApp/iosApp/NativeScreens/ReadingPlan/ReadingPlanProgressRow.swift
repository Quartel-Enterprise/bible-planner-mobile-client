import Shared
import SwiftUI

/// How much of the plan is read, the streak or the lapse, and a line of motivation.
struct ReadingPlanProgressRow: View {
    let state: ReadingPlanUiStateLoaded
    let strings: ReadingPlanText

    /// Compact, for the short screen of an iPhone on its side: its own title, a smaller ring and no motivation line.
    let isCompact: Bool

    @ScaledMetric(relativeTo: .title3) private var ringSize: CGFloat = 76
    @ScaledMetric(relativeTo: .title3) private var compactRingSize: CGFloat = 48

    var body: some View {
        if isCompact {
            compactContent
        } else {
            regularContent
        }
    }

    private var regularContent: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 16) {
                ReadingPlanProgressRing(fraction: fraction, label: percentText(maxFractionDigits: 2), lineWidth: 8)
                    .frame(width: ringSize, height: ringSize)
                VStack(alignment: .leading, spacing: 4) {
                    daysCompleted
                    daysRemaining
                    statusLabel
                }
            }
            Text(strings.motivation(state.motivationMessage))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .padding(.vertical, 6)
    }

    private var compactContent: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .firstTextBaseline) {
                Text(strings.text("progress_title"))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .textCase(.uppercase)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 8)
                statusLabel
            }
            HStack(spacing: 14) {
                ReadingPlanProgressRing(fraction: fraction, label: percentText(maxFractionDigits: 0), lineWidth: 6)
                    .frame(width: compactRingSize, height: compactRingSize)
                VStack(alignment: .leading, spacing: 0) {
                    daysCompleted
                    daysRemaining
                }
            }
        }
    }

    private var fraction: Double {
        Double(state.progress) / 100
    }

    private var daysCompleted: some View {
        Text(strings.format("progress_days_completed", Int(state.readDaysCount), Int(state.totalDaysCount)))
            .font(.headline)
    }

    private var daysRemaining: some View {
        Text(strings.format("progress_days_remaining", max(Int(state.totalDaysCount) - Int(state.readDaysCount), 0)))
            .font(.subheadline)
            .foregroundStyle(.secondary)
    }

    /// The small ring has no room for decimals. Rounded down, so a plan with a day left never reads 100%.
    private func percentText(maxFractionDigits: Int) -> String {
        fraction.formatted(
            .percent
                .precision(.fractionLength(0...maxFractionDigits))
                .rounded(rule: .down)
                .locale(strings.locale)
        )
    }

    @ViewBuilder
    private var statusLabel: some View {
        let status = state.planStatus
        if PlanModeKind(status.mode) == .behind, let daysSinceLastRead = status.daysSinceLastRead {
            HStack(spacing: 4) {
                Image(systemName: "clock")
                    .accessibilityHidden(true)
                Text(strings.format("no_read_for_days", Int(daysSinceLastRead.int32Value)))
            }
            .font(.footnote)
            .foregroundStyle(.secondary)
        } else if status.shownStreakDays > 0 {
            // Why: a `Label` in a list row reserves the row's icon column, which pushes the text away from the flame.
            HStack(spacing: 4) {
                Image(systemName: "flame.fill")
                    .foregroundStyle(Color(.streakGold))
                    .accessibilityHidden(true)
                Text(strings.format("streak_days_label", Int(status.shownStreakDays)))
            }
            .font(.footnote)
            .foregroundStyle(.secondary)
        }
    }
}

private struct ReadingPlanProgressRing: View {
    let fraction: Double
    let label: String
    let lineWidth: CGFloat

    var body: some View {
        ZStack {
            Circle()
                .stroke(Color.secondary.opacity(0.2), lineWidth: lineWidth)
            Circle()
                .trim(from: 0, to: min(max(fraction, 0), 1))
                .stroke(Color.accentColor, style: StrokeStyle(lineWidth: lineWidth, lineCap: .round))
                .rotationEffect(.degrees(-90))
            Text(label)
                .font(.subheadline.weight(.semibold))
                .monospacedDigit()
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                .padding(lineWidth * 1.5)
        }
        .animation(.easeInOut, value: fraction)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}
