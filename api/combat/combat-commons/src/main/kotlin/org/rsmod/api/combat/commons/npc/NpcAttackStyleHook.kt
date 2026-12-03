package org.rsmod.api.combat.commons.npc

import org.rsmod.api.combat.commons.CombatAttack
import org.rsmod.game.entity.Npc

public fun interface NpcAttackStyleHook {
    /** The message to show when [attack] may not be used against [npc], or `null` to allow it. */
    public fun denial(npc: Npc, attack: CombatAttack.PlayerAttack): String?
}
