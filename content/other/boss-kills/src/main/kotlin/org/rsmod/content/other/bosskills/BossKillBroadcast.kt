package org.rsmod.content.other.bosskills

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.enums.DodianEnums.dodian_bosses
import org.rsmod.api.enums.DodianEnums.dodian_miniboss_areas
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.output.mes
import org.rsmod.api.table.HiscoresBossesInfoRow
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.plugin.module.PluginModule

public class BossKillsModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcDeathKillHook>(BossKillBroadcast::class.java)
        addSetBinding<NpcDeathKillHook>(MiniBossKillBroadcast::class.java)
    }
}

/**
 * Tells every player online when a boss dies. A boss is one of the Dodian bosses in
 * `enum.dodian_bosses`, or any npc whose kill count varp is one of the hiscores' boss kill counts.
 */
public class BossKillBroadcast @Inject constructor(private val players: PlayerList) :
    NpcDeathKillHook {
    private val bossVarps: Set<Int> by lazy {
        HiscoresBossesInfoRow.all().map { it.bossvarp }.toSet()
    }

    private val dodianBosses: Set<Int> by lazy {
        dodian_bosses.backing.keys.map { it.id }.toSet()
    }

    override fun onKill(context: NpcDeathKillContext) {
        if (!context.isBoss()) return
        val hero = context.hero
        val line =
            "${context.npc.visType.name} has been slain by ${hero.displayName} " +
                "(Combat ${hero.appearance.combatLevel})"
        for (player in players) {
            player.mes(line, ChatType.GameMessage)
        }
    }

    private fun NpcDeathKillContext.isBoss(): Boolean {
        if (npc.id in dodianBosses) return true
        val varp = npc.paramOrNull(BaseParams.killcount_varp) ?: return false
        return varp.id in bossVarps
    }
}

/**
 * Tells the players standing in a mini-boss area when one of its mini-bosses dies. The boss to area
 * mapping is `enum.dodian_miniboss_areas`.
 */
public class MiniBossKillBroadcast
@Inject
constructor(private val players: PlayerList, private val areas: AreaChecker) : NpcDeathKillHook {
    private val bossAreas: Map<Int, String> by lazy {
        dodian_miniboss_areas.backing.entries
            .mapNotNull { (npc, area) ->
                area?.let { npc.id to RSCM.getReverseMapping(RSCMType.AREA, it.id) }
            }
            .toMap()
    }

    override fun onKill(context: NpcDeathKillContext) {
        val area = bossAreas[context.npc.id] ?: return
        val hero = context.hero
        val line =
            MiniBossKills.areaKillLine(context.npc.visType.name, hero.displayName, hero.appearance.combatLevel)
        for (player in recipients(players, area)) {
            player.mes(line, ChatType.GameMessage)
        }
    }

    private fun recipients(online: Iterable<Player>, area: String): List<Player> =
        MiniBossKills.recipients(online) { areas.inArea(area, it.coords) }
}

public object MiniBossKills {
    public fun <T> recipients(online: Iterable<T>, inArea: (T) -> Boolean): List<T> =
        online.filter(inArea)

    public fun areaKillLine(boss: String, hero: String, combatLevel: Int): String =
        "<col=FFFF00>[Area]<col=000000> <col=006400>$boss has been slain by $hero " +
            "(level-$combatLevel)"
}
