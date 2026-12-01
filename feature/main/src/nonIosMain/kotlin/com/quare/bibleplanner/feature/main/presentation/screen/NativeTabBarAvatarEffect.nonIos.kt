package com.quare.bibleplanner.feature.main.presentation.screen

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemModel
import com.quare.bibleplanner.ui.component.adaptive.AppTabBarItem

@Composable
internal actual fun NativeTabBarAvatarEffect(
    mainNavigationModels: List<MainNavigationItemModel<MainNavRouteDestination>>,
    tabBarItems: List<AppTabBarItem>,
) {}
