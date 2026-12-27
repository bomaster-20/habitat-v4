package com.habitat.companion.v4.app

import android.content.Context
import com.habitat.companion.v4.core.data.backup.BackupManager
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.data.prefs.AppSettingsDataStore
import com.habitat.companion.v4.core.data.repository.MetaRepositoryImpl
import com.habitat.companion.v4.core.data.repository.ProofRepositoryImpl
import com.habitat.companion.v4.core.data.repository.SettingsRepositoryImpl
import com.habitat.companion.v4.core.data.repository.TaskRepositoryImpl
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.data.security.LocalSecretVault
import com.habitat.companion.v4.core.data.time.SystemHabitatClock
import com.habitat.companion.v4.core.design.components.FrictionGateController
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.MetaRepository
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SecretVault
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import com.habitat.companion.v4.integration.ai.GeminiProofClient
import com.habitat.companion.v4.integration.curbox.CurboxRepositoryImpl
import com.habitat.companion.v4.integration.curbox.CurboxTamperNotifier
import com.habitat.companion.v4.integration.speech.HabitatSpeechController
import com.habitat.companion.v4.integration.tasks.TasksOrgBridgeImpl

/**
 * Runtime dependency container wired exclusively to REAL DataStore, Room v5,
 * SystemHabitatClock, SingleFlightAction, FrictionGateController, SpeechRecognizer,
 * LocalSecretVault, BYOK Gemini REST, Tasks.org dual-provider bridge, and Curbox AIDL v7.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: HabitatClock = SystemHabitatClock()
    val singleFlight: SingleFlightAction = SingleFlightAction()
    val frictionGate: FrictionGateController = FrictionGateController(clock)
    val speechController: HabitatSpeechController = HabitatSpeechController(appContext)

    val settingsDataStore: AppSettingsDataStore = AppSettingsDataStore(appContext)
    val database: HabitatDatabase = HabitatDatabase.create(appContext)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(settingsDataStore)
    val metaRepository: MetaRepository = MetaRepositoryImpl(database.appMetaDao())
    val timeBankRepository: TimeBankRepository = TimeBankRepositoryImpl(
        database = database,
        timeBankDao = database.timeBankDao(),
        appMetaDao = database.appMetaDao(),
        settingsRepository = settingsRepository,
        clock = clock,
    )
    val secretVault: SecretVault = LocalSecretVault(appContext)
    val proofPhotoStore: ProofPhotoStore = ProofPhotoStore(appContext)
    val geminiProofClient: GeminiProofClient = GeminiProofClient()
    val proofRepository: ProofRepository = ProofRepositoryImpl(
        database = database,
        proofDao = database.proofDao(),
        timeBankDao = database.timeBankDao(),
        photoStore = proofPhotoStore,
        secretVault = secretVault,
        settingsRepository = settingsRepository,
        geminiClient = geminiProofClient,
        clock = clock,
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
    val tasksOrgBridge: TasksOrgBridge = TasksOrgBridgeImpl(appContext)
    val taskRepository: TaskRepository = TaskRepositoryImpl(
        database = database,
        taskDao = database.taskDao(),
        subtaskDao = database.subtaskDao(),
        timeBankDao = database.timeBankDao(),
        settingsRepository = settingsRepository,
        secretVault = secretVault,
        geminiClient = geminiProofClient,
        tasksOrgBridge = tasksOrgBridge,
        clock = clock,
    )
    val backupManager: BackupManager = BackupManager(settingsRepository)
}
