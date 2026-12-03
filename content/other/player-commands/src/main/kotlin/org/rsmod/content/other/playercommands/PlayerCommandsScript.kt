package org.rsmod.content.other.playercommands

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.NpcServerType
import jakarta.inject.Inject
import java.util.Locale
import org.rsmod.api.combat.formulas.maxhit.magic.PvNMagicMaxHit
import org.rsmod.api.combat.formulas.maxhit.melee.PvNMeleeMaxHit
import org.rsmod.api.combat.formulas.maxhit.ranged.PvNRangedMaxHit
import org.rsmod.api.config.refs.params
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.bonus.WornBonuses
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onCommand
import org.rsmod.api.server.config.LinksYaml
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.api.spells.MagicSpellRegistry
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class PlayerCommandsScript
@Inject
constructor(
    private val players: PlayerList,
    private val config: ServerConfig,
    private val marketPrices: MarketPrices,
    private val meleeMaxHit: PvNMeleeMaxHit,
    private val rangedMaxHit: PvNRangedMaxHit,
    private val magicMaxHit: PvNMagicMaxHit,
    private val bonuses: WornBonuses,
    private val spells: MagicSpellRegistry,
    private val protectedAccess: ProtectedAccessLauncher,
) : PluginScript() {
    private val Player.autocastSet by boolVarBit("varbit.autocast_set")
    private val Player.autocastSpellId by intVarBit("varbit.autocast_spell")

    override fun ScriptContext.startup() {
        onCommand("players") {
            desc = "List the players online"
            cheat { listPlayers() }
        }
        onCommand("max") {
            desc = "Show your melee, ranged and magic max hit against a normal NPC"
            cheat { showMaxHits() }
        }
        onCommand("price") {
            desc = "Show the market price of an item: ::price <item name>"
            cheat { showPrice() }
        }
        onCommand("highscores") {
            desc = "Open the highscores: ::highscores [name] [name2]"
            cheat {
                val base = config.links.highscores?.takeIf { it.isNotBlank() }
                openLink(base?.let { highscoresUrl(it, rawArgs) })
            }
        }
        linkCommand("rules", "Open the rules page") { rules }
        linkCommand("droplist", "Open the droplist page") { droplist }
        linkCommand("drops", "Open the droplist page") { droplist }
        linkCommand("news", "Open the latest news") { news }
        linkCommand("bug", "Open the bug report forum") { bug }
        linkCommand("report", "Open the report forum") { report }
        linkCommand("suggest", "Open the suggestion forum") { suggest }
        linkCommand("request", "Open the request forum") { request }
    }

    private fun ScriptContext.linkCommand(
        command: String,
        description: String,
        url: LinksYaml.() -> String?,
    ) {
        onCommand(command) {
            desc = description
            cheat { openLink(config.links.url()) }
        }
    }

    private fun Cheat.openLink(url: String?) {
        if (url.isNullOrBlank()) {
            player.mes(PAGE_NOT_AVAILABLE)
            return
        }
        player.runClientScript(OPEN_URL_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT), 1, url)
    }

    private fun Cheat.listPlayers() {
        val count = players.count()
        player.mes("There are currently <col=006600>$count<col=0> players online!")

        val lines = mutableListOf<String>()
        for (online in players) {
            if (lines.size == MAX_LISTED_PLAYERS) {
                break
            }
            lines += "${online.crown()}${online.displayName} (Level-${online.combatLevel})"
        }
        if (count > MAX_LISTED_PLAYERS) {
            player.mes("Note: there are too many players online to list, $MAX_LISTED_PLAYERS are shown")
        }

        protectedAccess.launch(player) {
            ifOpenMainModal(LONG_SCROLL)
            player.runClientScript(
                SCROLL_SETUP.asRSCM(RSCMType.CLIENTSCRIPT),
                "Online players: $count",
                lines.joinToString("<br>"),
            )
        }
    }

    /** The chat icon matching the crown shown in public chat; the client's icons start at 0. */
    private fun Player.crown(): String {
        val icon = modLevel.clientCode
        return if (icon > 0) "<img=${icon - 1}>" else ""
    }

    private fun Cheat.showMaxHits() {
        val dummy: NpcServerType =
            checkNotNull(ServerCacheManager.getNpc(PLAIN_NPC.asRSCM(RSCMType.NPC)))
        val melee =
            meleeMaxHit.computeMaxHit(
                source = player,
                target = dummy,
                targetCurrHp = PLAIN_NPC_HP,
                targetMaxHp = PLAIN_NPC_HP,
                attackType = null,
                attackStyle = null,
                specialMultiplier = 1.0,
            )
        val ranged =
            rangedMaxHit.computeMaxHit(
                source = player,
                target = dummy,
                targetCurrHp = PLAIN_NPC_HP,
                targetMaxHp = PLAIN_NPC_HP,
                targetMagic = dummy.param(params.attack_magic),
                attackType = null,
                attackStyle = null,
                specialMultiplier = 1.0,
                boltSpecDamage = 0,
            )
        player.mes(
            "<col=FF8000>Melee max hit: $melee (MeleeStr: ${bonuses.strengthBonus(player)})"
        )
        player.mes(
            "<col=0B610B>Range max hit: $ranged (RangeStr: ${bonuses.rangedStrengthBonus(player)})"
        )
        player.mes(magicMaxHitLine(dummy))
    }

    private fun Cheat.magicMaxHitLine(dummy: NpcServerType): String {
        val spell =
            if (player.autocastSet) spells.getAutocastSpell(player.autocastSpellId) else null
        if (spell == null) {
            return "<col=292BA3>No spell is set to autocast."
        }
        val range =
            magicMaxHit.computeSpellMaxHit(
                source = player,
                target = dummy,
                spell = spell.obj,
                targetCurrHp = PLAIN_NPC_HP,
                targetMaxHp = PLAIN_NPC_HP,
                targetWeaknessPercent = 0,
                baseMaxHit = spell.maxHit,
                attackRate = SPELL_ATTACK_RATE,
                spellbook = spell.spellbook,
                usedSunfireRune = false,
            )
        val magicIncrease = bonuses.magicDamageBonusBase(player)
        return "<col=292BA3>Magic max hit (${spell.name}): ${range.last} " +
            "(Magic damage increase: $magicIncrease%)"
    }

    private fun Cheat.showPrice() {
        val query = rawArgs.joinToString(" ").trim()
        if (query.isEmpty()) {
            player.mes("Use ::price followed by an item name.")
            return
        }
        val item = ItemLookup.find(query)
        if (item == null) {
            player.mes("No item found called \"$query\".")
            return
        }
        val price = marketPrices[item]
        if (price == null) {
            player.mes("There is no price known for ${item.name}.")
            return
        }
        player.mes("${item.name}: <col=006600>${"%,d".format(Locale.US, price)}</col> coins")
    }

    private companion object {
        const val OPEN_URL_SCRIPT = "clientscript.[clientscript,openurl_raw_silent]"
        const val SCROLL_SETUP = "clientscript.[clientscript,longscroll_setup]"
        const val LONG_SCROLL = "interface.longscroll"
        const val PAGE_NOT_AVAILABLE = "This page is not available yet."

        const val MAX_LISTED_PLAYERS = 100

        const val PLAIN_NPC = "npc.man"
        const val PLAIN_NPC_HP = 10
        const val SPELL_ATTACK_RATE = 5
    }
}
