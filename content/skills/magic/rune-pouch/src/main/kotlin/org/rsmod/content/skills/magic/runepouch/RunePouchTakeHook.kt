package org.rsmod.content.skills.magic.runepouch

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.player.hook.PlayerObjTakeStoreHook
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.game.entity.Player

/**
 * "Rune-picking behaviour": runes picked up from the ground go into a carried rune pouch that
 * already holds that rune, as long as the whole stack fits under the pouch capacity.
 */
class RunePouchTakeHook @Inject constructor() : PlayerObjTakeStoreHook {
    private val Player.takeRunes by boolVarBit("varbit.take_runes_toggle")

    override fun canStore(player: Player, type: ItemServerType, count: Int): Boolean {
        if (!player.takeRunes || count <= 0) {
            return false
        }
        val rune = rune(type) ?: return false
        val stored =
            (0 until RunePouch.slotCount(player)).firstNotNullOfOrNull { slot ->
                RunePouch.slot(player, slot)?.takeIf { it.first == rune }?.second
            }
        return stored != null && stored.toLong() + count <= RunePouch.CAPACITY
    }

    override fun store(player: Player, type: ItemServerType, count: Int): Boolean {
        if (!canStore(player, type, count)) {
            return false
        }
        val rune = checkNotNull(rune(type))
        return RunePouch.add(player, rune, count) == count
    }

    private fun rune(type: ItemServerType): String? {
        val name = RSCM.getReverseMapping(RSCMType.OBJ, type.id)
        return name.takeIf { RunePouch.isRune(it) }
    }
}
