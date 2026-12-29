package org.rsmod.content.minigames.duelarena

import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.api.player.events.PlayerHitpointsChangedEvent
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.worn.EquipRestrictions
import org.rsmod.api.script.advanced.onOpPlayer1
import org.rsmod.api.script.onCommand
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onIfClose
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onPlayerSoftTimer
import org.rsmod.game.entity.player.SessionStateEvent
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DuelScript
@Inject
constructor(private val manager: DuelManager) : PluginScript() {
    override fun ScriptContext.startup() {
        // The client sends player op 1 for "Accept challenge" on a chat request.
        onOpPlayer1 {
            player.clearInteraction()
            spam(manager.challenge(player, it.target, player.currentMapClock))
        }

        registerRulesButtons()
        registerStakeButtons()

        onIfClose(OPTIONS_INTERFACE) { manager.onInterfaceClosed(player, DuelPhase.Rules) }
        onIfClose(STAKE_INTERFACE) { manager.onInterfaceClosed(player, DuelPhase.Stake) }
        onIfClose(CONFIRM_INTERFACE) { manager.onInterfaceClosed(player, DuelPhase.Confirm) }

        onEvent<PlayerHitpointsChangedEvent> {
            if (newHitpoints <= 0) {
                manager.onZeroHitpoints(player)
            }
        }
        onPlayerSoftTimer("timer.duel_countdown") { manager.countdownTick(player) }
        onEvent<SessionStateEvent.Login> { manager.onLogin(player) }
        onEvent<SessionStateEvent.Logout> { manager.onLogout(player) }

        onCommand("forfeit") {
            desc = "Give up your current duel"
            cheat { manager.forfeit(player) }
        }

        EquipRestrictions.register { player, type -> DuelEquipRestriction.failure(manager, player, type) }
    }

    private fun ScriptContext.registerRulesButtons() {
        for (rule in DuelRule.entries) {
            onIfModalButton(rule.component) { manager.toggleRule(player, rule.bit) }
        }
        for ((slot, component) in WORN_OPTION_COMPONENTS) {
            onIfModalButton(component) { manager.toggleRule(player, WORN_BIT_BASE + slot) }
        }
        onIfModalButton(OPTIONS_ACCEPT) { manager.acceptRules(player) }
        onIfModalButton(OPTIONS_DECLINE) { manager.decline(player) }
    }

    private fun ScriptContext.registerStakeButtons() {
        onIfModalButton(STAKE_SIDE) { offerOp(it.comsub, it.op) }
        onIfModalButton(STAKE_OWN) { removeOp(it.comsub, it.op) }
        onIfModalButton(STAKE_ACCEPT) { manager.acceptStake(player) }
        onIfModalButton(STAKE_DECLINE) { manager.decline(player) }
        onIfModalButton(CONFIRM_ACCEPT) { manager.acceptConfirm(player) }
        onIfModalButton(CONFIRM_DECLINE) { manager.decline(player) }
    }

    private suspend fun ProtectedAccess.offerOp(slot: Int, op: IfButtonOp) {
        val count = quantity(op) ?: return
        manager.offer(player, slot, count)
    }

    private suspend fun ProtectedAccess.removeOp(slot: Int, op: IfButtonOp) {
        val count = quantity(op) ?: return
        manager.remove(player, slot, count)
    }

    private suspend fun ProtectedAccess.quantity(op: IfButtonOp): Int? =
        when (op) {
            IfButtonOp.Op1 -> 1
            IfButtonOp.Op2 -> 5
            IfButtonOp.Op3 -> 10
            IfButtonOp.Op4 -> Int.MAX_VALUE
            IfButtonOp.Op5 -> countDialog().takeIf { it > 0 }
            else -> null
        }
}

class DuelModule : org.rsmod.plugin.module.PluginModule() {
    override fun bind() {
        addSetBinding<org.rsmod.api.death.PvPAttackValidateHook>(DuelAttackHook::class.java)
        addSetBinding<org.rsmod.api.death.PlayerDeathHook>(DuelDeathHook::class.java)
        addSetBinding<org.rsmod.api.death.PlayerDeathCleanupHook>(DuelDeathHook::class.java)
        addSetBinding<org.rsmod.api.player.hook.PlayerTeleportValidateHook>(DuelTeleportHook::class.java)
        addSetBinding<org.rsmod.api.player.hook.PlayerPostTickHook>(DuelPostTickHook::class.java)
        addSetBinding<org.rsmod.content.other.consumables.ConsumableActivityGate>(
            DuelConsumableGate::class.java
        )
    }
}
