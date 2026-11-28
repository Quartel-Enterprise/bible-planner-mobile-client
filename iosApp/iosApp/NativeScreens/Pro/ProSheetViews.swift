import Shared
import SwiftUI

/*
 * The sheets that lead to the paywall or follow it. Each reads the in-app language once: they cover the screen, so
 * the app language screen can't open while one shows.
 */

/// Why a free feature stops here, with the way to Pro and the way back.
struct PaywallTeaserView: View {
    /// nil for a reason this app doesn't know yet, which shows the paywall's general pitch.
    let reason: TeaserReasonKind?
    let onEvent: (any PaywallTeaserUiEvent) -> Void
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        SheetScrollLayout {
            SheetIconHeader(
                systemImage: "crown.fill",
                title: strings.teaserTitle(reason),
                message: strings.teaserBody(reason)
            )
            VStack(spacing: 8) {
                Button {
                    onEvent(PaywallTeaserUiEventOnSubscribeClick.shared)
                } label: {
                    WideButtonLabel(title: strings.text("teaser_subscribe"), systemImage: "crown.fill")
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                Button(strings.teaserDismiss(reason)) {
                    onEvent(PaywallTeaserUiEventOnDismiss.shared)
                }
                .controlSize(.large)
            }
        }
        .environment(\.locale, localization.locale)
    }
}

/// Shown once a purchase or a restore unlocks Pro.
struct CongratsView: View {
    let onEvent: (any CongratsUiEvent) -> Void
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        SheetScrollLayout {
            SheetIconHeader(
                systemImage: "checkmark.seal.fill",
                title: strings.text("congrats_title"),
                message: strings.text("congrats_message")
            )
            Button {
                onEvent(CongratsUiEventOnStartExploring.shared)
            } label: {
                WideButtonLabel(title: strings.text("congrats_button"))
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
        }
        .environment(\.locale, localization.locale)
    }
}

/// Unlocks one study or chapter: with Pro, with a rewarded video, or for free when no video can show.
struct StudyUnlockView: View {
    let model: NativeScreenModel<StudyUnlockViewModel, StudyUnlockUiState, any StudyUnlockUiEvent>
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        Group {
            if let state = model.state {
                StudyUnlockContent(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .environment(\.locale, localization.locale)
    }
}

private struct StudyUnlockContent: View {
    let state: StudyUnlockUiState
    let strings: ProText
    let onEvent: (any StudyUnlockUiEvent) -> Void

    private var video: StudyUnlockVideoKind? {
        StudyUnlockVideoKind(state.videoState)
    }

    var body: some View {
        SheetScrollLayout {
            SheetIconHeader(
                systemImage: "lock.open.fill",
                title: strings.studyUnlockTitle(state.surface),
                message: strings.studyUnlockBody(state.surface)
            )
            VStack(spacing: 8) {
                Button {
                    onEvent(StudyUnlockUiEventOnSubscribeClick.shared)
                } label: {
                    WideButtonLabel(title: strings.text("teaser_subscribe"), systemImage: "crown.fill")
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(video == .playing)
                unlockButton
                Text(strings.videoCaption(state))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                Button(strings.text("not_now")) {
                    onEvent(StudyUnlockUiEventOnDismiss.shared)
                }
                .controlSize(.large)
                .disabled(video == .playing)
            }
        }
        // A pop while the video plays would lose the reward, so the sheet stays until the video ends.
        .interactiveDismissDisabled(video == .playing)
    }

    @ViewBuilder
    private var unlockButton: some View {
        if state.isFreeUnlockShown {
            Button {
                onEvent(StudyUnlockUiEventOnUnlockWithoutVideoClick.shared)
            } label: {
                WideButtonLabel(title: strings.text("study_unlock_listen_free"), systemImage: "headphones")
            }
            .buttonStyle(.bordered)
            .controlSize(.large)
        } else {
            Button {
                onEvent(StudyUnlockUiEventOnWatchVideoClick.shared)
            } label: {
                HStack(spacing: 8) {
                    if video == .loading || video == .playing {
                        ProgressView()
                    }
                    WideButtonLabel(
                        title: strings.text("study_unlock_watch_video"),
                        systemImage: video == .loading || video == .playing ? nil : "play.circle.fill"
                    )
                }
            }
            .buttonStyle(.bordered)
            .controlSize(.large)
            .disabled(video != .ready)
        }
    }
}
