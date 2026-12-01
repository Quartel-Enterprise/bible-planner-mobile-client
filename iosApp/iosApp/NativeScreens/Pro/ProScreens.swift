import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// Builds the paywall and the sheets around it, each with the model that keeps its ViewModel.
enum ProScreens {
    static func paywall(route: PaywallNavRoute) -> any NativeScreen {
        SwiftUIPaywallScreen(route: route)
    }

    static func paywallTeaser(route: PaywallTeaserNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<PaywallTeaserViewModel, Never, any PaywallTeaserUiEvent>(
            { try NativeViewModels.shared.createPaywallTeaser(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        return SwiftUISheetScreen(
            rootView: PaywallTeaserView(reason: TeaserReasonKind(route.reason), onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(PaywallTeaserUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func congrats() -> any NativeSheetScreen {
        let model = NativeScreenModel<CongratsViewModel, Never, any CongratsUiEvent>(
            { try NativeViewModels.shared.createCongrats() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        return SwiftUISheetScreen(
            rootView: CongratsView(onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(CongratsUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func studyUnlock(route: StudyUnlockNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<StudyUnlockViewModel, StudyUnlockUiState, any StudyUnlockUiEvent>(
            { try NativeViewModels.shared.createStudyUnlock(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        return SwiftUISheetScreen(
            rootView: StudyUnlockView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(StudyUnlockUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    /// The shared UI draws this one as a dialog, so it is a system alert here.
    static func addNotesFreeWarning(route: AddNotesFreeWarningNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<AddNotesFreeWarningViewModel, Never, any AddNotesFreeWarningUiEvent>(
            { try NativeViewModels.shared.createAddNotesFreeWarning(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        let strings = ProText(localization: NativeLocalization.current())
        #if os(iOS)
        let alert = UIAlertController(
            title: strings.text("add_notes_title"),
            message: strings.addNotesMessage(route),
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: strings.text("cancel"), style: .cancel) { _ in
            model.send(AddNotesFreeWarningUiEventOnCancel.shared)
        })
        let seePlans = UIAlertAction(title: strings.text("add_notes_see_plans"), style: .default) { _ in
            model.send(AddNotesFreeWarningUiEventOnSubscribeToPro.shared)
        }
        alert.addAction(seePlans)
        alert.preferredAction = seePlans
        // An alert can't be swiped away: it only closes through its buttons, which reach the ViewModel.
        return SwiftUISheetScreen(
            presenter: NativeSheetPresenter(viewController: alert),
            onDispose: model.clear
        )
        #else
        return SwiftUISheetScreen(
            rootView: NativeAlertView(
                title: strings.text("add_notes_title"),
                message: strings.addNotesMessage(route),
                buttons: [
                    NativeAlertButton(title: strings.text("cancel"), role: .cancel) {
                        model.send(AddNotesFreeWarningUiEventOnCancel.shared)
                    },
                    NativeAlertButton(title: strings.text("add_notes_see_plans")) {
                        model.send(AddNotesFreeWarningUiEventOnSubscribeToPro.shared)
                    },
                ]
            ),
            style: .dialog,
            onDispose: model.clear
        )
        #endif
    }

    static func subscriptionDetails() -> any NativeSheetScreen {
        let model = NativeScreenModel<
            SubscriptionDetailsViewModel,
            any SubscriptionDetailsUiState,
            any SubscriptionDetailsUiEvent
        >(
            { try NativeViewModels.shared.createSubscriptionDetails() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        // Once only, whichever way it closes: a second event would pop the route below too.
        let routeExit = RouteExit()
        let close: (any SubscriptionDetailsUiEvent) -> Void = { event in
            routeExit.leave { model.send(event) }
        }
        model.followState { viewModel, onEach in
            viewModel.stateWatcher.observe { state in
                onEach(state)
                // Without an active subscription there is nothing to show (Compose draws no dialog), so it closes.
                if state is SubscriptionDetailsUiStateError {
                    close(SubscriptionDetailsUiEventOnNothingToShow.shared)
                }
            }
        }
        return SwiftUISheetScreen(
            rootView: SubscriptionDetailsView(
                model: model,
                onClose: { close(SubscriptionDetailsUiEventDismiss.shared) }
            ),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                close(SubscriptionDetailsUiEventDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
