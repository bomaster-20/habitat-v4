package com.habitat.companion.v4.core.domain.chrome

enum class SmartStripMode {
    FULL,
    MICRO_PILL,
    HIDDEN,
}

/** Pure Kotlin state machine for calm scroll-hide, flick-reveal, 2.5s peek, and urgent timer micro-pill. */
data class SmartChromeScrollState(
    val autoHideEnabled: Boolean = true,
    val barsVisible: Boolean = true,
    val accumulatedScrollPx: Float = 0f,
    val urgentTimerActive: Boolean = false,
    val peekActive: Boolean = false,
    val forceHidden: Boolean = false,
) {
    val effectiveStripMode: SmartStripMode
        get() = when {
            forceHidden -> SmartStripMode.HIDDEN
            peekActive -> SmartStripMode.FULL
            !autoHideEnabled -> SmartStripMode.FULL
            barsVisible -> SmartStripMode.FULL
            urgentTimerActive -> SmartStripMode.MICRO_PILL
            else -> SmartStripMode.HIDDEN
        }

    val bottomChromeVisible: Boolean
        get() = when {
            forceHidden -> false
            !autoHideEnabled -> true
            else -> barsVisible || peekActive
        }

    /** Applies vertical scroll delta (negative = scrolling down/reading further; positive = scrolling up). */
    fun onScrollDelta(dyPx: Float, hideThresholdPx: Float = 72f, showThresholdPx: Float = 36f): SmartChromeScrollState {
        if (!autoHideEnabled || forceHidden) return this
        if (dyPx < 0f) {
            // Reading further down -> accumulate downward scroll
            val nextAccum = if (accumulatedScrollPx > 0f) dyPx else accumulatedScrollPx + dyPx
            val shouldHide = nextAccum <= -hideThresholdPx
            return copy(
                accumulatedScrollPx = if (shouldHide) 0f else nextAccum,
                barsVisible = if (shouldHide) false else barsVisible,
            )
        } else if (dyPx > 0f) {
            // Scrolling up / upward flick -> reveal immediately past threshold
            val nextAccum = if (accumulatedScrollPx < 0f) dyPx else accumulatedScrollPx + dyPx
            val shouldShow = nextAccum >= showThresholdPx
            return copy(
                accumulatedScrollPx = if (shouldShow) 0f else nextAccum,
                barsVisible = if (shouldShow) true else barsVisible,
            )
        }
        return this
    }

    fun onTopReached(): SmartChromeScrollState = copy(barsVisible = true, accumulatedScrollPx = 0f)

    fun withPeek(active: Boolean): SmartChromeScrollState = copy(peekActive = active)

    fun withUrgentTimer(active: Boolean): SmartChromeScrollState = copy(urgentTimerActive = active)

    fun withForceHidden(hidden: Boolean): SmartChromeScrollState = copy(forceHidden = hidden)

    companion object {
        const val PEEK_DURATION_MS = 2_500L
    }
}
