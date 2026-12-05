package com.quare.bibleplanner.feature.paywall.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isApple
import com.quare.bibleplanner.core.provider.platform.isDesktop
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.factory.PaywallUiStateFactory
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallAnalyticsReasonMapper
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallExceptionMapper
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class PaywallViewModel internal constructor(
    private val getPurchaseResultUseCase: GetPurchaseResultUseCase,
    private val getRestorePurchaseResultUseCase: GetRestorePurchaseResultUseCase,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val exceptionMapper: PaywallExceptionMapper,
    private val analyticsReasonMapper: PaywallAnalyticsReasonMapper,
    private val observeIsProUser: ObserveIsProUser,
    private val navigator: Navigator,
    private val factory: PaywallUiStateFactory,
    val platform: Platform,
    route: PaywallNavRoute,
    trackCustomPaywallImpression: TrackCustomPaywallImpression,
    trackEvent: TrackEvent,
) : TrackedViewModel<PaywallUiEvent>(trackEvent) {
    val uiState: StateFlow<PaywallUiState>
        field = MutableStateFlow<PaywallUiState>(PaywallUiState.Loading)

    val uiAction: SharedFlow<PaywallUiAction>
        field = MutableSharedFlow<PaywallUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<PaywallUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<PaywallUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: the web pays through the same browser checkout (Stripe) as the Mac app, not through a store.
    private val storeName: String = when {
        platform.isDesktop() || platform is Platform.Web -> BROWSER_CHECKOUT_STORE_NAME
        platform.isApple() -> APP_STORE_NAME
        else -> PLAY_STORE_NAME
    }

    private val store: String = when {
        platform.isDesktop() -> DESKTOP
        platform is Platform.Web -> WEB
        platform.isApple() -> APP_STORE
        else -> PLAY_STORE
    }

    private var storePackages: List<StorePackage> = emptyList()

    private var purchaseInitiated = false

    // Why: isPurchasing is set only after the suspending login check, so a second tap in between would start twice.
    private var billingJob: Job? = null

    // Why: a second tap on a legal link while the first page opens would open it twice.
    private var legalLinkJob: Job? = null
    private val legalLinkRepeatGuard = 1.seconds

    init {
        trackEvent(
            name = AnalyticsEventNames.PAYWALL_VIEWED,
            params = mapOf(AnalyticsParams.SOURCE to route.source.key),
        )
        trackCustomPaywallImpression()
        loadPlans()
        observeProStatus()
    }

    // Why: Loading is set before the launch so a second retry is refused even where the launch is not immediate.
    private fun loadPlans() {
        uiState.update { PaywallUiState.Loading }
        viewModelScope.launch {
            val initializationResult = factory.create(storeName)
            storePackages = initializationResult.storePackages
            uiState.update { initializationResult.uiState }
        }
    }

    private fun observeProStatus() {
        viewModelScope.launch {
            observeIsProUser()
                .drop(1)
                .filter { it }
                .collect {
                    if (!purchaseInitiated) {
                        navigator.navigateBack()
                    }
                }
        }
    }

    private suspend fun ensureLoggedIn(): Boolean {
        if (getAuthenticatedUserId() != null) return true
        navigator.navigate(LoginWarningNavRoute(LoginWarningReason.Purchase.key))
        return false
    }

    override fun handleEvent(event: PaywallUiEvent) {
        when (event) {
            PaywallUiEvent.OnBackClick -> {
                trackEvent(
                    name = AnalyticsEventNames.PAYWALL_DISMISSED,
                    params = getSelectedPlanParams(),
                )
                viewModelScope.launch {
                    navigator.navigateBack()
                }
            }

            PaywallUiEvent.OnStartProJourneyClick -> launchBillingJob {
                if (!ensureLoggedIn()) return@launchBillingJob
                val currentState = uiState.value

                if (currentState is PaywallUiState.Success) {
                    if (currentState.isPurchasing) return@launchBillingJob

                    val selectedPlan =
                        currentState.subscriptionPlans.firstOrNull { it.isSelected } ?: return@launchBillingJob

                    val packageToPurchase = storePackages.find {
                        val pkgType = it.type
                        val planType = selectedPlan.type

                        (pkgType.name == "MONTHLY" && planType.name == "Monthly") ||
                            (pkgType.name == "ANNUAL" && planType.name == "Annual")
                    }

                    if (packageToPurchase != null) {
                        purchaseInitiated = true
                        trackPurchaseEvent(
                            name = AnalyticsEventNames.PURCHASE_STARTED,
                            plan = selectedPlan.type,
                            storePackage = packageToPurchase,
                        )
                        uiState.update { currentState.copy(isPurchasing = true) }

                        getPurchaseResultUseCase(packageToPurchase)
                            .onSuccess {
                                trackPurchaseEvent(
                                    name = AnalyticsEventNames.PURCHASE_COMPLETED,
                                    plan = selectedPlan.type,
                                    storePackage = packageToPurchase,
                                )
                                uiState.update { currentState.copy(isPurchasing = false) }
                                navigator.navigateReplacingTop(CongratsNavRoute)
                            }.onFailure { error ->
                                trackEvent(
                                    name = AnalyticsEventNames.PURCHASE_FAILED,
                                    params = mapOf(
                                        AnalyticsParams.REASON to analyticsReasonMapper.map(error),
                                        AnalyticsParams.SUBSCRIPTION_PLAN to selectedPlan.type.toAnalyticsValue(),
                                        AnalyticsParams.STORE to store,
                                    ),
                                )
                                uiState.update { currentState.copy(isPurchasing = false) }
                                uiAction.emit(
                                    PaywallUiAction.ShowError(
                                        error = exceptionMapper.map(error),
                                        storeName = storeName,
                                    ),
                                )
                            }
                    }
                }
            }

            is PaywallUiEvent.OnPlanSelected -> {
                if (getSelectedPlanType() != event.planType) {
                    trackEvent(
                        name = AnalyticsEventNames.PAYWALL_PLAN_SELECTED,
                        params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to event.planType.toAnalyticsValue()),
                    )
                }
                uiState.update { currentState ->
                    if (currentState is PaywallUiState.Success) {
                        currentState.copy(
                            subscriptionPlans = currentState.subscriptionPlans.map { plan ->
                                plan.copy(isSelected = plan.type == event.planType)
                            },
                        )
                    } else {
                        currentState
                    }
                }
            }

            // Why: only the error state offers the retry, and a retry while the plans load would load them twice.
            PaywallUiEvent.OnRetryClick -> if (uiState.value == PaywallUiState.Error) {
                trackEvent(
                    name = AnalyticsEventNames.PAYWALL_RETRY_CLICKED,
                    params = emptyMap(),
                )
                loadPlans()
            }

            is PaywallUiEvent.OnLegalLinkClick -> openLegalLink(event.link)

            PaywallUiEvent.OnRestorePurchases -> launchBillingJob {
                if (!ensureLoggedIn()) return@launchBillingJob
                purchaseInitiated = true
                val currentState = uiState.value
                if (currentState is PaywallUiState.Success) {
                    uiState.update { currentState.copy(isPurchasing = true) }
                }

                getRestorePurchaseResultUseCase()
                    .onSuccess {
                        trackEvent(
                            name = AnalyticsEventNames.RESTORE_COMPLETED,
                            params = mapOf(AnalyticsParams.STORE to store),
                        )
                        if (currentState is PaywallUiState.Success) {
                            uiState.update { currentState.copy(isPurchasing = false) }
                        }
                        navigator.navigateReplacingTop(CongratsNavRoute)
                    }.onFailure { error ->
                        trackEvent(
                            name = AnalyticsEventNames.RESTORE_FAILED,
                            params = mapOf(
                                AnalyticsParams.REASON to analyticsReasonMapper.map(error),
                                AnalyticsParams.STORE to store,
                            ),
                        )
                        if (currentState is PaywallUiState.Success) {
                            uiState.update { currentState.copy(isPurchasing = false) }
                        }
                        uiAction.emit(
                            PaywallUiAction.ShowError(
                                error = exceptionMapper.map(error),
                                storeName = storeName,
                            ),
                        )
                    }
            }
        }
    }

    private fun openLegalLink(link: PaywallLegalLink) {
        if (legalLinkJob?.isActive == true) return
        legalLinkJob = viewModelScope.launch {
            trackEvent(
                name = AnalyticsEventNames.PAYWALL_LEGAL_LINK_CLICKED,
                params = mapOf(AnalyticsParams.OPTION to link.name.lowercase()),
            )
            uiAction.emit(
                PaywallUiAction.OpenLink(
                    when (link) {
                        PaywallLegalLink.TERMS_OF_SERVICE -> LegalUrl.TERMS_OF_SERVICE
                        PaywallLegalLink.PRIVACY_POLICY -> LegalUrl.PRIVACY_POLICY
                    },
                ),
            )
            delay(legalLinkRepeatGuard)
        }
    }

    private fun launchBillingJob(block: suspend () -> Unit) {
        if (billingJob?.isActive == true) return
        billingJob = viewModelScope.launch { block() }
    }

    private fun trackPurchaseEvent(
        name: String,
        plan: SubscriptionPlanType,
        storePackage: StorePackage,
    ) {
        trackEvent(
            name = name,
            params = mapOf(
                AnalyticsParams.SUBSCRIPTION_PLAN to plan.toAnalyticsValue(),
                AnalyticsParams.PACKAGE_ID to storePackage.identifier,
                AnalyticsParams.PRICE to storePackage.priceString,
                AnalyticsParams.STORE to store,
            ),
        )
    }

    private fun getSelectedPlanParams(): Map<String, Any> = getSelectedPlanType()
        ?.let { mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to it.toAnalyticsValue()) }
        .orEmpty()

    private fun getSelectedPlanType(): SubscriptionPlanType? = (uiState.value as? PaywallUiState.Success)
        ?.subscriptionPlans
        ?.firstOrNull { it.isSelected }
        ?.type

    private fun SubscriptionPlanType.toAnalyticsValue(): String = name.lowercase()

    private companion object {
        const val APP_STORE = "app_store"
        const val PLAY_STORE = "play_store"
        const val DESKTOP = "desktop"
        const val WEB = "web"
        const val APP_STORE_NAME = "App Store"
        const val PLAY_STORE_NAME = "Google Play Store"
        const val BROWSER_CHECKOUT_STORE_NAME = "Stripe"
    }
}
