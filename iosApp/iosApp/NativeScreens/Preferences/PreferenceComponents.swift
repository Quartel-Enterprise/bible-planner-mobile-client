import SwiftUI

/// The frame of every native sheet: an inline title and a Done button that closes it through its ViewModel.
struct SheetNavigation<Content: View>: View {
    let title: String
    let doneTitle: String
    let onDone: () -> Void
    @ViewBuilder let content: Content

    #if os(macOS)
    @Environment(SheetPlacement.self) private var placement: SheetPlacement?
    #endif

    var body: some View {
        // The Mac lays a form out in columns, centered, unless asked for the grouped one iOS draws.
        layout
            .formStyle(.grouped)
    }

    @ViewBuilder
    private var layout: some View {
        #if os(macOS)
        // Beside the profile the window's toolbar stays the profile's, so the screen draws its title and Done itself.
        if placement?.isInPane == true {
            VStack(spacing: 0) {
                HStack {
                    Text(title)
                        .font(.headline)
                        .accessibilityAddTraits(.isHeader)
                    Spacer()
                    Button(doneTitle, action: onDone)
                        .keyboardShortcut(.defaultAction)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 10)
                Divider()
                // As wide as the sheet it would be, not the whole pane.
                content
                    .frame(maxWidth: 640, maxHeight: .infinity, alignment: .top)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        } else {
            stack
        }
        #else
        stack
        #endif
    }

    private var stack: some View {
        NavigationStack {
            content
                .navigationTitle(title)
                .inlineNavigationTitle()
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button(doneTitle, action: onDone)
                    }
                }
        }
    }
}

/// A row of a single choice list, checked when selected, like the choices in the Settings app.
struct CheckmarkRow: View {
    let title: String
    var systemImage: String? = nil
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                if let systemImage {
                    Label(title, systemImage: systemImage)
                } else {
                    Text(title)
                }
                Spacer()
                if isSelected {
                    Image(systemName: "checkmark")
                        .fontWeight(.semibold)
                        .foregroundStyle(Color.accentColor)
                        .accessibilityHidden(true)
                }
            }
            .contentShape(Rectangle())
        }
        .choiceRowButtonStyle()
        .foregroundStyle(.primary)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

extension View {
    /// A row of a list or a form that is a button. iOS draws it as a row; the Mac would draw a push button across the
    /// row, so there it is borderless, which keeps it in the keyboard's focus order as the other row buttons are.
    @ViewBuilder
    func choiceRowButtonStyle() -> some View {
        #if os(macOS)
        buttonStyle(.borderless)
        #else
        self
        #endif
    }
}

/// Saving a preference to the account needs one, so logged out the switch stays off and a tap explains why instead
/// of toggling it, as the shared row does.
struct SyncAcrossDevicesToggle: View {
    private let loggedOutOpacity = 0.55

    let title: String
    let isOn: Bool
    let isLoggedIn: Bool
    let onToggle: (Bool) -> Void
    let onBlockedTap: () -> Void

    var body: some View {
        Toggle(title, isOn: Binding(
            get: { isOn && isLoggedIn },
            set: { newValue in
                if isLoggedIn {
                    onToggle(newValue)
                } else {
                    onBlockedTap()
                }
            }
        ))
        .tint(.accentColor)
        .opacity(isLoggedIn ? 1 : loggedOutOpacity)
    }
}
