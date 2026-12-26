package com.habitat.companion.v4.core.design.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.habitat.companion.v4.core.design.theme.tabular
import kotlinx.coroutines.delay

/**
 * Isolated leaf ticker so parent screens (Home, Focus, Smart Status Strip)
 * never recompose every second during active focus or unlock countdowns.
 */
@Composable
fun LiveCountdownText(
    endsAtEpochMs: Long,
    prefix: String = "",
    suffix: String = "",
    expiredText: String = "0:00",
    compactMinutesOnly: Boolean = false,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember(endsAtEpochMs) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(endsAtEpochMs) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            if (current >= endsAtEpochMs) break
            val sleepMs = if (compactMinutesOnly) 15_000L else 1_000L
            delay(sleepMs)
        }
    }

    val remainingMs = (endsAtEpochMs - nowMs).coerceAtLeast(0L)
    val text = if (remainingMs == 0L) {
        expiredText
    } else if (compactMinutesOnly) {
        val mins = ((remainingMs + 59_999L) / 60_000L).toInt()
        "$prefix${mins}m$suffix"
    } else {
        val totalSec = (remainingMs / 1_000L).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val body = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
        "$prefix$body$suffix"
    }

    Text(
        text = text,
        style = style.tabular(),
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}
