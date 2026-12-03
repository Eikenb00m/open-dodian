package org.rsmod.content.other.noveltyitems

import org.rsmod.api.enums.NoveltyEnums.novelty_toy_quotes
import org.rsmod.api.player.events.interact.HeldUEvents
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeldU
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class NoveltyItemsScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeld2(SPUNKY_TOY) { spunkyQuote() }
        onOpHeld2(RUBBER_CHICKEN) { anim(CHICKEN_DANCE) }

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

    private fun ProtectedAccess.spunkyQuote() {
        val quotes = novelty_toy_quotes
        mes(checkNotNull(quotes[random.of(maxExclusive = quotes.backing.size)]))
    }

    private companion object {
        const val SPUNKY_TOY = "obj.summer2015_mask"
        const val RUBBER_CHICKEN = "obj.rubber_chicken"
        const val CHICKEN_DANCE = "seq.human_chicken_dance"
    }
}
