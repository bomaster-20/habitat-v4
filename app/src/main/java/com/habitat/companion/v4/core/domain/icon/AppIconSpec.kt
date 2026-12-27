package com.habitat.companion.v4.core.domain.icon

import kotlinx.serialization.Serializable

/** 9 minimal-geometric adaptive launcher icon specs (Round 2: H-Matrix default + 8 crafted marks). */
@Serializable
enum class HabitatAppIconId(
    val aliasSimpleName: String,
    val label: String,
    val tagline: String,
) {
    H_MATRIX("AliasHMatrix", "H-Matrix", "V2 dot-matrix H with amber corners"),
    SPLIT_PILLAR("AliasSplitPillar", "Split Pillar", "Twin monoliths bridged by keystone"),
    PULSE_NODE("AliasPulseNode", "Pulse Node", "Rounded diamond with pulse dot"),
    HORIZON_GATE("AliasHorizonGate", "Horizon Gate", "Stepped arches & rising sun dot"),
    ORBIT_CROSS("AliasOrbitCross", "Orbit Cross", "Dual tilted ellipses & core node"),
    FOLDED_TILE("AliasFoldedTile", "Folded Tile", "Isometric folded tonal facet"),
    STACKED_STRATA("AliasStackedStrata", "Stacked Strata", "3 staggered focus/schedule pills"),
    HEX_DIAL("AliasHexDial", "Hex Dial", "Hexagonal Focus Dial progress arc"),
    BEACON_GRID("AliasBeaconGrid", "Beacon Grid", "3×3 grid with 1 luminous tile"),
    ;

    companion object {
        val DEFAULT = H_MATRIX
        fun fromAliasOrDefault(raw: String?): HabitatAppIconId =
            entries.firstOrNull { it.name == raw || it.aliasSimpleName == raw } ?: DEFAULT
    }
}

data class IconSwitchStep(val aliasSimpleName: String, val enable: Boolean)

/** Guarantees zero chance of leaving 0 launcher icons: ENABLE target FIRST, DISABLE old 8 SECOND. */
object AppIconSwitchPlanner {
    fun buildPlan(target: HabitatAppIconId): List<IconSwitchStep> {
        val enableFirst = IconSwitchStep(target.aliasSimpleName, enable = true)
        val disableOthers = HabitatAppIconId.entries
            .filterNot { it == target }
            .map { IconSwitchStep(it.aliasSimpleName, enable = false) }
        return listOf(enableFirst) + disableOthers
    }
}
