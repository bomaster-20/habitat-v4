package com.habitat.companion.v4.core.data.backup

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** Coordinates safe allow-listed backup export/import without overwriting settings on failure. */
class BackupManager(
    private val settingsRepository: SettingsRepository,
    private val codec: SettingsBackupCodec = SettingsBackupCodec(),
) {
    suspend fun exportJson(): String = codec.encode(settingsRepository.settings.first())

    fun previewImport(rawJson: String): Result<AppSettings> =
        codec.decode(rawJson).map { it.toAppSettings() }

    suspend fun importJson(rawJson: String): Result<AppSettings> {
        val parsed = previewImport(rawJson)
        val settings = parsed.getOrNull() ?: return parsed
        settingsRepository.replaceAll(settings)
        return Result.success(settings)
    }
}
