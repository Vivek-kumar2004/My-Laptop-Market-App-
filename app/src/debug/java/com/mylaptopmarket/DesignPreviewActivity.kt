package com.mylaptopmarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mylaptopmarket.designpreview.DesignPreviewApp

/** Debug-only launcher. It is not part of the Play Store build. */
class DesignPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DesignPreviewApp()
        }
    }
}
