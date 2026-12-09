package com.mylaptopmarket

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import com.mylaptopmarket.designpreview.DesignPreviewApp
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController {
    val deepLink by IosDeepLinkBus.uri.collectAsState()
    DesignPreviewApp(
        deepLinkUri = deepLink,
        onDeepLinkConsumed = { IosDeepLinkBus.consume() },
    )
}

fun AdminMainViewController(): UIViewController = ComposeUIViewController {
    AdminApp()
}

/** Local design demo. Sample data only, same screens as the Android preview flavor. */
fun DesignPreviewViewController(): UIViewController = ComposeUIViewController {
    val deepLink by IosDeepLinkBus.uri.collectAsState()
    DesignPreviewApp(
        deepLinkUri = deepLink,
        onDeepLinkConsumed = { IosDeepLinkBus.consume() },
    )
}
