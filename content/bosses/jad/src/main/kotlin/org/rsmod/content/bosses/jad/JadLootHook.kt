package org.rsmod.content.bosses.jad

import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.content.drops.NpcDropTableKillHook
import org.rsmod.game.damage.DamageContributor
import org.rsmod.game.entity.PlayerList
import org.rsmod.plugin.module.PluginModule

class JadModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcDeathKillHook>(JadLootHook::class.java)
    }
}

class JadLootHook
@Inject
constructor(private val dropTables: NpcDropTableKillHook, private val players: PlayerList) :
    NpcDeathKillHook {
    override fun onKill(context: NpcDeathKillContext) {
        if (!context.npc.isType(JadFight.NPC)) return
        val hero = context.hero.uuid ?: return
        val damage =
            context.npc.damageContributions
                .entries()
                .filterIsInstance<DamageContributor.ByPlayer>()
                .map { it.uuid to it.damage }
        for (uuid in JadFight.extraRollRecipients(damage, hero)) {
            val player = players.firstOrNull { it.uuid == uuid } ?: continue
            dropTables.onKill(context.copy(hero = player))
        }
    }
}
