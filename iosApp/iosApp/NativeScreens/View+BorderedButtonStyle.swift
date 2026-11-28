import SwiftUI

extension View {
    /// The bordered button style, filled with the accent when the button is the screen's main action.
    @ViewBuilder
    func borderedButtonStyle(isProminent: Bool) -> some View {
        if isProminent {
            buttonStyle(.borderedProminent)
        } else {
            buttonStyle(.bordered)
        }
    }
}
