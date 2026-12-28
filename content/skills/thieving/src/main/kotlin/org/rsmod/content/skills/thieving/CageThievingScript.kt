package org.rsmod.content.skills.thieving

import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/** Dodian's cages: the pillory cages, unlocked for coins from level 1. */
class CageThievingScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.pillory_railing") { unlockCage(it.loc) }
    }

    private suspend fun ProtectedAccess.unlockCage(loc: BoundLocInfo) {
        if (player.isFrozen) return
        arriveDelay()
        faceLoc(loc)
        if (stat("stat.thieving") < CAGE_LEVEL) {
            mes("You need to be level $CAGE_LEVEL to steal from this cage.")
            return
        }
        if (inv.isFull() && inv.count("obj.coins") == 0) {
            mes(NO_SPACE)
            return
        }
        mes("You attempt to steal from the cage...", ChatType.Spam)
        anim("seq.human_pickpocket")
        delay(1)
        val count = random.of(MIN_COINS, MAX_COINS)
        if (invAdd(inv, "obj.coins", count).failure) {
            mes(NO_SPACE)
            return
        }
        mes("You steal $count coins.", ChatType.Spam)
        statAdvance("stat.thieving", CAGE_XP)
    }

    private companion object {
        const val CAGE_LEVEL = 1
        const val CAGE_XP = 15.0
        const val MIN_COINS = 20
        const val MAX_COINS = 50
        const val NO_SPACE = "You don't have enough inventory space."
    }
}
