package com.habitat.companion.v4.core.domain.ai

import kotlinx.serialization.Serializable

@Serializable
data class GeminiModelPreset(
    val id: String,
    val label: String,
    val note: String,
)

object GeminiModelPresets {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"
    val MODEL_ID_REGEX = Regex("^[A-Za-z0-9._-]{1,80}$")

    val presets: List<GeminiModelPreset> = listOf(
        GeminiModelPreset(
            id = "gemini-3.5-flash-lite",
            label = "Gemini 3.5 Flash-Lite",
            note = "Default — fast, low-cost proof grading with MINIMAL thinking.",
        ),
        GeminiModelPreset(
            id = "gemini-3.8-flash",
            label = "Gemini 3.8 Flash",
            note = "Higher reasoning accuracy for dense notes or tricky photos.",
        ),
    )

    fun sanitizeModelId(raw: String): String {
        val clean = raw.trim()
        return if (clean.isNotEmpty() && MODEL_ID_REGEX.matches(clean)) clean else DEFAULT_MODEL_ID
    }
}

sealed interface GeminiError {
    val userMessage: String

    data object MissingKey : GeminiError {
        override val userMessage: String = "Add your Gemini API key in Settings first."
    }

    data class InvalidKey(val code: Int, val detail: String? = null) : GeminiError {
        override val userMessage: String =
            "API key rejected (HTTP $code). Double-check it in Settings."
    }

    data class RateLimited(val detail: String? = null) : GeminiError {
        override val userMessage: String =
            "Gemini rate limit hit (HTTP 429). Photo saved to Pending Retry."
    }

    data class Offline(val detail: String? = null) : GeminiError {
        override val userMessage: String =
            "No network connection. Photo saved safely to Pending Retry."
    }

    data class MalformedResponse(val detail: String) : GeminiError {
        override val userMessage: String =
            "Unexpected Gemini response ($detail). Saved to Pending Retry."
    }

    data class HttpError(val code: Int, val detail: String? = null) : GeminiError {
        override val userMessage: String =
            "Gemini request failed (HTTP $code). Photo saved to Pending Retry."
    }
}
