import Shared
import SwiftUI

/// The Profile tab: the account, annotations, Pro, the preferences, support, the app, and the account's data.
struct ProfileView: View {
    @Bindable var model: ProfileScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProfileText(localization: localization)
        Group {
            if let state = model.state {
                ProfileList(state: state, strings: strings, model: model)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .navigationTitle(strings.text("title"))
        .alert(model.alert.map(strings.alertText) ?? "", isPresented: $model.isAlertShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ProfileList: View {
    /// Keeps the rows from stretching across a wide iPad screen.
    private let regularContentMaxWidth: CGFloat = 700

    let state: ProfileUiState
    let strings: ProfileText
    let model: ProfileScreenModel

    @State private var contentWidth: CGFloat = 0

    private var isLoggedIn: Bool {
        state.accountStatusModel is AccountStatusModelLoggedIn
    }

    var body: some View {
        List {
            ProfileAccountSection(account: state.accountStatusModel, strings: strings, onEvent: model.send)
            annotationsSection
            ProfileProSection(state: state, strings: strings, model: model)
            preferencesSection
            supportSection
            appSection
            if loadedBool(NativeLoadable.shared.valueOrNull(loadable: state.isInstagramLinkVisible)) {
                Section(strings.text("social_section")) {
                    ProfileRow(
                        title: strings.text("instagram"),
                        systemImage: "camera",
                        tint: .pink,
                        accessory: .externalLink,
                        action: { model.select(.instagram) }
                    )
                }
            }
            accountDataSection
            if isLoggedIn {
                Section {
                    Button(role: .destructive) {
                        model.send(ProfileUiEventOnLogoutClick.shared)
                    } label: {
                        Label(strings.text("logout_button"), systemImage: "rectangle.portrait.and.arrow.right")
                            .frame(maxWidth: .infinity)
                    }
                }
            }
            Section {
            } footer: {
                ProfileLegalFooter(state: state, strings: strings, onSelect: model.select)
            }
        }
        .groupedList()
        .contentMargins(.horizontal, max((contentWidth - regularContentMaxWidth) / 2, 0), for: .scrollContent)
        .onGeometryChange(for: CGFloat.self) { geometry in
            geometry.size.width
        } action: { width in
            contentWidth = width
        }
    }

    private var annotationsSection: some View {
        Section {
            let summary = NativeLoadable.shared.valueOrNull(loadable: state.annotationsSummary) as? AnnotationsSummaryModel
            Button {
                model.select(.annotations)
            } label: {
                HStack(spacing: 12) {
                    ProfileIconTile(systemImage: "bookmark.fill", tint: .orange)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(strings.text("annotations_option"))
                            .foregroundStyle(.primary)
                        if let summary {
                            Text(strings.annotationsSummary(summary))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                            if let otherVersions = strings.otherVersionsSummary(summary) {
                                Text(otherVersions)
                                    .font(.footnote)
                                    .foregroundStyle(Color.accentColor)
                            }
                        } else {
                            Text(verbatim: "Placeholder summary text")
                                .font(.footnote)
                                .redacted(reason: .placeholder)
                                .accessibilityHidden(true)
                        }
                    }
                    Spacer(minLength: 8)
                    ProfileChevron()
                }
                .contentShape(Rectangle())
            }
        }
    }

    private var preferencesSection: some View {
        Section(strings.text("preferences")) {
            ProfileRow(
                title: strings.text("theme_option"),
                systemImage: "paintpalette.fill",
                tint: .blue,
                subtitle: strings.themeSubtitle(state),
                isSubtitleLoading: NativeLoadable.shared.isLoading(loadable: state.theme),
                action: { model.select(.theme) }
            )
            ProfileRow(
                title: strings.text("app_language_option"),
                systemImage: "globe",
                tint: .blue,
                subtitle: strings.languageSubtitle(state),
                isSubtitleLoading: NativeLoadable.shared.isLoading(loadable: state.selectedLanguage),
                action: { model.select(.appLanguage) }
            )
            ProfileRow(
                title: strings.text("bible_version_option"),
                systemImage: "book.fill",
                tint: .brown,
                subtitle: strings.bibleVersionSubtitle(state),
                isSubtitleLoading: NativeLoadable.shared.isLoading(loadable: state.bibleVersionName),
                action: { model.select(.bibleVersion) }
            )
            ProfileRow(
                title: strings.text("start_date"),
                systemImage: "calendar",
                tint: .red,
                subtitle: strings.planStartDateSubtitle(state),
                isSubtitleLoading: NativeLoadable.shared.isLoading(loadable: state.planStartDate),
                action: { model.select(.editPlanStartDay) }
            )
            ProfileRow(
                title: strings.text("study_suggestion_option"),
                systemImage: "sparkles",
                tint: .purple,
                subtitle: strings.studySuggestionSubtitle(state),
                isSubtitleLoading: NativeLoadable.shared.isLoading(loadable: state.studySuggestion),
                action: { model.select(.studySuggestion) }
            )
        }
    }

    private var supportSection: some View {
        Section(strings.text("support_section")) {
            ProfileRow(
                title: strings.text("contact_support_option"),
                systemImage: "envelope.fill",
                tint: .green,
                action: { model.select(.contactSupport) }
            )
            ProfileRow(
                title: strings.text("rate_app_option"),
                systemImage: "star.bubble.fill",
                tint: .yellow,
                accessory: .externalLink,
                action: { model.select(.rateApp) }
            )
        }
    }

    private var appSection: some View {
        Section(strings.text("app_section")) {
            if state.isUpdateRowVisible {
                ProfileRow(
                    title: strings.text("check_for_updates_option"),
                    systemImage: "arrow.down.circle.fill",
                    tint: .gray,
                    subtitle: state.isCheckingForUpdate
                        ? strings.text("check_for_updates_checking")
                        : strings.format("check_for_updates_subtitle", state.appVersion),
                    accessory: state.isCheckingForUpdate ? .progress : .chevron,
                    action: { model.select(.checkForUpdate) }
                )
            }
            ProfileRow(
                title: strings.text("release_notes_option"),
                systemImage: "doc.text.fill",
                tint: .gray,
                subtitle: strings.text("release_notes_subtitle"),
                action: { model.select(.releaseNotes) }
            )
        }
    }

    private var accountDataSection: some View {
        Section(strings.text("account_data_section")) {
            ProfileRow(
                title: strings.text("delete_progress_option"),
                systemImage: "trash.fill",
                tint: .gray,
                subtitle: strings.text("delete_progress_subtitle"),
                action: { model.select(.deleteProgress) }
            )
            if isLoggedIn {
                ProfileRow(
                    title: strings.text("delete_account_option"),
                    systemImage: "person.crop.circle.badge.xmark",
                    tint: .red,
                    subtitle: strings.text("delete_account_subtitle"),
                    isDestructive: true,
                    action: { model.select(.deleteAccount) }
                )
            }
        }
    }
}

/// A loaded Kotlin Boolean read through `NativeLoadable`: false while it loads.
private func loadedBool(_ value: Any?) -> Bool {
    (value as? NSNumber)?.boolValue ?? false
}

/// Pro and donating, under one header once the shared state knows whether donating is offered.
private struct ProfileProSection: View {
    let state: ProfileUiState
    let strings: ProfileText
    let model: ProfileScreenModel

    private var shouldShowDonate: Bool {
        loadedBool(NativeLoadable.shared.valueOrNull(loadable: state.shouldShowDonateOption))
    }

    private var isProCardVisible: Bool {
        loadedBool(NativeLoadable.shared.valueOrNull(loadable: state.isProCardVisible))
    }

    var body: some View {
        if isProCardVisible || shouldShowDonate {
            Section {
                if isProCardVisible {
                    proRow
                }
                if shouldShowDonate {
                    ProfileRow(
                        title: strings.text("donate_option"),
                        systemImage: "heart.fill",
                        tint: .pink,
                        subtitle: strings.text("donate_subtitle"),
                        action: { model.select(.donate) }
                    )
                }
            } header: {
                Text(strings.text(shouldShowDonate ? "pro_and_support" : "pro_section"))
            }
        }
    }

    @ViewBuilder
    private var proRow: some View {
        if NativeLoadable.shared.isLoading(loadable: state.subscriptionStatus) {
            ProfileRow(
                title: strings.text("become_pro"),
                systemImage: "star.fill",
                tint: .accentColor,
                isSubtitleLoading: true,
                action: {}
            )
            .redacted(reason: .placeholder)
        } else {
            switch NativeLoadable.shared.valueOrNull(loadable: state.subscriptionStatus) {
            case is SubscriptionStatusPro:
                ProfileRow(
                    title: strings.text("you_re_pro"),
                    systemImage: "star.fill",
                    tint: .accentColor,
                    subtitle: strings.text("pro_description"),
                    action: { model.send(ProfileUiEventOnProCardClick.shared) }
                )
            case is SubscriptionStatusFree:
                ProfileRow(
                    title: strings.text("become_pro"),
                    systemImage: "star.fill",
                    tint: .accentColor,
                    subtitle: strings.text("become_pro_subtitle"),
                    action: { model.select(.becomePro) }
                )
            default:
                EmptyView()
            }
        }
    }
}

/// The legal links and the app version under the last section, like the fine print of the Settings app.
private struct ProfileLegalFooter: View {
    let state: ProfileUiState
    let strings: ProfileText
    let onSelect: (ProfileOptionItemType) -> Void

    var body: some View {
        VStack(spacing: 8) {
            // On one line while the links fit, one per line at large text sizes.
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 12) { links }
                VStack(spacing: 8) { links }
            }
            Text(strings.format("app_version", state.appVersion))
        }
        .font(.footnote)
        .frame(maxWidth: .infinity)
        .padding(.top, 8)
    }

    @ViewBuilder
    private var links: some View {
        Group {
            Button(strings.text("privacy_policy")) { onSelect(.privacyPolicy) }
            Button(strings.text("terms_of_service")) { onSelect(.terms) }
            if state.isPrivacyOptionsVisible {
                Button(strings.text("privacy_options")) { onSelect(.privacyOptions) }
            }
        }
        .buttonStyle(.borderless)
    }
}
