package com.habitat.companion.v4.core.data.backup

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.BackupPayload
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Strict allow-list JSON codec for non-secret Slice 0 preferences.
 * Unknown keys (including accidental secret fields) are ignored and never imported.
 */
class SettingsBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(settings: AppSettings): String {
        val payload = BackupPayload.fromAppSettings(settings)
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<BackupPayload> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Backup JSON is empty."))
        }
        return try {
            val element = json.parseToJsonElement(trimmed)
            val obj = element as? JsonObject
                ?: return Result.failure(IllegalArgumentException("Backup must be a JSON object."))
            val version = obj["schemaVersion"]?.jsonPrimitive?.intOrNull
                ?: return Result.failure(IllegalArgumentException("Missing or invalid schemaVersion."))
            if (version !in 1..BackupPayload.CURRENT_SCHEMA_VERSION) {
                return Result.failure(
                    IllegalArgumentException(
                        "Unsupported schemaVersion $version (supported 1..${BackupPayload.CURRENT_SCHEMA_VERSION}).",
                    ),
                )
            }
            val payload = json.decodeFromString(BackupPayload.serializer(), trimmed)
            Result.success(payload)
        } catch (ex: SerializationException) {
            Result.failure(IllegalArgumentException("Malformed backup JSON: ${ex.message ?: "parse error"}"))
        } catch (ex: IllegalArgumentException) {
            Result.failure(IllegalArgumentException("Invalid backup format: ${ex.message ?: "bad input"}"))
        }
    }
}
