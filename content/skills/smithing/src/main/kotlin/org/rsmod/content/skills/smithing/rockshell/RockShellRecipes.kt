package org.rsmod.content.skills.smithing.rockshell

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.table.smithing.SmithingRockShellArmourRow
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory

internal const val ROCK_SHELL_SMITHING_LEVEL = 60

internal val ROCK_SHELL_PIECES =
    listOf(
        "obj.dagganoth_melee_head_part",
        "obj.dagganoth_melee_body_part",
        "obj.dagganoth_melee_leg_part",
    )

internal class RockShellRecipe(
    val choice: String,
    val ingredients: List<Int>,
    val product: Int,
    val madeName: String,
)

internal object RockShellRecipes {
    fun forChoice(choice: String): RockShellRecipe? {
        val rows = SmithingRockShellArmourRow.all().filter { it.choice == choice }
        val first = rows.firstOrNull() ?: return null
        return RockShellRecipe(
            choice = choice,
            ingredients = rows.map { it.ingredient.id },
            product = first.product.id,
            madeName = first.made,
        )
    }
}

internal object RockShellRules {
    fun refusal(smithingLevel: Int, hasHammer: Boolean): String? =
        when {
            smithingLevel < ROCK_SHELL_SMITHING_LEVEL ->
                "You need level $ROCK_SHELL_SMITHING_LEVEL smithing to do this."
            !hasHammer -> "You need a hammer to handle this material."
            else -> null
        }
}

internal object RockShellCrafting {
    fun missing(recipe: RockShellRecipe, inv: Inventory): List<String> =
        recipe.ingredients
            .groupingBy { it }
            .eachCount()
            .filter { (obj, count) -> inv.count(internalName(obj)) < count }
            .keys
            .map(::displayName)

    fun craft(player: Player, recipe: RockShellRecipe): Boolean {
        if (missing(recipe, player.inv).isNotEmpty()) {
            return false
        }
        for ((obj, count) in recipe.ingredients.groupingBy { it }.eachCount()) {
            if (player.invDel(player.inv, obj, count).failure) {
                return false
            }
        }
        return player.invAdd(player.inv, recipe.product, 1).success
    }

    private fun internalName(obj: Int): String = RSCM.getReverseMapping(RSCMType.OBJ, obj)

    private fun displayName(obj: Int): String =
        ServerCacheManager.getItem(obj)?.name ?: internalName(obj)
}
