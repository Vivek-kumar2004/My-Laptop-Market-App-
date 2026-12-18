package com.mylaptopmarket.ui.adaptive

import androidx.compose.runtime.Composable

@Composable
actual fun IosAdaptiveTabBar(tabs: List<AdaptiveTab>, onSelect: (String) -> Unit) {
    // Android uses Material NavigationBar in AdaptiveBottomNavigation.
}
