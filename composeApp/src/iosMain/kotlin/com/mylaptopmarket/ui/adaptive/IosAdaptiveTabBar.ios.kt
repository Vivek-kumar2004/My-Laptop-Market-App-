package com.mylaptopmarket.ui.adaptive

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIImage
import platform.UIKit.UITabBar
import platform.UIKit.UITabBarAppearance
import platform.UIKit.UITabBarDelegateProtocol
import platform.UIKit.UITabBarItem
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun IosAdaptiveTabBar(tabs: List<AdaptiveTab>, onSelect: (String) -> Unit) {
    val delegate = remember(tabs.map { it.key }) {
        TabDelegate(tabs.map { it.key }, onSelect)
    }
    val reduceTransparency = prefersReducedTransparency()
    UIKitView(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(56.dp),
        factory = {
            UITabBar().apply {
                this.delegate = delegate
                applyReadableAppearance(reduceTransparency)
                items = tabs.mapIndexed { index, tab ->
                    UITabBarItem(title = tab.label, image = UIImage.systemImageNamed(symbolFor(tab.key)), tag = index.toLong()).also { item ->
                        if (tab.badge > 0) item.badgeValue = if (tab.badge > 99) "99+" else tab.badge.toString()
                    }
                }
                selectedItem = items?.getOrNull(tabs.indexOfFirst { it.selected }.coerceAtLeast(0)) as? UITabBarItem
            }
        },
        update = { view ->
            val bar = view as UITabBar
            bar.delegate = delegate
            bar.applyReadableAppearance(reduceTransparency)
            tabs.forEachIndexed { index, tab ->
                val item = bar.items?.getOrNull(index) as? UITabBarItem ?: return@forEachIndexed
                item.title = tab.label
                item.badgeValue = when {
                    tab.badge <= 0 -> null
                    tab.badge > 99 -> "99+"
                    else -> tab.badge.toString()
                }
            }
            val selected = tabs.indexOfFirst { it.selected }
            if (selected >= 0) {
                bar.selectedItem = bar.items?.getOrNull(selected) as? UITabBarItem
            }
        },
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun UITabBar.applyReadableAppearance(reduceTransparency: Boolean) {
    if (!reduceTransparency) return
    val appearance = UITabBarAppearance().apply { configureWithOpaqueBackground() }
    standardAppearance = appearance
    scrollEdgeAppearance = appearance
}

private fun symbolFor(key: String): String = when (key) {
    "Market" -> "bag"
    "Messages" -> "bubble.left"
    "Sell" -> "plus.circle"
    "Shorts" -> "play.rectangle"
    else -> "person"
}

private class TabDelegate(
    private val keys: List<String>,
    private val onSelect: (String) -> Unit,
) : NSObject(), UITabBarDelegateProtocol {
    override fun tabBar(tabBar: UITabBar, didSelectItem: UITabBarItem) {
        hapticSelect()
        keys.getOrNull(didSelectItem.tag.toInt())?.let(onSelect)
    }
}
