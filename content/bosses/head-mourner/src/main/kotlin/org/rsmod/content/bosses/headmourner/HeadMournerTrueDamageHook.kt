package org.rsmod.content.bosses.headmourner

import jakarta.inject.Inject
import org.rsmod.api.combat.commons.npc.NpcAttackOverride
import org.rsmod.api.combat.commons.npc.NpcAttackOverrideHook
import org.rsmod.api.random.GameRandom
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

class HeadMournerTrueDamageHook @Inject constructor(private val random: GameRandom) :
    NpcAttackOverrideHook {
    override fun override(npc: Npc, target: Player): NpcAttackOverride? {
        if (!npc.type.isType(HeadMournerTrueDamage.NPC)) return null
        if (!HeadMournerTrueDamage.triggers { random.of(it) }) return null
        npc.say(HeadMournerTrueDamage.SHOUT)
        val damage =
            HeadMournerTrueDamage.damage(HeadMournerTrueDamage.MAX_HIT) { random.of(0, it) }
        return NpcAttackOverride.Fixed(damage, penetration = FULL_PENETRATION)
    }

    private companion object {
        private const val FULL_PENETRATION = 100
    }
}
