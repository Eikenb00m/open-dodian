package org.rsmod.content.other.dodiankeys

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.game.entity.Player

sealed interface ShinyKeyOutcome {
    data class Turned(val into: String) : ShinyKeyOutcome

    data class AlreadyHeld(val key: String, val inInventory: Boolean) : ShinyKeyOutcome

    data object HoldsBothCrystals : ShinyKeyOutcome

    data object NoShinyKey : ShinyKeyOutcome

    data object Unrelated : ShinyKeyOutcome
}

object ShinyKeys {
    private val upgrades = mapOf(DodianKeys.RED to DodianKeys.ORANGE, DodianKeys.ORANGE to DodianKeys.YELLOW)
    private val crystalPartner =
        mapOf(
            DodianKeys.CYAN_CRYSTAL to DodianKeys.GREY_CRYSTAL,
            DodianKeys.GREY_CRYSTAL to DodianKeys.CYAN_CRYSTAL,
        )

    val targets: Set<String> = upgrades.keys + crystalPartner.keys

    fun use(player: Player, target: String): ShinyKeyOutcome {
        val upgrade = upgrades[target]
        if (upgrade != null) {
            if (DodianKeys.holds(player, upgrade)) return alreadyHeld(player, upgrade)
            return turn(player, upgrade)
        }
        val partner = crystalPartner[target] ?: return ShinyKeyOutcome.Unrelated
        if (DodianKeys.holds(player, DodianKeys.CRYSTAL)) return alreadyHeld(player, DodianKeys.CRYSTAL)
        val ownsBoth =
            DodianKeys.holds(player, DodianKeys.CYAN_CRYSTAL) && DodianKeys.holds(player, DodianKeys.GREY_CRYSTAL)
        if (ownsBoth) return ShinyKeyOutcome.HoldsBothCrystals
        return turn(player, partner)
    }

    private fun alreadyHeld(player: Player, key: String) =
        ShinyKeyOutcome.AlreadyHeld(key, DodianKeys.holdsInInventory(player, key))

    private fun turn(player: Player, into: String): ShinyKeyOutcome {
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                delete(inv, DodianKeys.SHINY.asRSCM(RSCMType.OBJ), count = 1)
                add(inv, into.asRSCM(RSCMType.OBJ), count = 1)
            }
        return if (result.success) ShinyKeyOutcome.Turned(into) else ShinyKeyOutcome.NoShinyKey
    }

    fun combineCrystals(player: Player): Boolean {
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                delete(inv, DodianKeys.CYAN_CRYSTAL.asRSCM(RSCMType.OBJ), count = 1)
                delete(inv, DodianKeys.GREY_CRYSTAL.asRSCM(RSCMType.OBJ), count = 1)
                add(inv, DodianKeys.CRYSTAL.asRSCM(RSCMType.OBJ), count = 1)
            }
        return result.success
    }

    private val shinyIngredients =
        listOf(DodianKeys.RED, DodianKeys.ORANGE, DodianKeys.YELLOW, DodianKeys.CRYSTAL)

    val craftTargets: Set<String> = shinyIngredients.toSet()

    fun craftShiny(player: Player): Boolean {
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                for (key in shinyIngredients) {
                    delete(inv, key.asRSCM(RSCMType.OBJ), count = 1)
                }
                add(inv, DodianKeys.SHINY.asRSCM(RSCMType.OBJ), count = 1)
            }
        return result.success
    }
}
