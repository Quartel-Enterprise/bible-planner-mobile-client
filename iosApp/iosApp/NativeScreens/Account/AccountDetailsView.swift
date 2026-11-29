import Observation
import Shared
import SwiftUI

/// Keeps the account details ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class AccountDetailsScreenModel {
    private(set) var state: AccountDetailsUiState? = nil
    var message: AccountDetailsMessageKind? = nil

    @ObservationIgnored private let routeExit = RouteExit()
    @ObservationIgnored private let connection = ViewModelConnection<AccountDetailsViewModel> {
        try NativeViewModels.shared.createAccountDetails()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in
                    guard let snackbar = action as? AccountDetailsUiActionShowSnackbar else { return }
                    self?.message = AccountDetailsMessageKind(snackbar.message)
                },
            ]
        }
    }

    /// Whether the message's alert shows; the alert's own dismissal clears it.
    var isMessageShown: Bool {
        get { message != nil }
        set { if !newValue { message = nil } }
    }

    func send(_ event: AccountDetailsUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    /// Done or a swipe down: the ViewModel tracks the close and pops the route, or the route pops itself without one.
    func close() {
        routeExit.leave {
            guard let viewModel = connection.viewModel else {
                NativeNavigator.shared.navigateBack()
                return
            }
            viewModel.onEvent(event: AccountDetailsUiEventOnClose.shared)
        }
    }

    func clear() {
        connection.clear()
    }
}

/// The account details sheet: how the account signs in and since when, the devices signed in to it, and signing out.
struct AccountDetailsView: View {
    @Bindable var model: AccountDetailsScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        SheetNavigation(
            title: strings.text("account_details_title"),
            doneTitle: strings.text("done"),
            onDone: model.close
        ) {
            if let state = model.state {
                AccountDetailsList(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
            }
        }
        .alert(model.message.map(strings.accountDetailsMessage) ?? "", isPresented: $model.isMessageShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct AccountDetailsList: View {
    let state: AccountDetailsUiState
    let strings: AccountText
    let onEvent: (AccountDetailsUiEvent) -> Void

    private var accountInfo: AccountInfo? {
        NativeLoadable.shared.valueOrNull(loadable: state.accountInfo) as? AccountInfo
    }

    private var devices: [DeviceUiModel]? {
        NativeLoadable.shared.valueOrNull(loadable: state.devices) as? [DeviceUiModel]
    }

    var body: some View {
        List {
            if NativeLoadable.shared.isLoading(loadable: state.accountInfo) {
                Section {
                    ForEach(0..<3, id: \.self) { _ in
                        AccountInfoRow(systemImage: "circle.fill", label: "Placeholder", value: "Placeholder value")
                    }
                }
                .redacted(reason: .placeholder)
                .accessibilityHidden(true)
            } else if let accountInfo {
                Section {
                    AccountInfoRow(
                        systemImage: "checkmark.shield",
                        label: strings.text("account_details_login_method"),
                        value: strings.loginMethodName(accountInfo.loginMethod),
                        valueSymbol: LoginMethodKind(accountInfo.loginMethod) == .apple ? "apple.logo" : nil
                    )
                    AccountInfoRow(
                        systemImage: "clock",
                        label: strings.text("account_details_last_login"),
                        value: strings.lastLogin(accountInfo)
                    )
                    AccountInfoRow(
                        systemImage: "calendar.badge.checkmark",
                        label: strings.text("account_details_created_at"),
                        value: strings.createdAt(accountInfo)
                    )
                }
            }
            Section {
                DisclosureGroup(isExpanded: devicesExpansion) {
                    if let devices {
                        ForEach(devices, id: \.id) { device in
                            DeviceRow(device: device, strings: strings, onEvent: onEvent)
                        }
                    } else {
                        ProgressView()
                            .frame(maxWidth: .infinity)
                    }
                } label: {
                    devicesLabel
                }
            }
            if accountInfo != nil {
                Section {
                    Button(role: .destructive) {
                        onEvent(AccountDetailsUiEventOnLogoutClick.shared)
                    } label: {
                        Label(strings.text("account_details_logout"), systemImage: "rectangle.portrait.and.arrow.right")
                    }
                }
            }
        }
    }

    /// The ViewModel keeps whether the devices show; each toggle goes to it.
    private var devicesExpansion: Binding<Bool> {
        Binding(
            get: { state.isDevicesExpanded },
            set: { isExpanded in
                guard isExpanded != state.isDevicesExpanded else { return }
                onEvent(AccountDetailsUiEventOnToggleDevices.shared)
            }
        )
    }

    private var devicesLabel: some View {
        Label {
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.text("account_details_connected_devices"))
                if let devices {
                    Text(strings.activeDevices(devices.count))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                } else {
                    Text(verbatim: "Placeholder")
                        .font(.footnote)
                        .redacted(reason: .placeholder)
                        .accessibilityHidden(true)
                }
            }
        } icon: {
            Image(systemName: "laptopcomputer.and.iphone")
        }
    }
}

/// A fact about the account: a symbol, what it is, and its value under it.
private struct AccountInfoRow: View {
    let systemImage: String
    let label: String
    let value: String
    var valueSymbol: String? = nil

    var body: some View {
        Label {
            VStack(alignment: .leading, spacing: 2) {
                Text(label)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                HStack(spacing: 4) {
                    if let valueSymbol {
                        Image(systemName: valueSymbol)
                            .accessibilityHidden(true)
                    }
                    Text(value)
                }
            }
        } icon: {
            Image(systemName: systemImage)
                .foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .combine)
    }
}

/// A device signed in to the account, with a menu to rename it or end its session.
private struct DeviceRow: View {
    private let signingOutOpacity = 0.5

    let device: DeviceUiModel
    let strings: AccountText
    let onEvent: (AccountDetailsUiEvent) -> Void

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: formFactorSymbol)
                .font(.title3)
                .foregroundStyle(.secondary)
                .frame(width: 28)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 8) {
                    Text(device.name)
                        .lineLimit(1)
                    if device.isCurrentDevice {
                        Text(strings.text("account_details_this_device"))
                            .font(.caption2.weight(.semibold))
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .foregroundStyle(Color.accentColor)
                            .background(Color.accentColor.opacity(0.15), in: Capsule())
                    }
                }
                Text(strings.deviceDetail(device))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            .opacity(device.isSigningOut ? signingOutOpacity : 1)
            .accessibilityElement(children: .combine)
            Spacer(minLength: 8)
            if device.isSigningOut {
                ProgressView()
            } else {
                Menu {
                    Button {
                        onEvent(AccountDetailsUiEventOnRenameDeviceClick(device: device))
                    } label: {
                        Label(strings.text("account_details_rename"), systemImage: "pencil")
                    }
                    Button(role: .destructive) {
                        onEvent(AccountDetailsUiEventOnSignOutDeviceClick(device: device))
                    } label: {
                        Label(strings.text("account_details_sign_out"), systemImage: "rectangle.portrait.and.arrow.right")
                    }
                } label: {
                    Image(systemName: "ellipsis.circle")
                        .font(.title3)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(strings.text("account_details_device_options"))
            }
        }
    }

    private var formFactorSymbol: String {
        switch DeviceFormFactorKind(device.formFactor) {
        case .phone: "iphone"
        case .tablet: "ipad"
        case .computer: "laptopcomputer"
        case .unknown, nil: "laptopcomputer.and.iphone"
        }
    }
}
