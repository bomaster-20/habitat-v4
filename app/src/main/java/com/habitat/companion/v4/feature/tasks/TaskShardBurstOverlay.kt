package com.habitat.companion.v4.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.habitat.companion.v4.core.oss.HabitatShardBurstCanvas

/** Thin feature wrapper over the vendored zero-alloc shard burst canvas. */
@Composable
internal fun TaskShardBurstOverlay(
    trigger: Int,
    isFrog: Boolean,
    modifier: Modifier = Modifier,
) {
    HabitatShardBurstCanvas(
        trigger = trigger,
        isFrog = isFrog,
        modifier = modifier,
    )
}
