package com.habitat.companion.v4.core.domain.wrapped

import kotlinx.serialization.Serializable

@Serializable
enum class WrappedPeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
}

@Serializable
data class RankedCount(
    val label: String,
    val count: Int,
)

@Serializable
data class WrappedRecap(
    val period: WrappedPeriod,
    val periodLabel: String,
    val savedPassCount: Int,
    val failedCount: Int,
    val passRatePercent: Int,
    val earnedMinutes: Int,
    val spentMinutes: Int,
    val netBalanceMinutes: Int,
    val topCategory: String,
    val topCategories: List<RankedCount>,
    val topTags: List<RankedCount>,
    val bestStreakDays: Int,
    val collagePhotoPaths: List<String>,
    val headline: String,
    val summaryLine: String,
    val shareText: String,
)
