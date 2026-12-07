package org.rsmod.content.other.noveltyitems

import org.rsmod.api.player.events.interact.HeldUEvents
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeldU
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class NoveltyItemsScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeld3(RUBBER_CHICKEN) { anim(CHICKEN_DANCE) }

        registerCombo(PartyhatCombos.CRACKER, PartyhatCombos.RAINBOW)
        for (knife in NoveltyItems.KNIVES) {
            registerCombo(knife, PartyhatCombos.RAINBOW)
            registerCombo(knife, PartyhatCombos.BLACK)
        }
        for ((dye, cape) in CapeDyes.pairs) {
            registerCombo(dye, cape)
        }
    }

    private fun ScriptContext.registerCombo(first: String, second: String) {
        onOpHeldU(first, second) { event -> combine(first, event, second) }
    }

    private fun ProtectedAccess.combine(first: String, event: HeldUEvents.Type, second: String) {
        val outcome =
            NoveltyItems.use(
                player,
                HeldItem(first, event.firstSlot),
                HeldItem(second, event.secondSlot),
            )
        if (outcome is CombineOutcome.Handled) {
            outcome.message?.let { mes(it) }
        }
    }

    private companion object {
        const val RUBBER_CHICKEN = "obj.rubber_chicken"
        const val CHICKEN_DANCE = "seq.human_chicken_dance"
    }
}
