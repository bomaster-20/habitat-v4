package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode
import com.habitat.companion.v4.core.domain.model.SeasonalEffectResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitatSeasonalCornersTest {

    @Test
    fun autoByMonthMapsAllTwelveMonthsAccurately() {
        val expected = mapOf(
            1 to SeasonalEffectMode.SNOWFLAKES,
            2 to SeasonalEffectMode.SNOWFLAKES,
            3 to SeasonalEffectMode.SPRING_PETALS,
            4 to SeasonalEffectMode.SPRING_PETALS,
            5 to SeasonalEffectMode.SPRING_PETALS,
            6 to SeasonalEffectMode.SUMMER_SPARKS,
            7 to SeasonalEffectMode.SUMMER_SPARKS,
            8 to SeasonalEffectMode.SUMMER_SPARKS,
            9 to SeasonalEffectMode.AUTUMN_LEAVES,
            10 to SeasonalEffectMode.AUTUMN_LEAVES,
            11 to SeasonalEffectMode.AUTUMN_LEAVES,
            12 to SeasonalEffectMode.SNOWFLAKES,
        )
        for ((month, season) in expected) {
            assertEquals("Month $month", season, SeasonalEffectResolver.resolve(SeasonalEffectMode.AUTO_BY_MONTH, month))
        }
    }

    @Test
    fun explicitModesOverrideMonth() {
        assertEquals(SeasonalEffectMode.OFF, SeasonalEffectResolver.resolve(SeasonalEffectMode.OFF, 12))
        assertEquals(SeasonalEffectMode.SNOWFLAKES, SeasonalEffectResolver.resolve(SeasonalEffectMode.SNOWFLAKES, 7))
        assertEquals(SeasonalEffectMode.AUTUMN_LEAVES, SeasonalEffectResolver.resolve(SeasonalEffectMode.AUTUMN_LEAVES, 4))
    }
}
