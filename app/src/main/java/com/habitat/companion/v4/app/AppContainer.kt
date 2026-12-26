package com.habitat.companion.v4.app

import android.content.Context
import com.habitat.companion.v4.core.data.backup.BackupManager
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.prefs.AppSettingsDataStore
import com.habitat.companion.v4.core.data.repository.MetaRepositoryImpl
import com.habitat.companion.v4.core.data.repository.SettingsRepositoryImpl
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.MetaRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.integration.curbox.CurboxRepositoryImpl
import com.habitat.companion.v4.integration.curbox.CurboxTamperNotifier

/**
 * Runtime dependency container wired exclusively to REAL DataStore, Room v2, and Curbox AIDL v7.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsDataStore: AppSettingsDataStore = AppSettingsDataStore(appContext)
    val database: HabitatDatabase = HabitatDatabase.create(appContext)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(settingsDataStore)
    val metaRepository: MetaRepository = MetaRepositoryImpl(database.appMetaDao())
    val timeBankRepository: TimeBankRepository = TimeBankRepositoryImpl(
        database = database,
        timeBankDao = database.timeBankDao(),
        appMetaDao = database.appMetaDao(),
    )
    val tamperNotifier: CurboxTamperNotifier = CurboxTamperNotifier(appContext)
    val curboxRepository: CurboxRepository = CurboxRepositoryImpl(
        context = appContext,
        database = database,
        baselineDao = database.curboxBaselineDao(),
        tamperDao = database.curboxTamperDao(),
        settingsRepository = settingsRepository,
        notifier = tamperNotifier,
    )
    val backupManager: BackupManager = BackupManager(settingsRepository)
}
