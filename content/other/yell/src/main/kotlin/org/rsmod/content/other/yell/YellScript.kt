package org.rsmod.content.other.yell

import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.staff.WorldToggles
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * `::yell <message>` sends a line to every player, with the sender's crown. Colour codes such as
 * `r:` or `g:` switch the colour of the text that follows them; muted players cannot yell.
 */
class YellScript @Inject constructor(private val players: PlayerList) : PluginScript() {
    override fun ScriptContext.startup() {
        onCommand("yell") {
            desc = "Send a message to every player online (colours: b: r: p: o: g: y: d:)"
            cheat { yell() }
        }
    }

    private fun Cheat.yell() {
        if (player.isMuted()) {
            player.mes("You are currently muted!")
            return
        }
        if (!WorldToggles.yell && !player.hasRights(Rights.MOD)) {
            player.mes("Yell chat is disabled!")
            return
        }
        val text = rawArgs.joinToString(" ").trim().take(MAX_LENGTH)
        if (text.isEmpty()) {
            player.mes("Use ::yell followed by your message.")
            return
        }
        val line =
            "[Yell] ${player.crown()}${player.displayName}: " +
                "<col=$COLOUR>${YellText.format(text)}</col>"
        for (receiver in players) {
            receiver.mes(line)
        }
    }

    /** The chat icon matching the crown shown in public chat; the client's icons start at 0. */
    private fun Player.crown(): String {
        val icon = modLevel.clientCode
        return if (icon > 0) "<img=${icon - 1}>" else ""
    }

    private companion object {
        const val COLOUR = "0000ff"
        const val MAX_LENGTH = 80
    }
}
