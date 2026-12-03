package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.enums.DodianSkillcapeEnums
import org.rsmod.api.player.stat.statBase
import org.rsmod.game.entity.Player

internal object SkillcapeRequirements {
    private val skillcapeIds: Set<Int> by lazy {
        DodianSkillcapeEnums.dodian_skillcape_hoods.backing.keys.mapTo(mutableSetOf()) { it.id }
    }

    private val hoodIds: Set<Int> by lazy {
        DodianSkillcapeEnums.dodian_skillcape_hoods.backing.values.mapNotNullTo(mutableSetOf()) { it?.id }
    }

    private val trimmedXp: Map<Int, Int> by lazy {
        DodianSkillcapeEnums.dodian_skillcape_trimmed_xp.backing
            .mapNotNull { (obj, xp) -> xp?.let { obj.id to it } }
            .toMap()
    }

    private val maxPieceIds: Set<Int> by lazy {
        setOf(MAX_CAPE, MAX_HOOD).mapTo(mutableSetOf()) { it.asRSCM(RSCMType.OBJ) }
    }

    fun failure(player: Player, type: ItemServerType): String? {
        if (type.id in maxPieceIds) {
            return maxFailureMessage(player.totalLevel(), type.name)
        }
        val isHood = type.id in hoodIds
        if (!isHood && type.id !in skillcapeIds) {
            return null
        }
        val stat = type.paramOrNull(BaseParams.statreq1_skill) ?: return null
        val statName = RSCM.getReverseMapping(RSCMType.STAT, stat.id)
        return failureMessage(
            skill = stat.displayName.replaceFirstChar { it.uppercase() },
            isHood = isHood,
            level = player.statBase(statName),
            xp = player.statMap.getXP(statName),
            requiredLevel = type.paramOrNull(BaseParams.statreq1_level) ?: DEFAULT_LEVEL,
            requiredXp = trimmedXp[type.id],
        )
    }

    fun maxFailureMessage(totalLevel: Int, itemName: String): String? {
        if (totalLevel >= MAX_TOTAL_LEVEL) {
            return null
        }
        return "You need a total level of $MAX_TOTAL_LEVEL to equip the ${itemName.lowercase()}."
    }

    fun failureMessage(
        skill: String,
        isHood: Boolean,
        level: Int,
        xp: Int,
        requiredLevel: Int,
        requiredXp: Int?,
    ): String? {
        if (requiredXp != null && xp < requiredXp) {
            return "This cape requires ${requiredXp / XP_MILLION} million $skill experience to wear."
        }
        if (level < requiredLevel) {
            val piece = if (isHood) "hood" else "cape"
            return "This $piece requires level $requiredLevel $skill to wear."
        }
        return null
    }

    private const val DEFAULT_LEVEL = 99
    private const val XP_MILLION = 1_000_000
}
