package com.mylaptopmarket.update

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AndroidPlayUpdateHost {
    var checkAvailable: ((Boolean?) -> Unit) -> Unit = { callback -> callback(null) }
    var startUpdate: (mandatory: Boolean, storeUrl: String, onStoreFailed: () -> Unit) -> Unit =
        { _, _, onStoreFailed -> onStoreFailed() }
    var completeFlexible: () -> Unit = {}
    var resume: () -> Unit = {}

    private val _progress = MutableStateFlow(PlatformUpdateProgress())
    val progress: StateFlow<PlatformUpdateProgress> = _progress

    fun publish(progress: PlatformUpdateProgress) {
        _progress.value = progress
    }
}
