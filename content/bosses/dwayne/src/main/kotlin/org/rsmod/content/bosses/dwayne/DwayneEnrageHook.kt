package org.rsmod.content.bosses.dwayne

import org.rsmod.api.combat.commons.npc.NpcAttackOverride
import org.rsmod.api.combat.commons.npc.NpcAttackOverrideHook
import org.rsmod.api.npc.vars.intVarn
import org.rsmod.api.player.output.mes
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

private var Npc.enragedUntil: Int by intVarn(DwayneEnrage.ENRAGED_UNTIL_VARN)

class DwayneEnrageHook : NpcAttackOverrideHook {
    override fun override(npc: Npc, target: Player): NpcAttackOverride? {
        if (!npc.type.isType(DwayneEnrage.NPC)) return null
        val clock = npc.currentMapClock
        val baseAttack = npc.baseAttackLvl
        val update =
            DwayneEnrage.update(
                enragedUntil = npc.enragedUntil,
                clock = clock,
                hitpoints = npc.hitpoints,
                maxHitpoints = npc.baseHitpointsLvl,
                boosted = npc.attackLvl != baseAttack,
            )
        npc.enragedUntil = update.enragedUntil
        npc.attackLvl =
            if (update.enraged) DwayneEnrage.enragedAttack(baseAttack) else baseAttack
        if (update.enraged) {
            npc.actionDelay = clock + DwayneEnrage.ATTACK_RATE
        }
        when (update.event) {
            DwayneEnrage.Event.Enraged -> target.mes("Dwayne has become enraged!")
            DwayneEnrage.Event.Calmed -> target.mes("Dwayne has calmed down.")
            null -> Unit
        }
        return null
    }
}

fun resetDwayneEnrage(npc: Npc) {
    npc.enragedUntil = 0
    npc.attackLvl = npc.baseAttackLvl
}
