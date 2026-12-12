package org.rsmod.content.other.staffcommands

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CommandListScript
@Inject
constructor(
    private val commands: CheatCommandMap,
    private val protectedAccess: ProtectedAccessLauncher,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onCommand("commands") {
            desc = "List the commands you may use"
            cheat {
                val lines =
                    commands.commands
                        .filter { (_, handler) -> handler.canUse(player) }
                        .toSortedMap()
                        .map { (name, handler) -> "::$name - ${handler.desc.orEmpty()}" }
                if (lines.isEmpty()) {
                    player.mes("There are no commands available to you.")
                    return@cheat
                }
                protectedAccess.launch(player) {
                    ifOpenMainModal(LONG_SCROLL)
                    player.runClientScript(
                        SCROLL_SETUP.asRSCM(RSCMType.CLIENTSCRIPT),
                        "Commands: ${lines.size}",
                        lines.joinToString("<br>"),
                    )
                }
            }
        }
    }

    private companion object {
        const val SCROLL_SETUP = "clientscript.[clientscript,longscroll_setup]"
        const val LONG_SCROLL = "interface.longscroll"
    }
}
