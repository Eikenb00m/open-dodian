package org.rsmod.content.other.staffcommands

import dev.openrune.ServerCacheManager
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import java.time.Duration
import java.time.ZoneOffset
import kotlin.reflect.KMutableProperty0
import org.rsmod.api.cheat.StaffAudit
import org.rsmod.api.player.output.mes
import org.rsmod.api.realm.Realm
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.util.PathingEntityCommon
import org.rsmod.game.inv.Inventory
import org.rsmod.game.map.collision.isZoneValid
import org.rsmod.game.staff.AccountRank
import org.rsmod.game.staff.WorldToggles
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import org.rsmod.routefinder.collision.CollisionFlagMap

class StaffCommands
@Inject
constructor(
    private val players: PlayerList,
    private val database: StaffDatabase,
    private val collision: CollisionFlagMap,
    private val realm: Realm,
) : PluginScript() {
    override fun ScriptContext.startup() {
        StaffAudit.sink = database::log
        chatAndKicks()
        teleports()
        punishments()
        inspection()
        worldToggles()
        rankCommand()
    }

    private fun ScriptContext.chatAndKicks() {
        staffCommand("mod", Rights.MOD, "Staff chat: ::mod <text>", "Use as ::mod text") {
            val text = rawArgs.joinToString(" ").trim()
            if (text.isEmpty()) {
                reply("Use as ::mod text")
                return@staffCommand
            }
            val line = "<col=FF0000>[STAFF] ${player.displayName}: ${text.replaceFirstChar(Char::titlecase)}"
            for (online in players) {
                if (online.hasRights(Rights.MOD)) {
                    online.mes(line)
                }
            }
        }
        staffCommand("kick", Rights.MOD, "Kick a player: ::kick <name>", "Use as ::kick name", 0) {
            val other = onlineTarget() ?: return@staffCommand
            if (!player.outranks(other)) {
                reply("You can't kick ${other.displayName}.")
                return@staffCommand
            }
            other.forceDisconnect = true
            reply("Player ${other.displayName} has been kicked!")
        }
        staffCommand(
            "tradelock",
            Rights.MOD,
            "Toggle the trade lock of a player: ::tradelock <name>",
            "Use as ::tradelock name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            other.tradeLocked = !other.tradeLocked
            reply(
                if (other.tradeLocked) {
                    "You have just tradelocked ${other.displayName}."
                } else {
                    "${other.displayName} can trade again."
                }
            )
        }
        staffCommand("staffzone", Rights.MOD, "Teleport to the staff zone", "Use as ::staffzone") {
            teleport(player, STAFF_ZONE)
            reply("Welcome to the staff zone!")
        }
    }

    private fun ScriptContext.teleports() {
        staffCommand(
            "teleto",
            Rights.ADMINISTRATOR,
            "Teleport to a player: ::teleto <name>",
            "Use as ::teleto name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            teleport(player, other.coords)
            reply("Teleto: You teleport to ${other.displayName}.")
        }
        staffCommand(
            "teletome",
            Rights.ADMINISTRATOR,
            "Teleport a player to you: ::teletome <name>",
            "Use as ::teletome name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            teleport(other, player.coords)
            reply("You teleported ${other.displayName} to you.")
        }
        staffCommand(
            "alltome",
            Rights.ADMINISTRATOR,
            "Teleport every online player to you",
            "Use as ::alltome",
        ) {
            val destination = player.coords
            for (other in players) {
                if (other === player) continue
                other.mes("<col=cc0000>A force moved you towards a location!")
                teleport(other, destination)
            }
            reply("You teleported all online to you!")
        }
        staffCommand(
            "invis",
            Rights.ADMINISTRATOR,
            "Toggle invisibility",
            "Use as ::invis",
        ) {
            val hidden = !player.appearance.softHidden
            player.appearance.softHidden = hidden
            reply("You turn invis to $hidden.")
        }
        staffCommand(
            "jail",
            Rights.MOD,
            "Send a player to jail: ::jail <name>",
            "Use as ::jail name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            if (!player.outranks(other)) {
                reply("You can't jail ${other.displayName}.")
                return@staffCommand
            }
            teleport(other, JAIL_COORD)
            other.mes("You have been jailed.")
            reply("You jailed ${other.displayName}.")
        }
        staffCommand(
            "unjail",
            Rights.MOD,
            "Release a player from jail: ::unjail <name>",
            "Use as ::unjail name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            teleport(other, realm.config.spawnCoord)
            other.mes("You have been released from jail.")
            reply("You released ${other.displayName}.")
        }
    }

    private fun ScriptContext.punishments() {
        staffCommand(
            "mute",
            Rights.MOD,
            "Mute a player: ::mute <name> [duration] (30m, 2h, 7d, perm)",
            "Use as ::mute name [duration] (ex: ::mute bob 2h)",
            0,
        ) {
            val name = rawArgs[0].asPlayerName()
            val duration = durationArg(DEFAULT_MUTE) ?: return@staffCommand
            val online = players.findByName(name)
            if (online != null && !player.outranks(online)) {
                reply("You can't mute ${online.displayName}.")
                return@staffCommand
            }
            val until = StaffDatabase.utcNow().plus(duration)
            database.setMute(name, until) { found ->
                when (found) {
                    true -> {
                        online?.let {
                            it.mutedUntilMillis = until.toInstant(ZoneOffset.UTC).toEpochMilli()
                            it.mes("You have been muted ${PunishmentDuration.describe(duration)}.")
                        }
                        reply("Muted $name ${PunishmentDuration.describe(duration)}.")
                    }
                    false -> reply("No player called $name exists.")
                    null -> reply("Database error, the mute was not applied.")
                }
            }
        }
        staffCommand(
            "unmute",
            Rights.MOD,
            "Unmute a player: ::unmute <name>",
            "Use as ::unmute name",
            0,
        ) {
            val name = rawArgs[0].asPlayerName()
            val online = players.findByName(name)
            database.setMute(name, null) { found ->
                when (found) {
                    true -> {
                        online?.let {
                            it.mutedUntilMillis = 0L
                            it.mes("You have been unmuted.")
                        }
                        reply("Unmuted $name.")
                    }
                    false -> reply("No player called $name exists.")
                    null -> reply("Database error, the unmute was not applied.")
                }
            }
        }
        staffCommand(
            "ban",
            Rights.ADMINISTRATOR,
            "Ban an account: ::ban <name> [duration] (30m, 2h, 7d, perm)",
            "Use as ::ban name [duration] (ex: ::ban bob 7d)",
            0,
        ) {
            val name = rawArgs[0].asPlayerName()
            val duration = durationArg(PunishmentDuration.PERMANENT) ?: return@staffCommand
            val online = players.findByName(name)
            if (online != null && !player.outranks(online)) {
                reply("You can't ban ${online.displayName}.")
                return@staffCommand
            }
            val until = StaffDatabase.utcNow().plus(duration)
            val permanent = PunishmentDuration.isPermanent(duration)
            database.setBan(name, until, permanent, player.displayName) { found ->
                when (found) {
                    true -> {
                        online?.forceDisconnect = true
                        reply("Banned $name ${PunishmentDuration.describe(duration)}.")
                    }
                    false -> reply("No player called $name exists.")
                    null -> reply("Database error, the ban was not applied.")
                }
            }
        }
        staffCommand(
            "unban",
            Rights.ADMINISTRATOR,
            "Unban an account: ::unban <name>",
            "Use as ::unban name",
            0,
        ) {
            val name = rawArgs[0].asPlayerName()
            database.setBan(name, null, false, player.displayName) { found ->
                when (found) {
                    true -> reply("Unbanned $name.")
                    false -> reply("No player called $name exists.")
                    null -> reply("Database error, the unban was not applied.")
                }
            }
        }
    }

    private fun ScriptContext.inspection() {
        staffCommand(
            "checkinv",
            Rights.ADMINISTRATOR,
            "List a player's inventory: ::checkinv <name>",
            "Use as ::checkinv name",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            listContents("${other.displayName}'s inventory", other.inv)
        }
        staffCommand(
            "checkbank",
            Rights.ADMINISTRATOR,
            "List a player's bank: ::checkbank <name> [page]",
            "Use as ::checkbank name [page]",
            0,
        ) {
            val other = onlineTarget() ?: return@staffCommand
            val bank = other.invMap["inv.bank"]
            if (bank == null) {
                reply("${other.displayName} has no bank.")
                return@staffCommand
            }
            val page = rawArgs.getOrNull(1)?.toIntOrNull() ?: 1
            listContents("${other.displayName}'s bank", bank, page)
        }
    }

    private fun Cheat.listContents(title: String, inv: Inventory, page: Int = 1) {
        val entries = ContentsListing.entries(inv.objs) { ServerCacheManager.getItem(it)?.name }
        val lines = ContentsListing.page(entries, page)
        reply("$title: ${entries.size} item(s), page ${lines.page}/${lines.pages}")
        for (line in lines.lines) {
            reply(line)
        }
    }

    private fun ScriptContext.worldToggles() {
        toggle("toggleyell", Rights.MOD, "Yell chat", WorldToggles::yell)
        toggle("toggletrade", Rights.ADMINISTRATOR, "Trading", WorldToggles::trade)
        toggle("toggledrop", Rights.ADMINISTRATOR, "Dropping items", WorldToggles::drop)
        toggle("toggleshop", Rights.ADMINISTRATOR, "Shops", WorldToggles::shop)
        toggle("togglebank", Rights.ADMINISTRATOR, "Banking", WorldToggles::bank)
        toggle("togglepvp", Rights.ADMINISTRATOR, "Player killing", WorldToggles::pvp)
        toggle("toggleduel", Rights.ADMINISTRATOR, "Dueling", WorldToggles::duel)
    }

    private fun ScriptContext.toggle(
        command: String,
        rights: Rights,
        label: String,
        flag: KMutableProperty0<Boolean>,
    ) {
        staffCommand(command, rights, "Toggle $label for the whole world", "Use as ::$command") {
            val enabled = !flag.get()
            flag.set(enabled)
            val line = "<col=FF0000>[SERVER]: $label has been ${if (enabled) "enabled" else "disabled"}!"
            for (online in players) {
                online.mes(line)
            }
        }
    }

    private fun ScriptContext.rankCommand() {
        staffCommand(
            "rank",
            null,
            "Set a player's rank: ::rank <name> <normal|mod|admin|dev>",
            "Use as ::rank name normal|mod|admin|dev",
            0,
        ) {
            val name = rawArgs[0].asPlayerName()
            val rank = AccountRank.parse(rawArgs[1])
            if (rank == null) {
                reply("Ranks: normal, mod, admin, dev.")
                return@staffCommand
            }
            val online = players.findByName(name)
            database.setRank(name, rank) { found ->
                when (found) {
                    true -> {
                        online?.applyRank(rank)
                        reply("You set $name to ${rank.label}.")
                    }
                    false -> reply("No player called $name exists.")
                    null -> reply("Database error, the rank was not changed.")
                }
            }
        }
    }

    private fun Player.applyRank(rank: AccountRank) {
        modLevel = rank.rights
        dev = rank.dev
        mes("Your rank is now ${rank.label}.")
    }

    private fun Cheat.onlineTarget(): Player? {
        val other = players.findByName(rawArgs[0])
        if (other == null) {
            reply("Player ${rawArgs[0].asPlayerName()} is not online!")
        }
        return other
    }

    private fun Cheat.durationArg(default: Duration): Duration? {
        val text = rawArgs.getOrNull(1) ?: return default
        val duration = PunishmentDuration.parse(text)
        if (duration == null) {
            reply("Invalid duration. Use for example 30m, 2h, 7d, 1w or perm.")
        }
        return duration
    }

    private fun teleport(player: Player, destination: CoordGrid) {
        if (collision.isZoneValid(destination)) {
            PathingEntityCommon.telejump(player, collision, destination)
        }
    }

    private companion object {
        val STAFF_ZONE = CoordGrid(2120, 4914, 0)

        /** Placeholder until the real cell location is decided. */
        val JAIL_COORD = CoordGrid(2120, 4914, 0)

        val DEFAULT_MUTE: Duration = Duration.ofHours(1)
    }
}
