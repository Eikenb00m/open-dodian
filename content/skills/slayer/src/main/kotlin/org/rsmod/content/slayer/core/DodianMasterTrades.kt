package org.rsmod.content.slayer.core

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invDel
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.content.slayer.dialogue.SlayerMasters
import org.rsmod.game.entity.Player

object DodianMasterTrades {
    const val UPGRADE_COST = 2_000_000

    private const val COINS = "obj.coins"
    private const val TARGET_VARP = "varp.slayer_target"
    private const val VANNAKA_CANCEL_COST = 250_000
    private const val DURADEL_CANCEL_COST = 500_000
    private const val DEFAULT_CANCEL_COST = 100_000

    data class Upgrade(val from: String, val to: String, val label: String)

    private val UPGRADES =
        listOf(
            Upgrade("obj.slayer_helm", "obj.slayer_helm_i", "slayer helmet"),
            Upgrade("obj.harmless_black_mask", "obj.nzone_black_mask", "black mask"),
        )

    fun cancelCost(masterId: Int?): Int =
        when (masterId) {
            SlayerMasters.TASK_VANNAKA -> VANNAKA_CANCEL_COST
            SlayerMasters.TASK_DURADEL -> DURADEL_CANCEL_COST
            else -> DEFAULT_CANCEL_COST
        }

    fun cancelTask(player: Player, cost: Int): Boolean {
        if (player.vars[TARGET_VARP] == 0) {
            return false
        }
        if (!player.invDel(player.inv, COINS, count = cost).success) {
            return false
        }
        SlayerTaskManager.resetTask(player)
        return true
    }

    fun upgradable(player: Player): Upgrade? =
        UPGRADES.firstOrNull { player.inv.count(it.from) > 0 }

    fun upgrade(player: Player): Boolean {
        val upgrade = upgradable(player) ?: return false
        return player
            .invTransaction(player.inv) {
                val target = select(player.inv)
                delete(target, COINS.asRSCM(RSCMType.OBJ), UPGRADE_COST)
                delete(target, upgrade.from.asRSCM(RSCMType.OBJ), 1)
                add(target, upgrade.to.asRSCM(RSCMType.OBJ), 1)
            }
            .success
    }
}
