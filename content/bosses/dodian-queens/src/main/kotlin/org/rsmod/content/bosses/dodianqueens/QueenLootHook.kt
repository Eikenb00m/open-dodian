package org.rsmod.content.bosses.dodianqueens

import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.player.output.mes
import org.rsmod.api.random.GameRandom
import org.rsmod.content.drops.NpcDropTableKillHook
import org.rsmod.game.damage.DamageContributor
import org.rsmod.game.entity.PlayerList

class QueenLootHook
@Inject
constructor(
    private val drops: NpcDropTableKillHook,
    private val players: PlayerList,
    private val random: GameRandom,
) : NpcDeathKillHook {
    override fun onKill(context: NpcDeathKillContext) {
        val npc = context.npc
        if (QueenStyle.ONLY_STYLE.keys.none { npc.isType(it) }) return
        val contenders =
            npc.damageContributions.entries().filterIsInstance<DamageContributor.ByPlayer>().mapNotNull {
                val player = it.resolve(players) ?: return@mapNotNull null
                Contender(player, it.damage, eligible = true)
            }
        val second = SecondTarget.pick(contenders, context.hero) ?: return
        val dealt = npc.damageContributions.damageBy(second)
        val roll = random.of(1, ROLL_STEPS) * 100.0 / ROLL_STEPS
        val outcome = QueenLoot.outcome(dealt, npc.baseHitpointsLvl.coerceAtLeast(1), roll)
        second.mes(QueenLoot.message(outcome))
        if (outcome == LootOutcome.Won) drops.onKill(context.copy(hero = second))
    }

    private companion object {
        const val ROLL_STEPS = 100_000
    }
}
