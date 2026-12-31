package ink.qingshuige.tangyuan.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal expect fun resolveDefaultApiBaseUrl(): String

internal expect fun readSavedApiBaseUrlOverride(): String?

internal expect fun saveApiBaseUrlOverride(url: String?)

class ApiBaseUrlProvider {
    private val defaultUrl: String = normalizeBaseUrl(resolveDefaultApiBaseUrl())
    private val _baseUrl = MutableStateFlow(
        readSavedApiBaseUrlOverride()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let(::normalizeBaseUrl)
            ?: defaultUrl
    )

    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    val currentDefaultUrl: String
        get() = defaultUrl

    val currentNormalizedBaseUrl: String
        get() = _baseUrl.value

    val isUsingCustomUrl: Boolean
        get() = _baseUrl.value != defaultUrl

    fun updateBaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            resetToDefault()
            return true
        }
        val normalized = normalizeBaseUrl(trimmed)
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            return false
        }
        _baseUrl.value = normalized
        saveApiBaseUrlOverride(if (normalized == defaultUrl) null else normalized)
        return true
    }

    fun resetToDefault() {
        _baseUrl.value = defaultUrl
        saveApiBaseUrlOverride(null)
    }

    fun buildUrl(relativePath: String): String {
        val cleanPath = relativePath.trimStart('/')
        return "$currentNormalizedBaseUrl$cleanPath"
    }

    fun buildImageUrl(guid: String): String = buildUrl("image/$guid")

    companion object {
        fun normalizeBaseUrl(url: String): String {
            val trimmed = url.trim().trimEnd('/')
            return if (trimmed.isEmpty()) "/" else "$trimmed/"
        }
    }
}
