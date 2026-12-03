package org.rsmod.content.other.charterboats

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.table.CharterDestinationsRow
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * Dodian's charter boats. The customs officer at each port sails players between Catherby and the
 * other ports: from Catherby to any port, from anywhere else back to Catherby. A port other than
 * Catherby is unlocked once by handing over a ship ticket.
 */
class CharterBoatScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(CUSTOMS_OFFICER) { startDialogue(it.npc) { greet() } }
        onOpNpc3(CUSTOMS_OFFICER) { startDialogue(it.npc) { chooseDestination() } }
    }

    private suspend fun Dialogue.greet() {
        chatNpc(happy, "Hello dear. Would you like to travel?")
        if (choice2("Yes", true, "No", false)) {
            chooseDestination()
        } else {
            chatPlayer(angry, "No thank you.")
        }
    }

    private suspend fun Dialogue.chooseDestination() {
        val ports = CharterDestinationsRow.all()
        val here = ports.minBy { it.coord.chebyshevDistance(player.coords) }
        val home = ports.first { it.unlockBit == HOME }
        val options = if (here == home) ports.filter { it != home } else listOf(home)
        val dest = choose(options) ?: return
        if (!unlocked(dest) && !unlock(dest)) return
        access.sail(dest)
    }

    private suspend fun Dialogue.choose(options: List<CharterDestinationsRow>): CharterDestinationsRow? =
        when (options.size) {
            1 -> if (choice2(options[0].name, options[0], "Never mind", null) != null) options[0] else null
            2 -> choice3(options[0].name, options[0], options[1].name, options[1], "Never mind", null)
            3 ->
                choice4(
                    options[0].name, options[0],
                    options[1].name, options[1],
                    options[2].name, options[2],
                    "Never mind", null,
                )
            else ->
                choice5(
                    options[0].name, options[0],
                    options[1].name, options[1],
                    options[2].name, options[2],
                    options[3].name, options[3],
                    "Never mind", null,
                )
        }

    private fun Dialogue.unlocked(dest: CharterDestinationsRow): Boolean =
        dest.unlockBit == HOME || (access.vars[UNLOCKS] shr dest.unlockBit) and 1 == 1

    private suspend fun Dialogue.unlock(dest: CharterDestinationsRow): Boolean {
        if (SHIP_TICKET !in access.inv) {
            player.mes("You need a ship ticket to unlock this travel!")
            return false
        }
        chatNpc(neutral, "You'll need a ship ticket to travel to ${dest.name}.")
        if (!choice2("Unlock it with my ship ticket.", true, "Not now.", false)) return false
        if (access.invDel(access.inv, SHIP_TICKET).failure) return false
        access.vars[UNLOCKS] = access.vars[UNLOCKS] or (1 shl dest.unlockBit)
        player.mes("You have now unlocked the travel!")
        return true
    }

    private suspend fun ProtectedAccess.sail(dest: CharterDestinationsRow) {
        ifClose()
        mes("You board the ship and sail to ${dest.name}.")
        delay(SAIL_TICKS)
        telejump(dest.coord)
    }

    private companion object {
        const val CUSTOMS_OFFICER = "npc.customs_officer"
        const val SHIP_TICKET = "obj.shiloshipticket"
        const val UNLOCKS = "varp.dodian_charter_unlocks"
        const val HOME = -1
        const val SAIL_TICKS = 3
    }
}
