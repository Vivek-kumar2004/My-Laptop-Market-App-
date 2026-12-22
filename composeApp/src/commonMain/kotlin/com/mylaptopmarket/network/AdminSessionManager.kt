package com.mylaptopmarket.network

import com.mylaptopmarket.util.currentTimeMillis
import com.mylaptopmarket.util.readAdminSessionJson
import com.mylaptopmarket.util.writeAdminSessionJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AdminSession(
    val id: Int,
    val username: String,
    val token: String,
    val savedAt: Long = 0
) {
    fun expired(now: Long = currentTimeMillis()): Boolean {
        if (savedAt <= 0L) return false
        return now - savedAt > SESSION_TTL_MS
    }

    companion object {
        const val SESSION_TTL_MS = 12L * 60L * 60L * 1000L
    }
}

object AdminSessionManager {
    private val json = Json { ignoreUnknownKeys = true }

    private val _currentSession = MutableStateFlow(loadSaved())
    val currentSession: StateFlow<AdminSession?> = _currentSession.asStateFlow()

    fun login(session: AdminSession) {
        val stamped = if (session.savedAt > 0L) session else session.copy(savedAt = currentTimeMillis())
        _currentSession.value = stamped
        persist(stamped)
    }

    fun logout() {
        _currentSession.value = null
        persist(null)
    }

    private fun loadSaved(): AdminSession? {
        val raw = readAdminSessionJson()?.takeIf { it.isNotBlank() } ?: return null
        val session = runCatching { json.decodeFromString<AdminSession>(raw) }.getOrNull() ?: return null
        if (session.expired()) {
            persist(null)
            return null
        }
        return session
    }

    private fun persist(session: AdminSession?) {
        writeAdminSessionJson(session?.let { json.encodeToString(it) })
    }
}
