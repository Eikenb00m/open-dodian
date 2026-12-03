package org.rsmod.content.bosses.dodianqueens

import org.rsmod.api.combat.commons.CombatAttack
import org.rsmod.api.combat.commons.npc.NpcAttackStyleHook
import org.rsmod.game.entity.Npc

class QueenStyleHook : NpcAttackStyleHook {
    override fun denial(npc: Npc, attack: CombatAttack.PlayerAttack): String? {
        for ((name, only) in QueenStyle.ONLY_STYLE) {
            if (npc.isType(name)) return QueenStyle.denial(only, attack.style())
        }
        return null
    }

    private fun CombatAttack.PlayerAttack.style(): AttackStyle =
        when (this) {
            is CombatAttack.Melee -> AttackStyle.Melee
            is CombatAttack.Ranged -> AttackStyle.Ranged
            is CombatAttack.Magic -> AttackStyle.Magic
        }
}
