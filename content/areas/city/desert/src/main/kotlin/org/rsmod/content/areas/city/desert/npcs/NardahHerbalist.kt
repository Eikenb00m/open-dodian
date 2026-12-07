package org.rsmod.content.areas.city.desert.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc2
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class NardahHerbalist @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(HERBALIST) { startDialogue(it.npc) { herbalistDialogue() } }
        onOpNpc2(HERBALIST) { player.openHerbloreStore() }
    }

    private suspend fun Dialogue.herbalistDialogue() {
        chatNpc(happy, "Hello adventurer. What can I help you with today?")
        if (choice2("Visit the store.", true, "Nothing, thanks.", false)) {
            player.openHerbloreStore()
        } else {
            chatPlayer(neutral, "Nothing, thanks.")
        }
    }

    private fun Player.openHerbloreStore() {
        shops.open(
            player = this,
            title = "Herblore Store",
            shopInv = "inv.dodian_herblore_store",
            buyPercentage = BUY_PERCENTAGE,
            sellPercentage = SELL_PERCENTAGE,
            changePercentage = CHANGE_PERCENTAGE,
        )
    }

    private companion object {
        const val HERBALIST = "npc.nardah_herbalist"
        const val SELL_PERCENTAGE = 100.0
        const val BUY_PERCENTAGE = 60.0
        const val CHANGE_PERCENTAGE = 3.0
    }
}
