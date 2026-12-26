package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Pure-Kotlin customizable page transition presets for tab switching and drill-down navigation.
 */
@Serializable
enum class PageTransitionStyle(
    val label: String,
    val description: String,
) {
    SHARED_AXIS_DEPTH(
        label = "Shared Axis Depth",
        description = "Directional slide with subtle depth scale.",
    ),
    SPRING_CAROUSEL(
        label = "Spring Carousel",
        description = "Kinetic deck with bouncy settle and squash.",
    ),
    IRIS_FOCUS(
        label = "Iris Focus",
        description = "Anchored rounded reveal expanding from tap side.",
    ),
    TACTILE_LIFT(
        label = "Tactile Lift",
        description = "Incoming card rises while outgoing ducks back.",
    ),
    BLOCKY_SHUTTER(
        label = "Blocky Shutter",
        description = "Snappy angled card pivot settled under 280ms.",
    );

    companion object {
        fun fromStored(raw: String?): PageTransitionStyle =
            safeEnumValueOf(raw, SHARED_AXIS_DEPTH)
    }
}
