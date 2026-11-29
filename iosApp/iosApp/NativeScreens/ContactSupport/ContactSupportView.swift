import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the contact support ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class ContactSupportScreenModel {
    private(set) var state: ContactSupportUiState? = nil
    /// Goes up by one on each `NotifyEmailCopied` action, so the view shows that the address was copied.
    private(set) var emailCopiedCount = 0

    @ObservationIgnored private let connection = ViewModelConnection<ContactSupportViewModel> {
        try NativeViewModels.shared.createContactSupport()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: ContactSupportUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    private func handle(_ action: ContactSupportUiAction) {
        if let openLink = action as? ContactSupportUiActionOpenLink {
            guard let url = URL(string: openLink.url) else { return }
            UIApplication.shared.open(url)
        } else if let copy = action as? ContactSupportUiActionCopy {
            UIPasteboard.general.string = copy.text
        } else if action is ContactSupportUiActionNotifyEmailCopied {
            emailCopiedCount += 1
        }
    }
}

/// The contact support sheet: the support address, what the email will include, and the buttons to send or copy it.
struct ContactSupportView: View {
    private let copiedNoticeDuration: Duration = .seconds(2)

    let model: ContactSupportScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var isCopiedNoticeShown = false

    var body: some View {
        let strings = ContactSupportText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(ContactSupportUiEventOnDismiss.shared) }
        ) {
            ContactSupportList(state: model.state, strings: strings, onEvent: model.send)
                .overlay(alignment: .bottom) {
                    if isCopiedNoticeShown {
                        CopiedNotice(text: strings.text("email_copied"))
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                    }
                }
        }
        .task(id: model.emailCopiedCount) {
            guard model.emailCopiedCount > 0 else { return }
            AccessibilityNotification.Announcement(strings.text("email_copied")).post()
            withAnimation { isCopiedNoticeShown = true }
            // Cancelled by a new copy, which shows the notice for its own full duration.
            try? await Task.sleep(for: copiedNoticeDuration)
            guard !Task.isCancelled else { return }
            withAnimation { isCopiedNoticeShown = false }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ContactSupportList: View {
    let state: ContactSupportUiState?
    let strings: ContactSupportText
    let onEvent: (ContactSupportUiEvent) -> Void

    var body: some View {
        List {
            Section {
                Label {
                    Text(strings.text("description"))
                        .foregroundStyle(.secondary)
                } icon: {
                    Image(systemName: "envelope.fill")
                        .foregroundStyle(Color.accentColor)
                }
            }
            Section {
                HStack {
                    LabeledContent(strings.text("email_to"), value: SupportContact.shared.EMAIL)
                    Button {
                        onEvent(ContactSupportUiEventOnCopyEmailClick.shared)
                    } label: {
                        Image(systemName: "doc.on.doc")
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel(strings.text("copy_email"))
                }
            }
            if let state {
                Section(strings.text("diagnostics_header")) {
                    LabeledContent(strings.text("app_version_label"), value: state.appVersion)
                    LabeledContent(strings.text("platform_label"), value: strings.platformName(state.platform))
                    LabeledContent(strings.text("language_label"), value: strings.languageName(state))
                    LabeledContent(strings.text("account_label"), value: strings.accountText(state.accountStatusModel))
                    LabeledContent(strings.text("subscription_label"), value: strings.subscriptionText(state))
                }
            }
            Section {
                Button {
                    onEvent(ContactSupportUiEventOnSendEmailClick.shared)
                } label: {
                    Label(strings.text("open_email"), systemImage: "envelope")
                }
                Button {
                    onEvent(ContactSupportUiEventOnCopyEmailClick.shared)
                } label: {
                    Label(strings.text("copy_email"), systemImage: "doc.on.doc")
                }
            }
        }
    }
}

private struct CopiedNotice: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "checkmark.circle.fill")
            .font(.subheadline.weight(.medium))
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(.regularMaterial, in: Capsule())
            .padding(.bottom, 16)
            .accessibilityHidden(true)
    }
}
