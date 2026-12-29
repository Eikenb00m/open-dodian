package org.rsmod.content.interfaces.journal.tab

import net.rsprot.protocol.game.outgoing.misc.player.RunClientScript
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.api.player.ui.PlayerInterfaceUpdates
import org.rsmod.api.testing.GameTestState

class SummaryCombatLevelTest {
    @Test
    fun GameTestState.`the character summary gets a new combat level once`() = runGameTest {
        PlayerInterfaceUpdates.updateCombatLevel(player)
        client.clearOutgoing()

        player.appearance.combatLevel = 51
        PlayerInterfaceUpdates.updateCombatLevel(player)
        PlayerInterfaceUpdates.updateCombatLevel(player)

        val sent = client.filterIsInstance<RunClientScript>().filter { it.id == SUMMARY_SCRIPT }
        assertEquals(listOf(51), sent.map { it.values.last() })
    }

    private companion object {
        const val SUMMARY_SCRIPT = 3954
    }
}
