package org.rsmod.content.skills.smithing.rockshell

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.script.onOpHeldU
import org.rsmod.content.skills.smithing.util.SmithingUtils.hasHammer
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class RockShellArmourScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (i in ROCK_SHELL_PIECES.indices) {
            for (j in i until ROCK_SHELL_PIECES.size) {
                onOpHeldU(ROCK_SHELL_PIECES[i], ROCK_SHELL_PIECES[j]) { chooseArmour() }
            }
        }
    }

    private suspend fun ProtectedAccess.chooseArmour() {
        val refusal = RockShellRules.refusal(statBase("stat.smithing"), hasHammer())
        if (refusal != null) {
            mes(refusal)
            return
        }

        val choice =
            choice5(
                "Head", "Head",
                "Body", "Body",
                "Legs", "Legs",
                "Boots", "Boots",
                "Gloves", "Gloves",
                title = "What would you like to make?",
            )
        craftArmour(choice)
    }

    private fun ProtectedAccess.craftArmour(choice: String) {
        val recipe = RockShellRecipes.forChoice(choice) ?: return
        val missing = RockShellCrafting.missing(recipe, inv)
        if (missing.isNotEmpty()) {
            mes("I need the following items: ${missing.joinToString()}.")
            return
        }
        if (RockShellCrafting.craft(player, recipe)) {
            mes("I just made ${recipe.madeName}.")
        }
    }
}
