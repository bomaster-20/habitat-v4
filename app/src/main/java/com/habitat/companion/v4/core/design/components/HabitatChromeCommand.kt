package com.habitat.companion.v4.core.design.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.habitat.companion.v4.core.domain.model.TabGestureAction

/** Lightweight command bus so tab gestures & header contractions can trigger sub-sheets/routes cleanly. */
@Immutable
data class HabitatChromeCommand(
    val action: TabGestureAction? = null,
    val seq: Int = 0,
    val settingsTargetRoute: String? = null,
    val settingsTargetDeck: String? = null,
    val settingsFocusAnchorId: String? = null,
    val settingsSeq: Int = 0,
)

val LocalHabitatChromeCommand = staticCompositionLocalOf { HabitatChromeCommand() }
