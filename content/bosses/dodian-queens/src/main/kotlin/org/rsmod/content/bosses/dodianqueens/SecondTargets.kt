package org.rsmod.content.bosses.dodianqueens

import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.spec.Condition
import org.rsmod.api.bosses.spec.TargetExpr
import org.rsmod.api.player.isValidTarget
import org.rsmod.game.damage.DamageContributor
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

class SecondTargets(private val deps: BossDeps) {
    fun of(npc: Npc, first: Player): Player? {
        val contenders =
            npc.damageContributions.entries().filterIsInstance<DamageContributor.ByPlayer>().mapNotNull {
                val player = deps.playerList.firstOrNull { p -> p.uuid == it.uuid }
                player?.let { p -> Contender(p, it.damage, eligible = inReach(npc, p)) }
            }
        return SecondTarget.pick(contenders, first)
    }

    val exists: Condition = Condition.Custom { npc, target -> target != null && of(npc, target) != null }

    val tile: TargetExpr.Single =
        TargetExpr.Custom { npc, target -> of(npc, target)?.coords ?: target.coords }

    val players: TargetExpr.Multi = TargetExpr.PlayersOn(tile)

    private fun inReach(npc: Npc, player: Player): Boolean =
        player.isValidTarget() &&
            player.coords.level == npc.coords.level &&
            player.coords.chebyshevDistance(npc.coords) <= npc.attackRange.coerceAtLeast(1)
}
