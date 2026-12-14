package org.rsmod.content.skills.magic.runepouch

import jakarta.inject.Inject
import org.rsmod.api.death.PlayerDeathStorageHook
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj

/**
 * "Always empty rune pouches on death": the pouch's runes go to the grave even when the pouch is
 * kept, and always on a PvP death.
 */
class RunePouchDeath @Inject constructor() : PlayerDeathStorageHook {
    private val Player.emptyRunePouchOnDeath by boolVarBit("varbit.emptyondeath_runepouch")

    override fun empty(player: Player, isPvpDeath: Boolean): List<InvObj> {
        if (RunePouch.pouches.none { it in player.inv }) {
            return emptyList()
        }
        if (!isPvpDeath && !player.emptyRunePouchOnDeath) {
            return emptyList()
        }
        val contents = mutableListOf<InvObj>()
        for (slot in 0 until MAX_SLOTS) {
            val (rune, amount) = RunePouch.slot(player, slot) ?: continue
            contents += InvObj(rune, amount)
            RunePouch.setSlot(player, slot, null, 0)
        }
        return contents
    }

    private companion object {
        const val MAX_SLOTS = 4
    }
}
