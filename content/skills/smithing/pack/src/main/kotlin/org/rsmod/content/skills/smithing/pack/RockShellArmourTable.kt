package org.rsmod.content.skills.smithing.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

/**
 * One row per ingredient of a rock-shell armour recipe. Every row sharing a [CHOICE] is part of the
 * same recipe, so a duplicated ingredient is listed twice.
 */
object RockShellArmourTable {
    const val CHOICE = 0
    const val INGREDIENT = 1
    const val PRODUCT = 2
    const val MADE = 3

    fun recipes() =
        dbTable("dbtable.smithing_rock_shell_armour", serverOnly = true) {
            column("choice", CHOICE, VarType.STRING)
            column("ingredient", INGREDIENT, VarType.OBJ)
            column("product", PRODUCT, VarType.OBJ)
            column("made", MADE, VarType.STRING)

            fun part(
                row: String,
                choice: String,
                ingredient: String,
                product: String,
                made: String,
            ) {
                row(row) {
                    column(CHOICE, choice)
                    columnRSCM(INGREDIENT, ingredient)
                    columnRSCM(PRODUCT, product)
                    column(MADE, made)
                }
            }

            val leg = "obj.dagganoth_melee_leg_part"
            val body = "obj.dagganoth_melee_body_part"
            val head = "obj.dagganoth_melee_head_part"

            part(
                "dbrow.smithing_rock_shell_head_1",
                "Head",
                leg,
                "obj.dagganoth_melee_helm",
                "Rock-shell head",
            )
            part(
                "dbrow.smithing_rock_shell_head_2",
                "Head",
                body,
                "obj.dagganoth_melee_helm",
                "Rock-shell head",
            )
            part(
                "dbrow.smithing_rock_shell_body_1",
                "Body",
                head,
                "obj.dagganoth_melee_body",
                "Rock-shell body",
            )
            part(
                "dbrow.smithing_rock_shell_body_2",
                "Body",
                body,
                "obj.dagganoth_melee_body",
                "Rock-shell body",
            )
            part(
                "dbrow.smithing_rock_shell_body_3",
                "Body",
                leg,
                "obj.dagganoth_melee_body",
                "Rock-shell body",
            )
            part(
                "dbrow.smithing_rock_shell_legs_1",
                "Legs",
                body,
                "obj.dagganoth_melee_legs",
                "Rock-shell legs",
            )
            part(
                "dbrow.smithing_rock_shell_legs_2",
                "Legs",
                head,
                "obj.dagganoth_melee_legs",
                "Rock-shell legs",
            )
            part(
                "dbrow.smithing_rock_shell_boots_1",
                "Boots",
                leg,
                "obj.dagganoth_melee_feet",
                "Rock-shell boots",
            )
            part(
                "dbrow.smithing_rock_shell_boots_2",
                "Boots",
                body,
                "obj.dagganoth_melee_feet",
                "Rock-shell boots",
            )
            part(
                "dbrow.smithing_rock_shell_gloves_1",
                "Gloves",
                leg,
                "obj.dagganoth_melee_gloves",
                "Rock-shell gloves",
            )
            part(
                "dbrow.smithing_rock_shell_gloves_2",
                "Gloves",
                leg,
                "obj.dagganoth_melee_gloves",
                "Rock-shell gloves",
            )
        }
}
