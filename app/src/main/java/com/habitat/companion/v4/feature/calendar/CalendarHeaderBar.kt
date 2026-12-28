package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.calendar.CalendarViewMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Connected ButtonGroup view bar + Voice Yap mic + Jump-to-Today + Calendar Picker pill. */
@Composable
internal fun CalendarHeaderBar(
    viewMode: CalendarViewMode,
    selectedDate: LocalDate,
    hasReadPermission: Boolean,
    activeCalCount: Int,
    totalCalCount: Int,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onJumpToday: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenVoiceYap: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val modes = CalendarViewMode.entries
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HabitatLiquidButtonGroup(
                options = modes.map { it.label },
                selectedIndex = modes.indexOf(viewMode).coerceAtLeast(0),
                onSelect = { onSetViewMode(modes[it]) },
                modifier = Modifier.weight(1f).testTag("cal_mode_group"),
            )
            if (onOpenVoiceYap != null) {
                HabitatMorphIconButton(
                    actionId = HabitatActionId.VOICE_YAP,
                    onClick = onOpenVoiceYap,
                    contentDescription = "Voice Yap schedule",
                    modifier = Modifier.testTag("cal_yap_btn"),
                )
            }
            HabitatMorphIconButton(
                actionId = HabitatActionId.JUMP_TODAY,
                onClick = onJumpToday,
                contentDescription = "Jump to today",
                modifier = Modifier.testTag("cal_jump_today"),
            )
        }
        if (totalCalCount > 0 && hasReadPermission) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
                HabitatMorphChip(
                    label = "Calendars ($activeCalCount/$totalCalCount) ▾",
                    selected = activeCalCount in 1 until totalCalCount,
                    onClick = onOpenPicker,
                    modifier = Modifier.testTag("cal_picker_pill"),
                )
            }
        }
    }
}
