package com.mylaptopmarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mylaptopmarket.designpreview.DesignPreviewApp
import com.mylaptopmarket.util.initPlatformContext

/** Debug-only launcher. It is not part of the Play Store build. */
class DesignPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initPlatformContext(this)
        PhoneAuthInstaller.install(this)
        enableEdgeToEdge()
        setContent {
            DesignPreviewApp()
        }
    }
}
