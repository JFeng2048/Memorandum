package com.jfeng2048.memorandum.domain.repository

import java.net.URI
import kotlinx.coroutines.flow.StateFlow

data class Atmosphere(
    val night: Boolean = true,
    val touchFeedback: Boolean = true,
)

interface ReadingSettings {
    val atmosphere: StateFlow<Atmosphere>
    fun setAtmosphere(value: Atmosphere)
    val accent: StateFlow<String>
    val server: StateFlow<String>
    fun chooseAccent(key: String)
    fun saveServer(url: String)
}

object AnswerEndpoint {
    const val OFFICIAL = "https://60s.viki.moe"
    const val PATH = "/v2/answer"

    fun normalize(raw: String): String? {
        val value = raw.trim().trimEnd('/').removeSuffix(PATH).trimEnd('/')
        if (value.isBlank() || value.length > 512 || '\\' in value) return null
        val url = if ("://" in value) value else "https://$value"
        val uri = runCatching { URI(url).parseServerAuthority() }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrEmpty() || uri.userInfo != null ||
            uri.rawQuery != null || uri.rawFragment != null || uri.port !in -1..65535 || uri.port == 0 ||
            uri.rawAuthority.endsWith(':') || uri.normalize() != uri) return null
        return uri.toASCIIString()
    }
}

data class AnswerPage(val number: String, val answer: String, val english: String)

interface AnswerRepository {
    suspend fun draw(server: String): AnswerPage
}

class AnswerRateLimited : Exception()
