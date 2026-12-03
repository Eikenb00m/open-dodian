package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statBase
import org.rsmod.game.entity.Player

const val MAX_CAPE = "obj.skillcape_max"
const val MAX_HOOD = "obj.skillcape_max_hood"
const val MAX_CAPE_PRICE = 13_370_000
private const val COINS = "obj.coins"
private const val MAX_LEVEL = 99

private val MAX_STATS =
    listOf(
        "stat.attack",
        "stat.defence",
        "stat.strength",
        "stat.hitpoints",
        "stat.ranged",
        "stat.prayer",
        "stat.magic",
        "stat.cooking",
        "stat.woodcutting",
        "stat.fletching",
        "stat.fishing",
        "stat.firemaking",
        "stat.crafting",
        "stat.smithing",
        "stat.mining",
        "stat.herblore",
        "stat.agility",
        "stat.thieving",
        "stat.slayer",
        "stat.farming",
        "stat.runecrafting",
    )

val MAX_TOTAL_LEVEL: Int = MAX_STATS.size * MAX_LEVEL

fun Player.totalLevel(): Int = MAX_STATS.sumOf { statBase(it) }

fun Player.hasMaxTotal(): Boolean = totalLevel() >= MAX_TOTAL_LEVEL

sealed interface MaxCapeSale {
    data object Bought : MaxCapeSale

    data class NoSpace(val slotsNeeded: Int) : MaxCapeSale

    data class MissingCoins(val missing: Int) : MaxCapeSale
}

/** Exactly [MAX_CAPE_PRICE] coins leaves one slot free once the stack is gone, so one is enough. */
fun ProtectedAccess.buyMaxCape(): MaxCapeSale {
    val coins = inv.count(COINS)
    val slotsNeeded = if (coins == MAX_CAPE_PRICE) 1 else 2
    if (inv.freeSpace() < slotsNeeded) {
        return MaxCapeSale.NoSpace(slotsNeeded)
    }
    if (coins < MAX_CAPE_PRICE) {
        return MaxCapeSale.MissingCoins(MAX_CAPE_PRICE - coins)
    }
    val bought =
        player
            .invTransaction(inv) {
                val target = select(inv)
                delete(target, COINS.asRSCM(RSCMType.OBJ), MAX_CAPE_PRICE)
                add(target, MAX_CAPE.asRSCM(RSCMType.OBJ), count = 1)
                add(target, MAX_HOOD.asRSCM(RSCMType.OBJ), count = 1)
            }
            .success
    return if (bought) MaxCapeSale.Bought else MaxCapeSale.NoSpace(slotsNeeded)
}
