package org.rsmod.content.other.dodiankeys

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.craftingLvl
import org.rsmod.api.script.onOpHeldU
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class ShinyKeyScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (target in ShinyKeys.targets) {
            onOpHeldU(DodianKeys.SHINY, target) { useShinyKey(target) }
        }
        onOpHeldU(DodianKeys.CYAN_CRYSTAL, DodianKeys.GREY_CRYSTAL) { joinCrystals() }
    }

    private fun ProtectedAccess.useShinyKey(target: String) {
        when (val outcome = ShinyKeys.use(player, target)) {
            is ShinyKeyOutcome.Turned -> {
                val shiny = KeyedNpcs.objName(DodianKeys.SHINY)
                val into = KeyedNpcs.objName(outcome.into)
                mes("Your key shine bright and turned your $shiny into a $into")
            }
            is ShinyKeyOutcome.AlreadyHeld -> {
                val name = KeyedNpcs.objName(outcome.key)
                val place = if (outcome.inInventory) "my inventory!" else "my bank!"
                mes("I already have a $name in $place")
            }
            ShinyKeyOutcome.HoldsBothCrystals ->
                mes("You already have the crystals, perhaps you should combine them?")
            ShinyKeyOutcome.NoShinyKey,
            ShinyKeyOutcome.Unrelated -> Unit
        }
    }

    private fun ProtectedAccess.joinCrystals() {
        if (player.craftingLvl < CRYSTAL_KEY_CRAFTING) {
            mes("You need $CRYSTAL_KEY_CRAFTING crafting to make the crystal key")
            return
        }
        if (ShinyKeys.combineCrystals(player)) {
            mes("You have crafted the crystal key!  I wonder what it's for?")
        }
    }

    private companion object {
        const val CRYSTAL_KEY_CRAFTING = 60
    }
}
