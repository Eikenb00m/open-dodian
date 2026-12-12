package org.rsmod.content.other.staffcommands

import dev.or2.central.account.Rights
import org.rsmod.api.cheat.CheatHandlerBuilder
import org.rsmod.api.player.output.mes
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.plugin.scripts.ScriptContext

/** Names typed in commands use underscores for spaces, so `::kick big_bob` finds `Big Bob`. */
internal fun String.asPlayerName(): String = replace('_', ' ').trim()

internal fun PlayerList.findByName(name: String): Player? {
    val wanted = name.asPlayerName()
    return firstOrNull { it.displayName.equals(wanted, ignoreCase = true) }
}

/** Dev outranks everyone; otherwise staff only act on players of a strictly lower rank. */
internal fun Player.outranks(other: Player): Boolean =
    dev || (!other.dev && modLevel.isHigherThan(other.modLevel))

internal fun ScriptContext.staffCommand(
    command: String,
    rights: Rights?,
    desc: String,
    usage: String,
    targetArg: Int? = null,
    cheat: Cheat.() -> Unit,
) {
    onCommand(command) {
        configureStaff(rights, desc, usage, targetArg)
        cheat(cheat)
    }
}

private fun CheatHandlerBuilder.configureStaff(
    rights: Rights?,
    desc: String,
    usage: String,
    targetArg: Int?,
) {
    if (rights == null) {
        requiresDev = true
    } else {
        requiredRights = rights
    }
    this.desc = desc
    this.invalidArgs = usage
    this.targetArg = targetArg
}

internal fun Cheat.reply(text: String) = player.mes(text)
