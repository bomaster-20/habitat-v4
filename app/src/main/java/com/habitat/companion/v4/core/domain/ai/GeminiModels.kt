package com.habitat.companion.v4.core.domain.ai

import kotlinx.serialization.Serializable

@Serializable
data class GeminiModelPreset(
    val id: String,
    val label: String,
    val note: String,
    val inputUsdPerM: Double = 0.30,
    val outputUsdPerM: Double = 2.50,
    val promoNote: String? = null,
)

object GeminiModelPresets {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"
    val MODEL_ID_REGEX = Regex("^[A-Za-z0-9._-]{1,80}$")

    val presets: List<GeminiModelPreset> = listOf(
        GeminiModelPreset(
            id = "gemini-3.5-flash-lite",
            label = "3.5 Flash-Lite",
            note = "Default · \$0.30 / \$2.50 per 1M tokens · fast MINIMAL thinking.",
            inputUsdPerM = 0.30,
            outputUsdPerM = 2.50,
        ),
        GeminiModelPreset(
            id = "gemini-3.8-flash",
            label = "3.8 Flash",
            note = "Stronger reasoning · \$0.75/\$3.75 promo -> \$1.50/\$7.50.",
            inputUsdPerM = 0.75,
            outputUsdPerM = 3.75,
            promoNote = "Promo ends Dec 31, 2026 (\$1.50/\$7.50 standard)",
        ),
        GeminiModelPreset(
            id = "gemini-4-hydrogen",
            label = "4 Hydrogen",
            note = "Flagship accuracy · \$1.50 / \$7.50 per 1M tokens.",
            inputUsdPerM = 1.50,
            outputUsdPerM = 7.50,
        ),
        GeminiModelPreset(
            id = "gemini-2.5-flash-lite",
            label = "2.5 Flash-Lite",
            note = "Legacy fallback · \$0.10 / \$0.40 per 1M tokens.",
            inputUsdPerM = 0.10,
            outputUsdPerM = 0.40,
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
        override val userMessage: String = buildString {
            append("HTTP $code · API key rejected")
            if (!detail.isNullOrBlank()) append(": ${detail.take(100)}")
        }
    }

    data class RateLimited(val detail: String? = null) : GeminiError {
        override val userMessage: String = buildString {
            append("HTTP 429 · Daily or burst quota hit")
            if (!detail.isNullOrBlank()) append(": ${detail.take(100)}")
        }
    }

    data class Offline(val detail: String? = null) : GeminiError {
        override val userMessage: String =
            "Offline (${detail?.take(48) ?: "network error"}). Saved to Pending Retry."
    }

    data class MalformedResponse(val detail: String) : GeminiError {
        override val userMessage: String =
            "Malformed Gemini response ($detail). Saved to Pending Retry."
    }

    data class HttpError(val code: Int, val detail: String? = null) : GeminiError {
        override val userMessage: String = buildString {
            append("HTTP $code · Request failed")
            if (!detail.isNullOrBlank()) append(": ${detail.take(100)}")
        }
    }
}
