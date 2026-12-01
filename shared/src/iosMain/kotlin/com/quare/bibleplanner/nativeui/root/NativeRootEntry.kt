package com.quare.bibleplanner.nativeui.root

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.RootOverlay
import com.quare.bibleplanner.core.model.navigation.RootPage
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.nativeui.NativeScreen

/*
 * Why: one back stack entry as the SwiftUI root sees it. Swift tells entries apart by identity, which stays while the
 * route stays on the stack, so a route pushed twice is two entries; the route itself stays in Kotlin, which decides
 * how it is drawn.
 */
class NativeRootEntry internal constructor(
    internal val route: NavKey,
    private val screens: NativeRootScreens,
    private val navigator: Navigator,
) {
    // Why: the main route is the tab bar, which Swift draws itself.
    val isMain: Boolean get() = route is MainNavRoute

    // Why: for the logs of a route the SwiftUI root can't draw yet.
    val routeName: String get() = route::class.simpleName.orEmpty()

    /*
     * Why: called once, when Swift first shows the entry; null for the main route and for the routes the SwiftUI root
     * doesn't draw yet. isWide is the root's width as the screen is built, so its first frame lays out for it. The
     * verse selection panel reports its height through onPanelHeightChange, and a screen with a bar at its bottom
     * (the reader, the chat) through onBottomOverlayHeightChange, both in points.
     */
    fun createScreen(
        isWide: Boolean,
        onPanelHeightChange: (Double) -> Unit,
        onBottomOverlayHeightChange: (Double) -> Unit,
    ): NativeScreen? = if (isMain) {
        null
    } else {
        screens.create(
            route = route,
            isWide = isWide,
            onPanelHeightChange = onPanelHeightChange,
            onBottomOverlayHeightChange = onBottomOverlayHeightChange,
        )
    }

    // Why: pops this entry only while it is on top, so a late or second close never pops the entry below it.
    fun popRoute() {
        navigator.navigateBackFrom(route)
    }
}

// Why: what the SwiftUI root draws, laid out with the width it was computed for.
class NativeRootState internal constructor(
    val pages: List<RootPage<NativeRootEntry>>,
    val overlays: List<RootOverlay<NativeRootEntry>>,
    val isWide: Boolean,
)
