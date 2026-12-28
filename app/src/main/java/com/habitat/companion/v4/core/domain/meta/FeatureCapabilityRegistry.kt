package com.habitat.companion.v4.core.domain.meta

enum class CapabilityStatus { ACTIVE, VENDORED_OSS, FALLBACK }

data class FeatureCapabilityEntry(
    val id: String,
    val label: String,
    val status: CapabilityStatus,
    val detail: String,
)

/** Type-safe live capability registry guaranteeing zero silent feature drops (Part A #12). */
object FeatureCapabilityRegistry {
    val entries: List<FeatureCapabilityEntry> = listOf(
        FeatureCapabilityEntry("m3_150", "Material 3 1.5.0", CapabilityStatus.ACTIVE, "Stable expressive components & themes"),
        FeatureCapabilityEntry("compose_113_blur", "Compose 1.13 BlurRadiusSpec", CapabilityStatus.FALLBACK, "compileSdk 37.1 not installed; using RenderEffect/tonal frosted rim fallback"),
        FeatureCapabilityEntry("captured_av", "CapturedAnimatedVisibility", CapabilityStatus.FALLBACK, "compileSdk 37.1 not installed; using unified TaskCard implode-explode Box"),
        FeatureCapabilityEntry("graphics_shapes", "graphics-shapes 1.1.0", CapabilityStatus.ACTIVE, "Precomputed ShapeMorphCache polygon morphs"),
        FeatureCapabilityEntry("camera_compose", "camera-compose 1.5.0", CapabilityStatus.ACTIVE, "Embedded CameraXViewfinder in bottom drawer"),
        FeatureCapabilityEntry("shard_burst", "Shard Burst (Konfetti pattern)", CapabilityStatus.VENDORED_OSS, "core/oss/ShardBurstCanvas.kt (ISC pattern, zero-alloc)"),
        FeatureCapabilityEntry("reorderable", "Subtask Drag-to-Reorder", CapabilityStatus.ACTIVE, "sh.calvin.reorderable:reorderable:3.0.0"),
        FeatureCapabilityEntry("material_kolor", "Dynamic Color Palette", CapabilityStatus.FALLBACK, "HabitatPalette WCAG AA/AAA seed generator avoids Kotlin 2.2.21 conflict"),
        FeatureCapabilityEntry("backdrop_glass", "Optical Liquid Glass", CapabilityStatus.FALLBACK, "GPU specular rim & frosted overlay avoids API 33+ dep bloat"),
        FeatureCapabilityEntry("curbox_v7", "Curbox AIDL API v7", CapabilityStatus.ACTIVE, "SingleFlightBinderClient + two-phase spend guard"),
        FeatureCapabilityEntry("tasks_local", "Local Tasks (Room v6)", CapabilityStatus.ACTIVE, "Local-only tasks, subtasks & manual .json snapshot import"),
        FeatureCapabilityEntry("gemini_byok", "Gemini BYOK REST", CapabilityStatus.ACTIVE, "AndroidKeyStore vault + AiParseValidator"),
    )
}
