package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.player.stat.statBase
import org.rsmod.game.entity.Player

class SkillcapeShopRules(private val trimmedXp: (ItemServerType) -> Int? = { null }) {
    fun buyFailure(player: Player, type: ItemServerType): String? {
        val stat = type.paramOrNull(BaseParams.statreq1_skill) ?: return null
        val statName = RSCM.getReverseMapping(RSCMType.STAT, stat.id)
        val requiredXp = trimmedXp(type)
        if (requiredXp != null && player.statMap.getXP(statName) < requiredXp) {
            return "You need ${requiredXp / XP_MILLION} million ${stat.displayName.replaceFirstChar { it.uppercase() }} experience " +
                "to buy this cape."
        }
        val requiredLevel = type.paramOrNull(BaseParams.statreq1_level) ?: return null
        if (player.statBase(statName) < requiredLevel) {
            return "You need level $requiredLevel ${stat.displayName.replaceFirstChar { it.uppercase() }} to buy this cape."
        }
        return null
    }

    private companion object {
        const val XP_MILLION = 1_000_000
    }
}
