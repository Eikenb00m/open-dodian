package org.rsmod.content.events.randomevents

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.player.output.mes
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.game.entity.Player

@Singleton
class RandomEventRewards @Inject constructor(
    private val objRepo: ObjRepository,
    private val random: GameRandom,
) {
    fun table(name: String): List<Pair<ItemServerType, Int>> =
        enum<ItemServerType, Int>(name).backing.mapNotNull { (item, weight) ->
            weight?.let { item to it }
        }

    fun pick(name: String): ItemServerType = pick(table(name))

    fun pick(entries: List<Pair<ItemServerType, Int>>): ItemServerType {
        var roll = random.of(entries.sumOf { it.second })
        for ((item, weight) in entries) {
            roll -= weight
            if (roll < 0) return item
        }
        return entries.last().first
    }

    fun give(player: Player, item: ItemServerType, count: Int = 1) {
        give(player, symbol(item), count)
    }

    fun give(player: Player, obj: String, count: Int = 1) {
        player.invAddOrDrop(objRepo, obj, count, duration = FULL_INV_DROP_TICKS)
        val name = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))?.name ?: obj
        player.mes("Your reward is: <col=ff0000>$count</col> x <col=ff0000>$name</col>.")
    }

    fun symbol(item: ItemServerType): String = RSCM.getReverseMapping(RSCMType.OBJ, item.id)

    private companion object {
        const val FULL_INV_DROP_TICKS = 18_000
    }
}
