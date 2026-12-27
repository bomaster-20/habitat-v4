package com.habitat.companion.v4.core.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode
import com.habitat.companion.v4.core.domain.model.StatusClusterMode
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import kotlinx.serialization.json.Json

/** Extended Slice 3.8b DataStore keys kept separate so AppSettingsPrefsCodec stays <= 300 lines. */
internal object AppSettingsThemeExtCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val K_HERO_PRESET = stringPreferencesKey("theme_hero_card_preset")
    private val K_ICON_CURVE = stringPreferencesKey("theme_icon_morph_curve")
    private val K_ICON_SKEW = floatPreferencesKey("theme_icon_morph_skew")
    private val K_BOAT_TILT = stringPreferencesKey("theme_boat_tilt_strength")
    private val K_GEAR_LEFT = booleanPreferencesKey("theme_gear_on_left")
    private val K_STATUS_MODE = stringPreferencesKey("theme_status_cluster_mode")
    private val K_TAB_GESTURES = stringPreferencesKey("theme_tab_gestures_json")
    private val K_CAM_DOUBLE_FLIP = booleanPreferencesKey("theme_camera_double_tap_flip")
    private val K_CAM_DETENT = stringPreferencesKey("theme_camera_default_detent")
    private val K_TASK_CELEB_MODE = stringPreferencesKey("theme_task_celebration_mode")
    private val K_COLLAPSE_DELAY = intPreferencesKey("theme_task_collapse_delay_ms")
    private val K_HAPTIC_CHANNELS = stringPreferencesKey("theme_haptic_channels_json")
    private val K_MESH_ON = booleanPreferencesKey("theme_corner_mesh_enabled")
    private val K_MESH_INTENSITY = floatPreferencesKey("theme_corner_mesh_intensity")
    private val K_AURORA_ON = booleanPreferencesKey("theme_aurora_enabled")
    private val K_AURORA_INTENSITY = floatPreferencesKey("theme_aurora_intensity")
    private val K_AURORA_SPEED = floatPreferencesKey("theme_aurora_speed")
    private val K_CARD_OPACITY = floatPreferencesKey("theme_card_opacity")
    private val K_SEASONAL_MODE = stringPreferencesKey("theme_seasonal_effect_mode")
    private val K_SEASONAL_INTENSITY = floatPreferencesKey("theme_seasonal_intensity")
    private val K_PLAYFUL_VIBES = booleanPreferencesKey("theme_playful_vibes_enabled")

    fun write(p: MutablePreferences, t: HabitatThemeConfig) {
        p[K_HERO_PRESET] = t.heroCardPreset.name
        p[K_ICON_CURVE] = t.iconMorphCurve.name
        p[K_ICON_SKEW] = t.iconMorphSkewStrength.coerceIn(0f, 1.5f)
        p[K_BOAT_TILT] = t.boatTiltStrength.name
        p[K_GEAR_LEFT] = t.gearOnLeft
        p[K_STATUS_MODE] = t.statusClusterMode.name
        p[K_TAB_GESTURES] = json.encodeToString(TabGestureMap.serializer(), t.tabGestures)
        p[K_CAM_DOUBLE_FLIP] = t.cameraDoubleTapFlipEnabled
        p[K_CAM_DETENT] = t.cameraDefaultDetent.name
        p[K_TASK_CELEB_MODE] = t.taskCelebrationMode.name
        p[K_COLLAPSE_DELAY] = t.taskCollapseDelayMs.coerceIn(0, 1200)
        p[K_HAPTIC_CHANNELS] = json.encodeToString(HapticChannelConfig.serializer(), t.hapticChannels)
        p[K_MESH_ON] = t.cornerMeshEnabled
        p[K_MESH_INTENSITY] = t.cornerMeshIntensity.coerceIn(0f, 1f)
        p[K_AURORA_ON] = t.auroraEnabled
        p[K_AURORA_INTENSITY] = t.auroraIntensity.coerceIn(0f, 1f)
        p[K_AURORA_SPEED] = t.auroraSpeed.coerceIn(0.25f, 2.0f)
        p[K_CARD_OPACITY] = t.cardOpacity.coerceIn(0.55f, 1.0f)
        p[K_SEASONAL_MODE] = t.seasonalEffectMode.name
        p[K_SEASONAL_INTENSITY] = t.seasonalIntensity.coerceIn(0f, 1f)
        p[K_PLAYFUL_VIBES] = t.playfulVibesEnabled
    }

    fun applyTo(base: HabitatThemeConfig, p: Preferences): HabitatThemeConfig {
        val legacyAnim = p[AppSettingsPrefsCodec.K_ANIM_GRADIENT]
        val legacyInt = p[AppSettingsPrefsCodec.K_GRADIENT_INTENSITY]
        val gestures = p[K_TAB_GESTURES]?.let { raw ->
            runCatching { json.decodeFromString(TabGestureMap.serializer(), raw) }.getOrNull()
        } ?: TabGestureMap()
        val channels = p[K_HAPTIC_CHANNELS]?.let { raw ->
            runCatching { json.decodeFromString(HapticChannelConfig.serializer(), raw) }.getOrNull()
        } ?: HapticChannelConfig()
        val safeDelay = p[K_COLLAPSE_DELAY] ?: 600
        return base.copy(
            heroCardPreset = safeEnumValueOf(p[K_HERO_PRESET], HeroCardPreset.LIVING_VAULT_ARC),
            iconMorphCurve = safeEnumValueOf(p[K_ICON_CURVE], IconMorphCurve.ELASTIC_EXPRESSIVE),
            iconMorphSkewStrength = (p[K_ICON_SKEW] ?: 1.0f).coerceIn(0f, 1.5f),
            boatTiltStrength = safeEnumValueOf(p[K_BOAT_TILT], BoatTiltStrength.WHISPER),
            gearOnLeft = p[K_GEAR_LEFT] ?: false,
            statusClusterMode = safeEnumValueOf(p[K_STATUS_MODE], StatusClusterMode.CONTRACTIONS),
            tabGestures = gestures,
            cameraDoubleTapFlipEnabled = p[K_CAM_DOUBLE_FLIP] ?: true,
            cameraDefaultDetent = safeEnumValueOf(p[K_CAM_DETENT], CameraSnapDetent.SQUARE_1_1),
            taskCelebrationMode = safeEnumValueOf(p[K_TASK_CELEB_MODE], TaskCelebrationMode.CARD_PULSE),
            taskCollapseDelayMs = safeDelay.coerceIn(0, 1200),
            hapticChannels = channels,
            cornerMeshEnabled = p[K_MESH_ON] ?: (legacyAnim ?: true),
            cornerMeshIntensity = (p[K_MESH_INTENSITY] ?: legacyInt ?: 0.70f).coerceIn(0f, 1f),
            auroraEnabled = p[K_AURORA_ON] ?: (legacyAnim ?: true),
            auroraIntensity = (p[K_AURORA_INTENSITY] ?: ((legacyInt ?: 0.65f) * 0.85f)).coerceIn(0f, 1f),
            auroraSpeed = (p[K_AURORA_SPEED] ?: 1.0f).coerceIn(0.25f, 2.0f),
            cardOpacity = (p[K_CARD_OPACITY] ?: 0.92f).coerceIn(0.55f, 1.0f),
            seasonalEffectMode = safeEnumValueOf(p[K_SEASONAL_MODE], SeasonalEffectMode.AUTO_BY_MONTH),
            seasonalIntensity = (p[K_SEASONAL_INTENSITY] ?: 0.55f).coerceIn(0f, 1f),
            playfulVibesEnabled = p[K_PLAYFUL_VIBES] ?: true,
        )
    }
}
