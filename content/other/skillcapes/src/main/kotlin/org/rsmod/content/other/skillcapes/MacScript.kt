package org.rsmod.content.other.skillcapes

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpcU
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/** Mac in the Legends' Guild: sells the max cape or the skiller max cape to players who qualify for it. */
class MacScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(MAC) { startDialogue(it.npc) { talk(it.npc) } }
        onOpNpcU(MAC) { giveMaxHood(it.npc, it.objType) }
    }

    private suspend fun Dialogue.talk(npc: Npc) {
        val cape = offeredCape(player)
        if (cape == null) {
            chatNpc(neutral, "You are quite weak!")
            return
        }
        when (cape) {
            SkillCape.MAX -> {
                chatNpc(happy, "I see that you have trained up all your skills. I am utmost impressed!")
                chatNpc(
                    neutral,
                    "Would you like to purchase this cape on my back? It will cost you 13.37 million coins.",
                )
            }
            SkillCape.SKILLER -> {
                chatNpc(happy, "I see you have mastered every skill without ever lifting a weapon...")
                chatNpc(
                    neutral,
                    "Would you like to purchase a skiller max cape? It will cost you 13.37 million coins.",
                )
            }
        }
        if (!choice2("Yes", true, "No", false)) {
            chatPlayer(neutral, "No thanks.")
            return
        }
        when (val sale = access.buyCape(cape)) {
            CapeSale.Bought -> access.mes("Here you go. ${cape.label} just for you.")
            is CapeSale.NoSpace -> access.mes(noSpaceMessage(sale.slotsNeeded))
            is CapeSale.MissingCoins -> access.mes("You are missing ${"%,d".format(sale.missing)} coins!")
        }
    }

    private suspend fun ProtectedAccess.giveMaxHood(npc: Npc, obj: ItemServerType) {
        if (obj.id != MAX_CAPE.asRSCM(RSCMType.OBJ)) {
            mes("Nothing interesting happens.")
            return
        }
        val hood = checkNotNull(ServerCacheManager.getItem(MAX_HOOD.asRSCM(RSCMType.OBJ)))
        if (player.receiveHood(hood)) {
            startDialogue(npc) { chatNpc(happy, "Here, have a skillcape hood from me.") }
        }
    }

    private fun offeredCape(player: Player): SkillCape? =
        when {
            player.hasMaxTotal() -> SkillCape.MAX
            player.qualifiesForSkillerCape() -> SkillCape.SKILLER
            else -> null
        }

    private fun noSpaceMessage(slots: Int) =
        if (slots == 1) "You need at least one free inventory slot." else "You need at least two free inventory slots."

    private companion object {
        const val MAC = "npc.mac"
    }
}
