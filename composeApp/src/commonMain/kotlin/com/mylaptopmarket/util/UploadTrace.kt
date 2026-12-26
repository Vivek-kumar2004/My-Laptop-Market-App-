package com.mylaptopmarket.util

object UploadTrace {
    private var startedAt = 0L

    fun start(stage: String) {
        startedAt = currentTimeMillis()
        mark(stage)
    }

    fun mark(stage: String) {
        val elapsed = if (startedAt == 0L) 0L else currentTimeMillis() - startedAt
        println("UPLOAD t=${currentTimeMillis()} +${elapsed}ms $stage")
    }
}
