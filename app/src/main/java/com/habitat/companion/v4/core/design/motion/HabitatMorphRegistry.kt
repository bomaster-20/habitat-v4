package com.habitat.companion.v4.core.design.motion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.ui.graphics.vector.ImageVector
import com.habitat.companion.v4.core.domain.model.IconMorphCurve

enum class MorphShapeFamily {
    PILL_TO_SQUIRCLE,
    CIRCLE_TO_COOKIE,
    ROUNDED_TO_PILL,
    SQUIRCLE_TO_CIRCLE,
}

enum class HabitatActionId {
    ADD_TASK, ADD_EVENT, VOICE_YAP, IMPORT_TASKS, SYNC_REFRESH,
    SCHEDULE_TASK, PROOF_CAMERA, COMPLETE_TASK, PIN_FROG,
    FILTER_CHIP, SORT_MENU, JUMP_TODAY, DELETE_ITEM, EDIT_ITEM,
    BACK_NAV, CLOSE_SHEET, SEARCH_OPEN, SETTINGS_OPEN,
    CALENDAR_VIEW, HEATMAP_OPEN, AI_TAG_REFINE,
}

data class HabitatMorphSpec(
    val idleGlyph: ImageVector,
    val activeGlyph: ImageVector,
    val curve: IconMorphCurve,
    val skewStrength: Float,
    val shapeFamily: MorphShapeFamily,
    val hapticChannel: HabitatHapticKind,
    val motionKind: IconMotionKind,
    val a11yLabel: String,
)

/**
 * Single semantic morph registry pairing every Phase 1+ action ID to cohesive
 * glyph pairs, curves, skewX bounds, shape morph family, haptics, and a11y label.
 */
object HabitatMorphRegistry {
    private val specs: Map<HabitatActionId, HabitatMorphSpec> = mapOf(
        HabitatActionId.ADD_TASK to HabitatMorphSpec(Icons.Outlined.Add, Icons.Filled.Add, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.0f, MorphShapeFamily.SQUIRCLE_TO_CIRCLE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.SPRING_POP, "Add task"),
        HabitatActionId.ADD_EVENT to HabitatMorphSpec(Icons.Outlined.Event, Icons.Filled.Event, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.0f, MorphShapeFamily.SQUIRCLE_TO_CIRCLE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.SPRING_POP, "Add event"),
        HabitatActionId.VOICE_YAP to HabitatMorphSpec(Icons.Outlined.MicNone, Icons.Filled.Mic, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.1f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.TAB_GESTURE, IconMotionKind.TILT_BOUNCE, "Voice yap"),
        HabitatActionId.IMPORT_TASKS to HabitatMorphSpec(Icons.Outlined.UploadFile, Icons.Filled.UploadFile, IconMorphCurve.MECHANICAL_DETENT, 0.9f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.DROP_PRESS, "Import tasks"),
        HabitatActionId.SYNC_REFRESH to HabitatMorphSpec(Icons.Outlined.Refresh, Icons.Filled.Refresh, IconMorphCurve.CRISP_SNAP, 0.9f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.SPIN_SETTLE, "Sync refresh"),
        HabitatActionId.SCHEDULE_TASK to HabitatMorphSpec(Icons.Outlined.Schedule, Icons.Filled.Schedule, IconMorphCurve.MECHANICAL_DETENT, 1.0f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CAMERA_SNAP, IconMotionKind.HINGE_FLIP, "Schedule on calendar"),
        HabitatActionId.PROOF_CAMERA to HabitatMorphSpec(Icons.Outlined.CameraAlt, Icons.Filled.CameraAlt, IconMorphCurve.MECHANICAL_DETENT, 1.1f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CAMERA_SNAP, IconMotionKind.LENS_CLICK, "Snap AI proof"),
        HabitatActionId.COMPLETE_TASK to HabitatMorphSpec(Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.0f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.TASK_COMPLETE, IconMotionKind.SPRING_POP, "Complete task"),
        HabitatActionId.PIN_FROG to HabitatMorphSpec(Icons.Outlined.LocalFireDepartment, Icons.Filled.LocalFireDepartment, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.2f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.MILESTONE, IconMotionKind.TILT_BOUNCE, "Pin as Frog"),
        HabitatActionId.FILTER_CHIP to HabitatMorphSpec(Icons.Outlined.FilterList, Icons.Filled.FilterList, IconMorphCurve.CRISP_SNAP, 0.85f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.DIAL_TICK, IconMotionKind.NAV_TAB_POP, "Filter"),
        HabitatActionId.SORT_MENU to HabitatMorphSpec(Icons.AutoMirrored.Outlined.Sort, Icons.AutoMirrored.Outlined.Sort, IconMorphCurve.MECHANICAL_DETENT, 0.9f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.CHEVRON_TURN, "Sort and filter"),
        HabitatActionId.JUMP_TODAY to HabitatMorphSpec(Icons.Outlined.Today, Icons.Filled.Today, IconMorphCurve.CRISP_SNAP, 0.85f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.ARROW_NUDGE, "Jump to today"),
        HabitatActionId.DELETE_ITEM to HabitatMorphSpec(Icons.Outlined.Delete, Icons.Filled.Delete, IconMorphCurve.CRISP_SNAP, 1.0f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.REJECT, IconMotionKind.DROP_PRESS, "Delete"),
        HabitatActionId.EDIT_ITEM to HabitatMorphSpec(Icons.Outlined.Edit, Icons.Filled.Edit, IconMorphCurve.CRISP_SNAP, 0.85f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.HINGE_FLIP, "Edit"),
        HabitatActionId.BACK_NAV to HabitatMorphSpec(Icons.AutoMirrored.Outlined.ArrowBack, Icons.AutoMirrored.Filled.ArrowBack, IconMorphCurve.CRISP_SNAP, 0.9f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.ARROW_NUDGE, "Back"),
        HabitatActionId.CLOSE_SHEET to HabitatMorphSpec(Icons.Outlined.Close, Icons.Filled.Close, IconMorphCurve.CRISP_SNAP, 0.8f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.SPIN_SETTLE, "Close"),
        HabitatActionId.SEARCH_OPEN to HabitatMorphSpec(Icons.Outlined.Search, Icons.Filled.Search, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.0f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.LENS_CLICK, "Search"),
        HabitatActionId.SETTINGS_OPEN to HabitatMorphSpec(Icons.Outlined.Settings, Icons.Filled.Settings, IconMorphCurve.MECHANICAL_DETENT, 1.0f, MorphShapeFamily.CIRCLE_TO_COOKIE, HabitatHapticKind.CONTEXT_CLICK, IconMotionKind.SPIN_SETTLE, "Settings"),
        HabitatActionId.CALENDAR_VIEW to HabitatMorphSpec(Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth, IconMorphCurve.ELASTIC_EXPRESSIVE, 0.95f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.TAB_GESTURE, IconMotionKind.NAV_TAB_POP, "Calendar view"),
        HabitatActionId.HEATMAP_OPEN to HabitatMorphSpec(Icons.AutoMirrored.Outlined.EventNote, Icons.AutoMirrored.Outlined.EventNote, IconMorphCurve.ELASTIC_EXPRESSIVE, 0.9f, MorphShapeFamily.ROUNDED_TO_PILL, HabitatHapticKind.TAB_GESTURE, IconMotionKind.SPRING_POP, "Activity heatmap"),
        HabitatActionId.AI_TAG_REFINE to HabitatMorphSpec(Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome, IconMorphCurve.ELASTIC_EXPRESSIVE, 1.15f, MorphShapeFamily.PILL_TO_SQUIRCLE, HabitatHapticKind.CONFIRM, IconMotionKind.TILT_BOUNCE, "AI auto-tag"),
    )

    fun specFor(id: HabitatActionId): HabitatMorphSpec = specs.getValue(id)
    fun all(): Map<HabitatActionId, HabitatMorphSpec> = specs
}
