package com.mylaptopmarket

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import com.mylaptopmarket.designpreview.DesignPreviewApp
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

private fun lightComposeController(content: @androidx.compose.runtime.Composable () -> Unit): UIViewController {
    return ComposeUIViewController(
        configure = {
            // Compose already applies WindowInsets.ime. The default FocusableAboveKeyboard
            // behaviour pans the whole view as well, which doubles the keyboard offset.
            onFocusBehavior = OnFocusBehavior.DoNothing
        },
        content = content,
    ).also { controller ->
        controller.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleLight
        controller.view.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
}

fun MainViewController(): UIViewController = lightComposeController {
    val deepLink by IosDeepLinkBus.uri.collectAsState()
    DesignPreviewApp(
        deepLinkUri = deepLink,
        onDeepLinkConsumed = { IosDeepLinkBus.consume() },
    )
}

fun AdminMainViewController(): UIViewController = lightComposeController {
    AdminApp()
}

/** Local design demo. Sample data only, same screens as the Android preview flavor. */
fun DesignPreviewViewController(): UIViewController = lightComposeController {
    val deepLink by IosDeepLinkBus.uri.collectAsState()
    DesignPreviewApp(
        deepLinkUri = deepLink,
        onDeepLinkConsumed = { IosDeepLinkBus.consume() },
    )
}
