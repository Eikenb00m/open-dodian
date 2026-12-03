package org.rsmod.content.other.noveltyitems

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.game.entity.Player

internal data class HeldItem(val obj: String, val slot: Int)

internal sealed interface CombineOutcome {
    data object NotACombo : CombineOutcome

    data class Handled(val message: String?) : CombineOutcome
}

internal object NoveltyItems {
    val KNIVES: Set<String> = setOf("obj.knife", "obj.rd_knife")

    fun symbol(id: Int): String = RSCM.getReverseMapping(RSCMType.OBJ, id)

    /** Partyhat combinations first, then cape dyes; the first rule that recognises the pair wins. */
    fun use(player: Player, a: HeldItem, b: HeldItem): CombineOutcome {
        val partyhat = PartyhatCombos.combine(player, a, b)
        if (partyhat != CombineOutcome.NotACombo) return partyhat
        return CapeDyes.dye(player, a, b)
    }
}
