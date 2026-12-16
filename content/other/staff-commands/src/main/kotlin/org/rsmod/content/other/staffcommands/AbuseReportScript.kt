package org.rsmod.content.other.staffcommands

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.types.aconverted.interf.IfSubType
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import java.time.Duration
import java.time.ZoneOffset
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.realm.Realm
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.staff.AbuseReports
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class AbuseReportScript
@Inject
constructor(
    private val players: PlayerList,
    private val database: StaffDatabase,
    private val realm: Realm,
) : PluginScript() {
    private val policy = AbuseReportPolicy()

    override fun ScriptContext.startup() {
        AbuseReports.sink = ::receive
        onIfOverlayButton(CHATBOX_REPORT) { button ->
            when (button.op) {
                IfButtonOp.Op2 -> openReportInterface()
                IfButtonOp.Op4 -> mes("To report a bug, use the bug page on the website.")
                else -> Unit
            }
        }
        onIfModalButton(REPORT_CLOSE) { ifClose() }
    }

    private fun ProtectedAccess.openReportInterface() {
        vars[CHATBOX_UNCLAMP] = 1
        ClientScripts.topLevelChatboxResetBackground(player)
        ifOpenSub(REPORT_INTERFACE, CHATBOX_MODAL, IfSubType.Modal)
        for (button in BUTTONS) {
            ifSetEvents(button, -1..-1, IfEvent.Op1)
        }
        ifSetEvents(REPORT_RULES, 0..RULE_CHILDREN, IfEvent.Op1)
        player.runClientScript(REPORT_INIT.asRSCM(RSCMType.CLIENTSCRIPT), 1, 0, "")
    }

    private fun receive(reporter: Player, rawName: String, ruleId: Int, mute: Boolean) {
        val target = AbuseReportPolicy.cleanName(rawName)
        if (target == null || !AbuseReportPolicy.isKnownRule(ruleId)) {
            return
        }
        if (target.equals(reporter.displayName, ignoreCase = true)) {
            reporter.mes("You can't report yourself.")
            return
        }
        val now = System.currentTimeMillis()
        if (policy.cooldownRemaining(reporter.characterId, now) > 0L) {
            reporter.mes("Please wait a moment before sending another report.")
            return
        }
        policy.markReported(reporter.characterId, now)

        val mayMute = mute && reporter.hasRights(Rights.MOD)
        val online = players.findByName(target)
        val muteApplied = mayMute && (online == null || reporter.outranks(online))
        if (muteApplied) {
            applyMute(target, online)
        }
        database.logReport(
            AbuseReportRecord(
                reporterCharacterId = reporter.characterId,
                reporterName = reporter.displayName,
                targetName = target,
                ruleId = ruleId,
                muteRequested = mute,
                muteApplied = muteApplied,
                worldId = realm.config.id,
                atMillis = now,
            )
        )
        val line = "<col=FF0000>[REPORT] ${reporter.displayName} reported $target (rule $ruleId)."
        for (staff in players) {
            if (staff !== reporter && staff.hasRights(Rights.MOD)) {
                staff.mes(line)
            }
        }
        reporter.mes("Thank you, your abuse report has been received.")
    }

    private fun applyMute(name: String, online: Player?) {
        val until = StaffDatabase.utcNow().plus(REPORT_MUTE)
        database.setMute(name, until) { found ->
            if (found == true) {
                online?.let {
                    it.mutedUntilMillis = until.toInstant(ZoneOffset.UTC).toEpochMilli()
                    it.mes("You have been muted ${PunishmentDuration.describe(REPORT_MUTE)}.")
                }
            }
        }
    }

    private companion object {
        val REPORT_MUTE: Duration = Duration.ofHours(48)

        const val RULE_CHILDREN = 90
        const val CHATBOX_UNCLAMP = "varbit.chatmodal_unclamp"
        const val CHATBOX_MODAL = "component.chatbox:chatmodal"
        const val CHATBOX_REPORT = "component.chatbox:reportabuse"
        const val REPORT_INTERFACE = "interface.reportabuse"
        const val REPORT_RULES = "component.reportabuse:rules"
        const val REPORT_CLOSE = "component.reportabuse:close"
        const val REPORT_INIT = "clientscript.[clientscript,reportabuse_init]"

        val BUTTONS =
            listOf(
                "component.reportabuse:next",
                "component.reportabuse:back",
                "component.reportabuse:name2",
                "component.reportabuse:illegal1",
                "component.reportabuse:illegal2",
                "component.reportabuse:ignore",
                "component.reportabuse:mute",
            )
    }
}
