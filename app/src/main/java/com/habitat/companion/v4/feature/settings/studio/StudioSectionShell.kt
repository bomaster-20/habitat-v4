package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig

/** Collapsed-by-default expandable accordion section used by all 14 Theme Studio groups. */
@Composable
internal fun StudioAccordionSection(
    title: String,
    subtitle: String,
    testTag: String,
    frictionRuleId: String? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var toggleTrigger by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        toggleTrigger++
                        expanded = !expanded
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (frictionRuleId != null) HabitatFrictionBadge(frictionRuleId)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.ExpandMore,
                    activeIcon = Icons.Filled.ExpandLess,
                    active = expanded,
                    trigger = toggleTrigger,
                    passiveKey = expanded,
                    motionKind = IconMotionKind.CHEVRON_TURN,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    iconSize = 22.dp,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Spacer(Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

/** Pinned hideable live preview showing active typography, colors, progress style, and icons. */
@Composable
internal fun StudioLivePreviewCard(
    config: HabitatThemeConfig,
    visible: Boolean,
    onToggleVisible: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("studio_live_preview"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("LIVE PREVIEW · ${config.fontPairing.label.uppercase()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                HabitatIconButton(
                    onClick = onToggleVisible,
                    idleIcon = Icons.Outlined.VisibilityOff,
                    activeIcon = Icons.Outlined.Visibility,
                    active = !visible,
                    contentDescription = if (visible) "Hide live preview" else "Show live preview",
                    motionKind = IconMotionKind.SPRING_POP,
                    modifier = Modifier.testTag("studio_toggle_preview"),
                )
            }
            AnimatedVisibility(visible = visible) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("42m Bum Time", style = MaterialTheme.typography.headlineSmall.tabular(), color = MaterialTheme.colorScheme.onSurface)
                            Text("Readable contrast, crisp ${config.cornerStyle.label.lowercase()} corners.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HabitatMorphIcon(idleIcon = Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, iconSize = 18.dp)
                            HabitatMorphIcon(idleIcon = Icons.Outlined.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, iconSize = 18.dp)
                            HabitatMorphIcon(idleIcon = Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, iconSize = 18.dp)
                        }
                    }
                    HabitatProgressBar(progress = 0.68f, height = 8.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(config.progressStyle.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Button(onClick = {}, shape = CircleShape, modifier = Modifier.weight(1f)) {
                            Text("Lock In · 25m", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
