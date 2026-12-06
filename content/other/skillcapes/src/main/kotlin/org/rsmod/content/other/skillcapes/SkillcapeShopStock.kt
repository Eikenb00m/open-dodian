package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.player.stat.statBase
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

class SkillcapeShopStock(
    private val capes: List<ItemServerType>,
    private val trimmedOf: (ItemServerType) -> ItemServerType?,
    private val trimmedXp: (ItemServerType) -> Int?,
) {
    fun capesFor(player: Player): List<ItemServerType> =
        capes.mapNotNull { cape -> player.offeredVersion(cape) }

    fun restock(player: Player, inv: Inventory): Int {
        val offered = capesFor(player)
        for (slot in inv.indices) {
            inv[slot] = offered.getOrNull(slot)?.let { InvObj(it, 1) }
        }
        return offered.size
    }

    private fun Player.offeredVersion(cape: ItemServerType): ItemServerType? {
        val stat = cape.paramOrNull(BaseParams.statreq1_skill) ?: return null
        val level = cape.paramOrNull(BaseParams.statreq1_level) ?: return null
        val statName = RSCM.getReverseMapping(RSCMType.STAT, stat.id)
        if (statBase(statName) < level) {
            return null
        }
        val trimmed = trimmedOf(cape) ?: return cape
        val requiredXp = trimmedXp(trimmed) ?: return cape
        return if (statMap.getXP(statName) >= requiredXp) trimmed else cape
    }
}
