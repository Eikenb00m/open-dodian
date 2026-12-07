package org.rsmod.content.areas.city.seers.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc2
import org.rsmod.api.shops.Shops
import org.rsmod.content.skills.crafting.interfaces.openTanner
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SeersFishingStore @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(TANNER) { openTanner() }
        onOpNpc2(TANNER) { openFishingStore() }
    }

    private fun ProtectedAccess.openFishingStore() {
        shops.open(
            player = player,
            title = "Fishing Store",
            shopInv = "inv.dodian_fishing_store",
            buyPercentage = BUY_PERCENTAGE,
            sellPercentage = SELL_PERCENTAGE,
            changePercentage = CHANGE_PERCENTAGE,
        )
    }

    private companion object {
        const val TANNER = "npc.seers_tanner"
        const val SELL_PERCENTAGE = 100.0
        const val BUY_PERCENTAGE = 60.0
        const val CHANGE_PERCENTAGE = 3.0
    }
}
