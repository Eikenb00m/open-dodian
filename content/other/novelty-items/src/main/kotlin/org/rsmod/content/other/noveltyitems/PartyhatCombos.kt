package org.rsmod.content.other.noveltyitems

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.enums.NoveltyEnums.novelty_partyhat_noted
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.content.other.noveltyitems.NoveltyItems.symbol
import org.rsmod.game.entity.Player

internal object PartyhatCombos {
    const val CRACKER = "obj.christmas_cracker"
    const val BLACK = "obj.black_partyhat"
    const val RAINBOW = "obj.rainbow_partyhat"

    private const val FREE_SLOTS_TO_TEAR = 5
    private const val MISSING_PARTS =
        "You need one of each partyhat to combine it into the rainbow partyhat!"
    private const val TEAR_RAINBOW =
        "You gentle used the knife on the paper hat and cut it into different color partyhats."
    private const val TEAR_BLACK =
        "You gentle used the knife on the paper hat and cut it into a cracker and a rainbow partyhat."
    private const val NO_SPACE_BLACK =
        "You need to have atleast one space to tear the black partyhat apart!"

    private val notedToPart: Map<String, String> by lazy {
        novelty_partyhat_noted.filterValuesNotNull().backing.entries.associate { (noted, part) ->
            symbol(noted.id) to symbol(part.id)
        }
    }

    fun combine(player: Player, a: HeldItem, b: HeldItem): CombineOutcome {
        val knife = a.obj in NoveltyItems.KNIVES || b.obj in NoveltyItems.KNIVES
        if (a.obj in notedToPart && b.obj in notedToPart) {
            return mixRainbow(player, a)
        }
        val rainbow = listOf(a, b).firstOrNull { it.obj == RAINBOW }
        val cracker = listOf(a, b).firstOrNull { it.obj == CRACKER }
        val black = listOf(a, b).firstOrNull { it.obj == BLACK }
        if (knife && rainbow != null) return tearRainbow(player, rainbow)
        if (cracker != null && rainbow != null) return crackerOnRainbow(player, cracker, rainbow)
        if (knife && black != null) return tearBlack(player, black)
        return CombineOutcome.NotACombo
    }

    private fun mixRainbow(player: Player, used: HeldItem): CombineOutcome {
        val parts = notedToPart.values.toList()
        if (parts.any { player.inv.physicalCount(it) == 0 }) {
            return CombineOutcome.Handled(MISSING_PARTS)
        }
        player.invTransaction(player.inv) {
            val inv = select(player.inv)
            for (part in parts) {
                delete(inv, part.asRSCM(RSCMType.OBJ), count = 1)
            }
            delete(inv, used.obj.asRSCM(RSCMType.OBJ), count = 1, slot = used.slot)
            add(inv, RAINBOW.asRSCM(RSCMType.OBJ), count = 1, slot = used.slot)
        }
        return CombineOutcome.Handled(null)
    }

    private fun tearRainbow(player: Player, rainbow: HeldItem): CombineOutcome {
        val slotsRemaining = FREE_SLOTS_TO_TEAR - player.inv.freeSpace()
        if (slotsRemaining > 0) {
            val count = if (slotsRemaining == 1) "one" else slotsRemaining.toString()
            val plural = if (slotsRemaining != 1) "s" else ""
            val message =
                "You need to have $count empty slot$plural to tear the rainbow partyhat apart."
            return CombineOutcome.Handled(message)
        }
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                delete(inv, RAINBOW.asRSCM(RSCMType.OBJ), count = 1, slot = rainbow.slot)
                for (part in notedToPart.values) {
                    add(inv, part.asRSCM(RSCMType.OBJ), count = 1)
                }
            }
        return CombineOutcome.Handled(TEAR_RAINBOW.takeIf { result.success })
    }

    private fun crackerOnRainbow(
        player: Player,
        cracker: HeldItem,
        rainbow: HeldItem,
    ): CombineOutcome {
        player.invTransaction(player.inv) {
            val inv = select(player.inv)
            delete(inv, CRACKER.asRSCM(RSCMType.OBJ), count = 1, slot = cracker.slot)
            delete(inv, RAINBOW.asRSCM(RSCMType.OBJ), count = 1, slot = rainbow.slot)
            add(inv, BLACK.asRSCM(RSCMType.OBJ), count = 1, slot = rainbow.slot)
        }
        return CombineOutcome.Handled(null)
    }

    private fun tearBlack(player: Player, black: HeldItem): CombineOutcome {
        if (player.inv.freeSpace() <= 0) {
            return CombineOutcome.Handled(NO_SPACE_BLACK)
        }
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                delete(inv, BLACK.asRSCM(RSCMType.OBJ), count = 1, slot = black.slot)
                add(inv, RAINBOW.asRSCM(RSCMType.OBJ), count = 1, slot = black.slot)
                add(inv, CRACKER.asRSCM(RSCMType.OBJ), count = 1)
            }
        return CombineOutcome.Handled(TEAR_BLACK.takeIf { result.success })
    }
}
