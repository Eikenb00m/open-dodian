package org.rsmod.content.drops

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.output.mes
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList

/** Dodian's loot messages: a player's own loot notifications and the server-wide rare drops. */
public class LootAnnouncer
@Inject
constructor(private val players: PlayerList, private val marketPrices: MarketPrices) {
    public fun notifyLoot(receiver: Player, obj: String, count: Int) {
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
    public fun announceRareDrop(receiver: Player, npc: Npc, obj: String, count: Int) {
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

    private companion object {
        const val RARE_DROP_COLOUR = "ef1020"
    }
}
