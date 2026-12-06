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
const val SKILLER_CAPE = "obj.pride24_cape"
const val MAX_CAPE_PRICE = 13_370_000
private const val COINS = "obj.coins"
private const val MAX_LEVEL = 99
private const val SKILLER_HITPOINTS_LEVEL = 10
private const val LOCKED_LEVEL = 1

private val COMBAT_STATS =
    listOf(
        "stat.attack",
        "stat.strength",
        "stat.defence",
        "stat.hitpoints",
        "stat.ranged",
        "stat.prayer",
        "stat.magic",
    )

private val SKILLING_STATS =
    listOf(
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
        "stat.runecrafting",
    )

private val MAX_CAPE_STATS = COMBAT_STATS + SKILLING_STATS + "stat.slayer"

private val SKILLER_LOCKED_LEVELS: Map<String, Int> =
    COMBAT_STATS.associateWith { LOCKED_LEVEL } + ("stat.hitpoints" to SKILLER_HITPOINTS_LEVEL)

val MAX_TOTAL_LEVEL: Int = MAX_CAPE_STATS.size * MAX_LEVEL

fun Player.totalLevel(): Int = MAX_CAPE_STATS.sumOf { statBase(it) }

fun Player.hasMaxTotal(): Boolean = totalLevel() >= MAX_TOTAL_LEVEL

fun Player.qualifiesForSkillerCape(): Boolean {
    val skillingMaxed = SKILLING_STATS.all { statBase(it) >= MAX_LEVEL }
    val combatLocked = SKILLER_LOCKED_LEVELS.all { (stat, level) -> statBase(stat) == level }
    return skillingMaxed && combatLocked
}

enum class SkillCape(val label: String, val pieces: List<String>) {
    MAX("Max cape", listOf(MAX_CAPE, MAX_HOOD)),
    SKILLER("Skiller max cape", listOf(SKILLER_CAPE)),
}

sealed interface CapeSale {
    data object Bought : CapeSale

    data class NoSpace(val slotsNeeded: Int) : CapeSale

    data class MissingCoins(val missing: Int) : CapeSale
}

/**
 * The coin stack is removed inside the same transaction, so when the coins equal [MAX_CAPE_PRICE]
 * its slot is free for the first piece and only the remaining pieces need free space.
 */
fun ProtectedAccess.buyCape(cape: SkillCape): CapeSale {
    val coins = inv.count(COINS)
    val slotsNeeded = if (coins == MAX_CAPE_PRICE) cape.pieces.size - 1 else cape.pieces.size
    if (inv.freeSpace() < slotsNeeded) {
        return CapeSale.NoSpace(slotsNeeded)
    }
    if (coins < MAX_CAPE_PRICE) {
        return CapeSale.MissingCoins(MAX_CAPE_PRICE - coins)
    }
    val bought =
        player
            .invTransaction(inv) {
                val target = select(inv)
                delete(target, COINS.asRSCM(RSCMType.OBJ), MAX_CAPE_PRICE)
                for (piece in cape.pieces) {
                    add(target, piece.asRSCM(RSCMType.OBJ), count = 1)
                }
            }
            .success
    return if (bought) CapeSale.Bought else CapeSale.NoSpace(slotsNeeded)
}
