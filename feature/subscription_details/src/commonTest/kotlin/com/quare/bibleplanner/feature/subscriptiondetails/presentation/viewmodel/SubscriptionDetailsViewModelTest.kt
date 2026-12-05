package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class SubscriptionDetailsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val trackedEvents = mutableListOf<String>()
    private val trackedParams = mutableListOf<Map<String, Any>>()
    private val commands = mutableListOf<NavigationCommand>()
    private val closeDetails: NavigationCommand = NavigationCommand.NavigateBackFrom(SubscriptionDetailsNavRoute)
    private lateinit var viewModel: SubscriptionDetailsViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a pro subscription WHEN observing the details THEN shows its plan and dates`() =
        runTest(testDispatcher) {
            // Given
            val purchaseDate = LocalDateTime(
                year = 2026,
                month = 1,
                day = 10,
                hour = 9,
                minute = 30,
            )
            val expirationDate = LocalDateTime(
                year = 2027,
                month = 1,
                day = 10,
                hour = 9,
                minute = 30,
            )
            prepareScenario(
                getSubscriptionStatusFlow = {
                    flowOf(
                        SubscriptionStatus.Pro(
                            planType = ProPlanType.ANNUAL,
                            purchaseDate = purchaseDate,
                            expirationDate = expirationDate,
                            willRenew = false,
                            store = PurchaseStore.APP_STORE,
                        ),
                    )
                },
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                SubscriptionDetailsUiState.Loaded(
                    planType = ProPlanType.ANNUAL,
                    purchaseDate = purchaseDate,
                    expirationDate = expirationDate,
                    willRenew = false,
                    store = PurchaseStore.APP_STORE,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a free user WHEN observing the details THEN shows the error state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) })

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(SubscriptionDetailsUiState.Error, state)
    }

    @Test
    fun `GIVEN billing is not available on the platform WHEN observing the details THEN shows the error state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = null)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(SubscriptionDetailsUiState.Error, state)
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN a pro status arrives THEN gets loading then the details`() =
        runTest(testDispatcher) {
            // Given
            val purchaseDate = LocalDateTime(
                year = 2026,
                month = 3,
                day = 5,
                hour = 8,
                minute = 0,
            )
            val expirationDate = LocalDateTime(
                year = 2026,
                month = 4,
                day = 5,
                hour = 8,
                minute = 0,
            )
            val subscriptionStatus = MutableSharedFlow<SubscriptionStatus>(replay = 1)
            prepareScenario(
                getSubscriptionStatusFlow = { subscriptionStatus },
                collectUiState = false,
            )
            val states = mutableListOf<SubscriptionDetailsUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            subscriptionStatus.emit(
                SubscriptionStatus.Pro(
                    planType = ProPlanType.MONTHLY,
                    purchaseDate = purchaseDate,
                    expirationDate = expirationDate,
                    willRenew = true,
                    store = PurchaseStore.PLAY_STORE,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    SubscriptionDetailsUiState.Loading,
                    SubscriptionDetailsUiState.Loaded(
                        planType = ProPlanType.MONTHLY,
                        purchaseDate = purchaseDate,
                        expirationDate = expirationDate,
                        willRenew = true,
                        store = PurchaseStore.PLAY_STORE,
                    ),
                ),
                states,
            )
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN a free status arrives THEN gets loading then the error`() =
        runTest(testDispatcher) {
            // Given
            val subscriptionStatus = MutableSharedFlow<SubscriptionStatus>(replay = 1)
            prepareScenario(
                getSubscriptionStatusFlow = { subscriptionStatus },
                collectUiState = false,
            )
            val states = mutableListOf<SubscriptionDetailsUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            subscriptionStatus.emit(SubscriptionStatus.Free)

            // Then
            assertEquals(listOf(SubscriptionDetailsUiState.Loading, SubscriptionDetailsUiState.Error), states)
        }

    @Test
    fun `GIVEN the details dialog WHEN dismissing it THEN tracks the dismissal and navigates back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(listOf(AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED), trackedEvents)
            assertEquals(listOf(closeDetails), commands)
        }

    @Test
    fun `GIVEN nothing to show WHEN the UI reports it THEN navigates back without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnNothingToShow)

            // Then
            assertEquals(emptyList<String>(), trackedEvents)
            assertEquals(listOf(closeDetails), commands)
        }

    @Test
    fun `GIVEN the details dialog WHEN it reports the close twice THEN tracks and navigates back once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(listOf(AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED), trackedEvents)
            assertEquals(listOf(closeDetails), commands)
        }

    @Test
    fun `GIVEN nothing to show was reported WHEN dismissing too THEN navigates back once without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnNothingToShow)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(emptyList<String>(), trackedEvents)
            assertEquals(listOf(closeDetails), commands)
        }

    @Test
    fun `GIVEN a Google Play subscription WHEN asking to manage it THEN tracks the store and keeps the dialog open`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(createProStatus(store = PurchaseStore.PLAY_STORE)) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(listOf(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED), trackedEvents)
            assertEquals(listOf<Map<String, Any>>(mapOf(AnalyticsParams.STORE to "play_store")), trackedParams)
            assertEquals(emptyList<NavigationCommand>(), commands)
        }

    @Test
    fun `GIVEN a subscription of an unknown store WHEN asking to manage it THEN tracks the tap without a store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(createProStatus(store = null)) })

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(listOf(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED), trackedEvents)
            assertEquals(listOf<Map<String, Any>>(emptyMap()), trackedParams)
        }

    @Test
    fun `GIVEN the store page was opened WHEN dismissing afterwards THEN still tracks the close and navigates back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getSubscriptionStatusFlow = { flowOf(createProStatus(store = PurchaseStore.PLAY_STORE)) })
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED,
                    AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
                ),
                trackedEvents,
            )
            assertEquals(listOf(closeDetails), commands)
        }

    private fun createProStatus(store: PurchaseStore?): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.ANNUAL,
        purchaseDate = null,
        expirationDate = null,
        willRenew = true,
        store = store,
    )

    private fun TestScope.prepareScenario(
        getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase?,
        collectUiState: Boolean = true,
    ) {
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        viewModel = SubscriptionDetailsViewModel(
            getSubscriptionStatusFlow = getSubscriptionStatusFlow,
            navigator = navigator,
            trackEvent = TrackEvent { name, params ->
                trackedEvents += name
                trackedParams += params
            },
        )
        if (collectUiState) {
            backgroundScope.launch { viewModel.uiState.collect {} }
        }
    }
}
