package org.rsmod.content.other.staffcommands

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dtx.core.ArgMap
import dtx.core.RollResult
import dtx.core.flatten
import dtx.core.with
import jakarta.inject.Inject
import org.rsmod.annotations.InternalApi
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.droptable.DropTableRegistry
import org.rsmod.api.droptable.KillRollContext
import org.rsmod.api.player.stat.PlayerSkillXP
import org.rsmod.api.player.stat.XpSource
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.player.stat.statSub
import org.rsmod.api.player.ui.PlayerInterfaceUpdates
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.stat.PlayerSkillXPTable
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DevCommands
@Inject
constructor(
    private val players: PlayerList,
    private val dropTables: DropTableRegistry,
    private val areaChecker: AreaChecker,
) : PluginScript() {
    override fun ScriptContext.startup() {
        staffCommand(
            "remitem",
            null,
            "Remove items from a player: ::remitem <item> <amount> <player>",
            "Use as ::remitem item amount player (ex: ::remitem abyssal_whip 1 bob)",
            2,
        ) {
            removeItem()
        }
        staffCommand(
            "remskill",
            null,
            "Remove xp from a player: ::remskill <skill> <xp> <player>",
            "Use as ::remskill skill xp player (ex: ::remskill attack 5000 bob)",
            2,
        ) {
            removeSkill()
        }
        staffCommand(
            "setxp",
            null,
            "Add raw xp to one of your stats: ::setxp <skill> <xp>",
            "Use as ::setxp skill xp (ex: ::setxp slayer 5000)",
        ) {
            addXp()
        }
        staffCommand(
            "findnpc",
            null,
            "Search npcs by name: ::findnpc <text>",
            "Use as ::findnpc text (ex: ::findnpc goblin)",
        ) {
            findNpc()
        }
        staffCommand(
            "droptable",
            null,
            "Roll an npc's drop table: ::droptable <npc> [rolls]",
            "Use as ::droptable npc [rolls] (ex: ::droptable goblin 1000)",
        ) {
            rollDropTable()
        }
    }

    private fun Cheat.removeItem() {
        val item = resolveItem(rawArgs[0])
        if (item == null) {
            reply("There is no obj mapped to: '${rawArgs[0]}'")
            return
        }
        val amount = rawArgs[1].toInt()
        if (amount <= 0) {
            reply("The amount must be above zero.")
            return
        }
        val target = players.findByName(rawArgs[2])
        if (target == null) {
            reply("Player ${rawArgs[2].asPlayerName()} is not online!")
            return
        }
        val fromInv = target.inv.takeObj(item.id, amount)
        val fromBank = target.invMap["inv.bank"]?.takeObj(item.id, amount - fromInv) ?: 0
        reply(
            "Removed ${fromInv + fromBank}/$amount ${item.name} from ${target.displayName} " +
                "(inventory $fromInv, bank $fromBank)."
        )
    }

    private fun org.rsmod.game.inv.Inventory.takeObj(objId: Int, amount: Int): Int =
        ItemRemoval.take(objs, objId, amount) { modifiedSlots.set(it) }

    @OptIn(InternalApi::class)
    private fun Cheat.removeSkill() {
        val stat = resolveStat(rawArgs[0])
        if (stat == null) {
            reply("Unknown skill: ${rawArgs[0]}")
            return
        }
        val xp = rawArgs[1].toInt()
        if (xp <= 0) {
            reply("The xp must be above zero.")
            return
        }
        val target = players.findByName(rawArgs[2])
        if (target == null) {
            reply("Player ${rawArgs[2].asPlayerName()} is not online!")
            return
        }
        val current = target.statMap.getXP(stat.internal)
        val removed = minOf(current, xp)
        val newXp = current - removed
        val level = maxOf(stat.minLevel, PlayerSkillXPTable.getLevelFromXP(newXp))
        target.statMap.setXP(stat.internal, newXp)
        target.statMap.setBaseLevel(stat.internal, level.toByte())
        target.statMap.setCurrentLevel(stat.internal, level.toByte())
        target.statSub(stat.internal, constant = 0, percent = 0)
        target.appearance.combatLevel = PlayerSkillXP.calculateCombatLevel(target)
        PlayerInterfaceUpdates.updateCombatLevel(target)
        reply("Removed $removed/$current xp from ${target.displayName}'s ${stat.name}.")
    }

    private fun Cheat.addXp() {
        val stat = resolveStat(rawArgs[0])
        if (stat == null) {
            reply("Unknown skill: ${rawArgs[0]}")
            return
        }
        val xp = rawArgs[1].toInt()
        if (xp <= 0) {
            reply("The xp must be above zero.")
            return
        }
        player.statAdvance(
            stat.internal,
            xp.toDouble(),
            rate = 1.0,
            globalRate = 1.0,
            source = XpSource.Manual,
        )
        reply("Added $xp xp to ${stat.name}.")
    }

    private fun Cheat.findNpc() {
        val query = rawArgs.joinToString(" ").replace('_', ' ').trim().lowercase()
        if (query.isEmpty()) {
            reply("Use as ::findnpc text")
            return
        }
        val matches =
            ServerCacheManager.getNpcs()
                .values
                .filter {
                    it.name.lowercase().contains(query) ||
                        it.internalName.lowercase().contains(query.replace(' ', '_'))
                }
                .sortedBy { it.id }
        if (matches.isEmpty()) {
            reply("No npc found matching '$query'.")
            return
        }
        reply("${matches.size} npc(s) found${if (matches.size > MAX_FOUND) ", showing $MAX_FOUND" else ""}:")
        for (npc in matches.take(MAX_FOUND)) {
            reply("${npc.id}: ${npc.internalName} (${npc.name})")
        }
    }

    private fun Cheat.rollDropTable() {
        val typeId = RSCM.getRSCMOrNull("npc.${rawArgs[0]}", RSCMType.NPC)
        val type = typeId?.let { ServerCacheManager.getNpc(it) }
        if (type == null) {
            reply("That npc does not exist: npc.${rawArgs[0]}")
            return
        }
        val npc = Npc(type, player.coords)
        val table = dropTables.forNpc(npc, areaChecker)
        if (table == null) {
            reply("${type.internalName} has no drop table.")
            return
        }
        val rolls = (rawArgs.getOrNull(1)?.toInt() ?: DEFAULT_ROLLS).coerceIn(1, MAX_ROLLS)
        val totals = linkedMapOf<String, Long>()
        var nothing = 0
        repeat(rolls) {
            val result =
                table
                    .roll(
                        player,
                        ArgMap(
                            KillRollContext.npc with npc,
                            KillRollContext.areaChecker with areaChecker,
                        ),
                    )
                    .flatten()
            val drops =
                when (result) {
                    is RollResult.Nothing -> emptyList()
                    is RollResult.Single -> listOf(result.result)
                    is RollResult.ListOf -> result.results
                }
            if (drops.isEmpty()) nothing++
            for (drop in drops) {
                if (drop.isNothing) {
                    nothing++
                } else {
                    totals.merge(drop.obj, ((drop.count.first + drop.count.last) / 2).toLong(), Long::plus)
                }
            }
        }
        reply("${type.internalName}: $rolls roll(s), $nothing empty.")
        for ((obj, count) in totals.entries.sortedByDescending { it.value }.take(MAX_FOUND)) {
            reply("$obj x $count")
        }
    }

    private fun resolveItem(input: String): ItemServerType? {
        input.toIntOrNull()?.let { return ServerCacheManager.getItem(it) }
        RSCM.getRSCMOrNull("obj.$input", RSCMType.OBJ)?.let { return ServerCacheManager.getItem(it) }
        val name = input.replace('_', ' ')
        return ServerCacheManager.getItems()
            .values
            .filter { it.name.equals(name, ignoreCase = true) && !it.isCert && !it.isPlaceholder }
            .minByOrNull { it.id }
    }

    private class StatRef(val internal: String, val name: String, val minLevel: Int)

    private fun resolveStat(input: String): StatRef? {
        val id = RSCM.getRSCMOrNull("stat.${input.lowercase()}", RSCMType.STAT) ?: return null
        val type = ServerCacheManager.getStats(id) ?: return null
        return StatRef(RSCM.getReverseMapping(RSCMType.STAT, id), input.lowercase(), type.minLevel)
    }

    private companion object {
        const val MAX_FOUND = 30
        const val DEFAULT_ROLLS = 1000
        const val MAX_ROLLS = 100_000
    }
}
