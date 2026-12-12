package org.rsmod.content.drops

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dtx.core.ArgMap
import dtx.core.RollResult
import dtx.core.flatten
import dtx.core.with
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.config.constants
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.death.NpcDeathDropContext
import org.rsmod.api.death.NpcDeathDropHook
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.death.NpcDropReceiveHook
import org.rsmod.api.droptable.DropRollItem
import org.rsmod.api.droptable.DropTableRegistry
import org.rsmod.api.droptable.KillRollContext
import org.rsmod.api.droptable.rollCount
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.player.output.mes
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.repo.obj.ObjRepository.Companion.DEFAULT_REVEAL_DELAY
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.map.CoordGrid

@Singleton
public class NpcDropTableKillHook
@Inject
constructor(
    private val registry: DropTableRegistry,
    private val areaChecker: AreaChecker,
    private val objRepo: ObjRepository,
    private val random: GameRandom,
    private val deathDropHooks: Set<NpcDeathDropHook>,
    private val receiveHooks: Set<NpcDropReceiveHook>,
    private val players: PlayerList,
    private val marketPrices: MarketPrices,
) : NpcDeathKillHook {

    override fun onKill(context: NpcDeathKillContext) {
        val table = registry.forNpc(context.npc, areaChecker) ?: return
        if (deathDropHooks.any { it.suppressesDropTable(context) }) {
            return
        }

        val player = context.hero
        val duration = player.lootDropDuration ?: constants.lootdrop_duration
        val dropCoords = context.dropCoords

        val npc = context.npc
        when (
            val result =
                table
                    .roll(
                        player,
                        ArgMap(
                            KillRollContext.npc with npc,
                            KillRollContext.areaChecker with areaChecker,
                        ),
                    ).flatten()
        ) {
            is RollResult.Nothing -> Unit
            is RollResult.Single ->
                spawnDrop(
                    result.result,
                    dropCoords,
                    duration,
                    player,
                    npc,
                    context.lootTrackerEventId,
                )
            is RollResult.ListOf ->
                result.results.forEach { drop ->
                    spawnDrop(drop, dropCoords, duration, player, npc, context.lootTrackerEventId)
                }
        }
    }

    private fun spawnDrop(
        drop: DropRollItem,
        coords: CoordGrid,
        duration: Int,
        receiver: Player,
        npc: Npc,
        eventId: Int,
    ) {
        if (drop.isNothing) {
            return
        }
        if (!drop.condition(receiver)) {
            return
        }
        drop.killCondition?.let { killCondition ->
            if (!killCondition(receiver, npc, areaChecker)) {
                return
            }
        }
        val obj = drop.transformObj(receiver) ?: drop.obj
        val count = drop.rollCount(random)
        CollectionLog.grant(receiver, obj, count)
        notifyLoot(receiver, obj, count)
        if (
            !receiveHooks.any { it.tryReceive(receiver, obj, count) } &&
                !consumedByHook(obj, count, coords, duration, receiver)
        ) {
            val spawned = objRepo.add(obj, coords, duration, receiver, count, revealDelay(obj))
            ClientScripts.lootTrackerAddLoot(receiver, npc.id, eventId, spawned.type, spawned.count)
        }
        if (drop.broadcast) {
            announceRareDrop(receiver, npc, obj, count)
        }
        for (bonus in drop.bonusDrops) {
            spawnDrop(bonus, coords, duration, receiver, npc, eventId)
        }
    }

    private fun consumedByHook(
        obj: String,
        count: Int,
        coords: CoordGrid,
        duration: Int,
        receiver: Player,
    ): Boolean {
        if (count != 1) {
            return false
        }
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ)) ?: return false
        val context = NpcDeathDropContext(receiver, type, coords, duration, objRepo)
        return deathDropHooks.any { it.tryConsume(context) }
    }

    private fun notifyLoot(receiver: Player, obj: String, count: Int) {
        if (receiver.vars["varbit.option_lootnotification_on"] != 1) {
            return
        }
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ)) ?: return
        val item = if (count > 1) "$count x ${type.name}" else type.name
        if (!type.tradeable) {
            if (receiver.vars["varbit.option_lootnotification_untradeables"] == 1) {
                receiver.mes("<col=$RARE_DROP_COLOUR>Untradeable drop: $item</col>")
            }
            return
        }
        val value = (marketPrices[type] ?: type.cost).toLong() * count
        if (value >= receiver.vars["varbit.option_lootnotification_value"]) {
            receiver.mes("<col=$RARE_DROP_COLOUR>Valuable drop: $item (${"%,d".format(value)} coins)</col>")
        }
    }

    /** "Name has received 2 x Item from Boss (kill: 12)", the kill count only for npcs with one. */
    private fun announceRareDrop(receiver: Player, npc: Npc, obj: String, count: Int) {
        val name = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))?.name ?: return
        val item = if (count > 1) "$count x $name" else name
        val varp = npc.paramOrNull(BaseParams.killcount_varp)
        val kill = if (varp != null) " (kill: ${receiver.vars[varp]})" else ""
        val line =
            "<col=$RARE_DROP_COLOUR>${receiver.displayName} has received $item from " +
                "${npc.visType.name}$kill</col>"
        for (player in players) {
            player.mes(line)
        }
    }

    /** Untradeable drops stay visible only to the player they dropped for. */
    private fun revealDelay(obj: String): Int {
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))
        return if (type != null && !type.tradeable) Int.MAX_VALUE else DEFAULT_REVEAL_DELAY
    }

    private companion object {
        const val RARE_DROP_COLOUR = "ef1020"
    }
}
