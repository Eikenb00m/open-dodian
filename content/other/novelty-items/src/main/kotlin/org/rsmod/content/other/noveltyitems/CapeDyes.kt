package org.rsmod.content.other.noveltyitems

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.enums.NoveltyEnums.novelty_cape_dye
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.content.other.noveltyitems.NoveltyItems.symbol
import org.rsmod.game.entity.Player

internal object CapeDyes {
    /** The undyed cape, which every dye can colour; the coloured capes come from the cache. */
    const val UNDYED_CAPE = "obj.black_cape"

    private const val SAME_COLOUR = "There is no point in using the same color as the cape!"

    private val dyeToCape: Map<String, String> by lazy {
        novelty_cape_dye.filterValuesNotNull().backing.entries.associate { (dye, cape) ->
            symbol(dye.id) to symbol(cape.id)
        }
    }

    private val dyeableCapes: Set<String> by lazy { dyeToCape.values.toSet() + UNDYED_CAPE }

    val pairs: List<Pair<String, String>>
        get() = dyeToCape.keys.flatMap { dye -> dyeableCapes.map { cape -> dye to cape } }

    fun dye(player: Player, a: HeldItem, b: HeldItem): CombineOutcome {
        val (dye, cape) =
            when {
                a.obj in dyeToCape && b.obj in dyeableCapes -> a to b
                b.obj in dyeToCape && a.obj in dyeableCapes -> b to a
                else -> return CombineOutcome.NotACombo
            }
        val colouredCape = dyeToCape.getValue(dye.obj)
        if (cape.obj == colouredCape) {
            return CombineOutcome.Handled(SAME_COLOUR)
        }
        player.invTransaction(player.inv) {
            val inv = select(player.inv)
            delete(inv, dye.obj.asRSCM(RSCMType.OBJ), count = 1, slot = dye.slot)
            delete(inv, cape.obj.asRSCM(RSCMType.OBJ), count = 1, slot = cape.slot)
            add(inv, colouredCape.asRSCM(RSCMType.OBJ), count = 1, slot = cape.slot)
        }
        return CombineOutcome.Handled(null)
    }
}
