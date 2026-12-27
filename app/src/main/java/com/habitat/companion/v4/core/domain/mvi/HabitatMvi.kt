package com.habitat.companion.v4.core.domain.mvi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Single MVI contract for Slice 4+ ViewModels: uiState + onIntent + buffered effects. */
interface HabitatUiIntent
interface HabitatUiEffect

interface HabitatMviHost<S, I : HabitatUiIntent, E : HabitatUiEffect> {
    val uiState: StateFlow<S>
    val effects: Flow<E>
    fun onIntent(intent: I)
}

/** Shared reversible Undo payload emitted to the single root HabitatUndoHost. */
data class HabitatUndoAction(
    val id: String,
    val message: String,
    val actionLabel: String = "Undo",
    val onUndo: suspend () -> Unit,
)
