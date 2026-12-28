package com.habitat.companion.v4.app

import android.content.Context
import com.habitat.companion.v4.core.data.backup.BackupManager
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.data.prefs.AppSettingsDataStore
import com.habitat.companion.v4.core.data.repository.CalendarRepositoryImpl
import com.habitat.companion.v4.core.data.repository.MetaRepositoryImpl
import com.habitat.companion.v4.core.data.repository.ProofRepositoryImpl
import com.habitat.companion.v4.core.data.repository.SettingsRepositoryImpl
import com.habitat.companion.v4.core.data.repository.TaskRepositoryImpl
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.data.security.LocalSecretVault
import com.habitat.companion.v4.core.data.time.SystemHabitatClock
import com.habitat.companion.v4.core.design.components.FrictionGateController
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.event.HabitatDomainEvent
import com.habitat.companion.v4.core.domain.event.HabitatDomainEventBus
import com.habitat.companion.v4.core.domain.repository.CalendarRepository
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
import com.habitat.companion.v4.integration.calendar.CalendarProviderBridge
import com.habitat.companion.v4.integration.curbox.CurboxRepositoryImpl
import com.habitat.companion.v4.integration.curbox.CurboxTamperNotifier
import com.habitat.companion.v4.integration.icon.AppIconSwitcher
import com.habitat.companion.v4.integration.speech.HabitatSpeechController
import com.habitat.companion.v4.integration.tasks.TasksOrgBridgeImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Runtime dependency container wired exclusively to REAL DataStore, Room v6,
 * SystemHabitatClock, SingleFlightAction, HabitatDomainEventBus, FrictionGateController,
 * SpeechRecognizer, LocalSecretVault, BYOK Gemini REST, Tasks.org bridge, CalendarContract,
 * AppIconSwitcher, and Curbox AIDL v7.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val clock: HabitatClock = SystemHabitatClock()
    val singleFlight: SingleFlightAction = SingleFlightAction()
    val domainEventBus: HabitatDomainEventBus = HabitatDomainEventBus()
    val frictionGate: FrictionGateController = FrictionGateController(clock)
    val speechController: HabitatSpeechController = HabitatSpeechController(appContext)
    val appIconSwitcher: AppIconSwitcher = AppIconSwitcher(appContext, domainEventBus, singleFlight, clock)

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
        tamperDao = database.curboxTamperDao(),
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
        appMetaDao = database.appMetaDao(),
        timeBankRepository = timeBankRepository,
        settingsRepository = settingsRepository,
        notifier = tamperNotifier,
        clock = clock,
    )
    val tasksOrgBridgeImpl: TasksOrgBridgeImpl = TasksOrgBridgeImpl(appContext, clock)
    val tasksOrgBridge: TasksOrgBridge = tasksOrgBridgeImpl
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
    val calendarProviderBridge: CalendarProviderBridge = CalendarProviderBridge(appContext)
    val calendarRepository: CalendarRepository = CalendarRepositoryImpl(
        bridge = calendarProviderBridge,
        linkDao = database.calendarEventLinkDao(),
        eventBus = domainEventBus,
        clock = clock,
    )
    val backupManager: BackupManager = BackupManager(settingsRepository)

    init {
        // Optional Focus Dial -> Calendar auto-log subscriber (zero cross-feature imports).
        appScope.launch {
            domainEventBus.events.collect { event ->
                if (event is HabitatDomainEvent.FocusFinished) {
                    val s = settingsRepository.settings.first()
                    val targetCal = s.focusLogCalendarId ?: s.defaultWriteCalendarId
                    if (s.autoLogFocusSessionsToCalendar && targetCal != null && calendarRepository.hasWritePermission()) {
                        calendarRepository.createEvent(
                            CalendarEventDraft(
                                calendarId = targetCal,
                                title = "Focus: ${event.label.ifBlank { "${event.durationMinutes}m session" }}",
                                description = "Logged automatically by Habitat (${event.durationMinutes}m).",
                                startEpochMs = event.startedAtMs,
                                endEpochMs = event.startedAtMs + event.durationMinutes * 60_000L,
                                isAllDay = false,
                                linkedEntityType = CalendarAgendaFormatter.ENTITY_FOCUS_LOG,
                                linkedEntityId = "${event.startedAtMs}",
                            ),
                        )
                    }
                }
            }
        }
    }
}
