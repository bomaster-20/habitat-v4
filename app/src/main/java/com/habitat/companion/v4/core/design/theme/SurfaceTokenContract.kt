package com.habitat.companion.v4.core.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Paired (container, content, hairline) surface tuples eliminating black-on-black text
 * on transparent Scaffold/Surface layers across Light, Dark, and AMOLED Polarity.
 */
@Immutable
data class SurfaceTokenPair(
    val container: Color,
    val content: Color,
    val mutedContent: Color,
    val hairline: Color,
)

@Immutable
data class SurfaceTokenContract(
    val canvas: SurfaceTokenPair,
    val card: SurfaceTokenPair,
    val elevatedCard: SurfaceTokenPair,
    val accentPill: SurfaceTokenPair,
    val secondaryPill: SurfaceTokenPair,
    val tertiaryPill: SurfaceTokenPair,
    val alertPill: SurfaceTokenPair,
    val scrimOverlay: SurfaceTokenPair,
) {
    companion object {
        fun from(cs: ColorScheme, cardAlpha: Float = 0.92f): SurfaceTokenContract {
            val safeAlpha = cardAlpha.coerceIn(0.60f, 1.0f)
            return SurfaceTokenContract(
                canvas = SurfaceTokenPair(cs.background, cs.onBackground, cs.onSurfaceVariant, cs.outlineVariant.copy(alpha = 0.45f)),
                card = SurfaceTokenPair(cs.surfaceContainer.copy(alpha = safeAlpha), cs.onSurface, cs.onSurfaceVariant, cs.outlineVariant.copy(alpha = 0.65f)),
                elevatedCard = SurfaceTokenPair(cs.surfaceContainerHigh.copy(alpha = safeAlpha), cs.onSurface, cs.onSurfaceVariant, cs.outlineVariant.copy(alpha = 0.72f)),
                accentPill = SurfaceTokenPair(cs.primaryContainer, cs.onPrimaryContainer, cs.onPrimaryContainer.copy(alpha = 0.78f), cs.primary.copy(alpha = 0.55f)),
                secondaryPill = SurfaceTokenPair(cs.secondaryContainer, cs.onSecondaryContainer, cs.onSecondaryContainer.copy(alpha = 0.78f), cs.secondary.copy(alpha = 0.45f)),
                tertiaryPill = SurfaceTokenPair(cs.tertiaryContainer, cs.onTertiaryContainer, cs.onTertiaryContainer.copy(alpha = 0.78f), cs.tertiary.copy(alpha = 0.45f)),
                alertPill = SurfaceTokenPair(cs.errorContainer, cs.onErrorContainer, cs.onErrorContainer.copy(alpha = 0.85f), cs.error.copy(alpha = 0.55f)),
                scrimOverlay = SurfaceTokenPair(cs.scrim.copy(alpha = 0.76f), cs.inverseOnSurface, cs.inverseOnSurface.copy(alpha = 0.82f), cs.outlineVariant.copy(alpha = 0.35f)),
            )
        }
    }
}

val habitatSurfaceTokens: SurfaceTokenContract
    @Composable
    @ReadOnlyComposable
    get() = SurfaceTokenContract.from(MaterialTheme.colorScheme, LocalHabitatDesignTokens.current.cardOpacity)
