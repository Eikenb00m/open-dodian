package org.rsmod.content.areas.city.varrock.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class VarrockGeneralStore @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(SHOPKEEPER) { startDialogue(it.npc) { shopDialogue() } }
        onOpNpc3(SHOPKEEPER) { player.openGeneralStore() }
    }

    private suspend fun Dialogue.shopDialogue() {
        chatNpc(happy, "Can I help you at all?")
        if (choice2("Yes please. What are you selling?", true, "No thanks.", false)) {
            player.openGeneralStore()
        } else {
            chatPlayer(neutral, "No thanks.")
        }
    }

    private fun Player.openGeneralStore() {
        shops.open(
            player = this,
            title = "General Store",
            shopInv = "inv.dodian_general_store",
            buyPercentage = BUY_PERCENTAGE,
            sellPercentage = SELL_PERCENTAGE,
            changePercentage = CHANGE_PERCENTAGE,
        )
    }

    private companion object {
        const val SHOPKEEPER = "npc.varrock_shopkeeper"
        const val SELL_PERCENTAGE = 100.0
        const val BUY_PERCENTAGE = 40.0
        const val CHANGE_PERCENTAGE = 3.0
    }
}
