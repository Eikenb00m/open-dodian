package org.rsmod.content.areas.city.yanille.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class YanilleAubury @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(AUBURY) { startDialogue(it.npc) { auburyDialogue() } }
        onOpNpc3(AUBURY) { player.openMagicStore() }
        onOpNpc4(AUBURY) { teleportToEdgeville(it.npc) }
    }

    private suspend fun Dialogue.auburyDialogue() {
        chatNpc(quiz, "Do you want to buy some runes?")
        if (choice2("Yes please!", true, "No thank you, then.", false)) {
            player.openMagicStore()
        } else {
            chatPlayer(bored, "Oh, it's a rune shop. No thank you, then.")
            chatNpc(sad, "Well, if you find someone who does want runes, send them my way.")
        }
    }

    private suspend fun ProtectedAccess.teleportToEdgeville(npc: Npc) {
        val dest = mapFindSquareNone(EDGEVILLE, 0, LANDING_RADIUS) ?: EDGEVILLE
        npc.say("Seventior Disthine Molenko!")
        npc.spotanim("spotanim.curse_casting", height = 92)
        player.soundSynth("synth.curse_cast_and_fire")
        delay(1)
        npc.facePlayer(player)
        delay(1)
        npc.resetFaceEntity()
        spotanim("spotanim.curse_impact", delay = 15, height = 124)
        player.soundSynth("synth.curse_hit", delay = 15)
        delay(1)
        telejump(dest)
        mes("Welcome to Edgeville!")
    }

    private fun Player.openMagicStore() {
        shops.open(
            player = this,
            title = "Aubury's Magic Store",
            shopInv = "inv.dodian_aubury_magic_store",
            buyPercentage = BUY_PERCENTAGE,
            sellPercentage = SELL_PERCENTAGE,
            changePercentage = CHANGE_PERCENTAGE,
        )
    }

    private companion object {
        const val AUBURY = "npc.yanille_aubury"
        val EDGEVILLE = CoordGrid(3086, 3488)
        const val LANDING_RADIUS = 2
        const val SELL_PERCENTAGE = 100.0
        const val BUY_PERCENTAGE = 60.0
        const val CHANGE_PERCENTAGE = 3.0
    }
}
