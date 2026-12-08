package org.rsmod.content.interfaces.settings.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.game.entity.Player

internal val SELECTED_CATEGORY = AttributeKey<Int>()

public object SettingsSearch {
    private const val OVERRIDE = "clientscript.[clientscript,script5968]"
    private const val SEARCH_ALL = -1

    private var Player.isSearching by intVarBit("varbit.floater_is_searching")
    private var Player.listenForKeyboard by intVarBit("varbit.floater_search_listen_for_keyboard")

    public fun open(access: ProtectedAccess, term: String) {
        val player = access.player
        player.attr.put(SELECTED_CATEGORY, SEARCH_ALL)
        player.isSearching = 1
        player.listenForKeyboard = 1
        player.runClientScript(OVERRIDE.asRSCM(RSCMType.CLIENTSCRIPT), term)
        // The interface's onload reads the search state, so it has to arrive before the open.
        access.ifOpenOverlay("interface.settings")
    }
}
