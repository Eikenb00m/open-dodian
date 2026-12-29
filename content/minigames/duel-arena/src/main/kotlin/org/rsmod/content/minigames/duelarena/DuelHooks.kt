package org.rsmod.content.minigames.duelarena

import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.combat.weapon.types.AttackTypes
import org.rsmod.api.death.PlayerDeathCleanupHook
import org.rsmod.api.death.PlayerDeathContext
import org.rsmod.api.death.PlayerDeathHandling
import org.rsmod.api.death.PlayerDeathHook
import org.rsmod.api.death.PvPAttackValidateHook
import org.rsmod.api.death.PvPAttackValidateResult
import org.rsmod.api.death.UntradeableHandling
import org.rsmod.api.player.disablePrayers
import org.rsmod.api.player.hook.PlayerPostTickHook
import org.rsmod.api.player.hook.PlayerTeleportValidateHook
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.MiscOutput
import org.rsmod.content.other.consumables.ActivityConsumable
import org.rsmod.content.other.consumables.ConsumableActivityGate
import org.rsmod.content.other.consumables.ConsumableType
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.util.PathingEntityCommon
import org.rsmod.game.interact.InteractionPlayerT
import org.rsmod.routefinder.collision.CollisionFlagMap

private const val WEAPON_SLOT = 3
private const val SHIELD_SLOT = 5

@Singleton
class DuelAttackHook
@Inject
constructor(private val manager: DuelManager, private val attackTypes: AttackTypes) :
    PvPAttackValidateHook {
    private val funWeapons by lazy { enum<Int, Int>("enum.duel_fun_weapons").backing.keys }

    override fun validate(attacker: Player, target: Player): PvPAttackValidateResult {
        val session = manager.sessionOf(attacker)
        if (session == null) {
            if (manager.inDuel(target)) {
                return PvPAttackValidateResult.Deny("${target.displayName} is already in a duel.")
            }
            if (attacker.vars["varbit.inside_wilderness"] != 0) {
                return PvPAttackValidateResult.Pass
            }
            return PvPAttackValidateResult.Request { from, to ->
                manager.challenge(from, to, from.currentMapClock)
            }
        }
        if (!session.isActive()) {
            return PvPAttackValidateResult.Deny("You are currently busy.")
        }
        if (target !== session.other(attacker)) {
            return PvPAttackValidateResult.Deny("You can only attack your duel opponent.")
        }
        if (!manager.fightBegun(session, attacker.currentMapClock)) {
            return PvPAttackValidateResult.Deny("The duel hasn't started yet!")
        }
        val rules = session.rules
        val style = styleOf(attacker)
        if (rules.blocks(style)) {
            return PvPAttackValidateResult.Deny("${style.name} has been disabled for this duel!")
        }
        if (rules.has(DuelRule.NoSpecialAttacks) && attacker.vars["varp.sa_attack"] != 0) {
            return PvPAttackValidateResult.Deny("Special attacks have been disabled for this duel!")
        }
        if (rules.has(DuelRule.FunWeapons) && attacker.worn[WEAPON_SLOT]?.id !in funWeapons) {
            return PvPAttackValidateResult.Deny("You must wield a fun weapon in this duel!")
        }
        return PvPAttackValidateResult.Pass
    }

    private fun styleOf(attacker: Player): DuelStyle {
        if (attacker.interaction is InteractionPlayerT || attacker.vars["varbit.autocast_set"] != 0) {
            return DuelStyle.Magic
        }
        val type = attackTypes.get(attacker)
        return when {
            type == null -> DuelStyle.Melee
            type.isMagic -> DuelStyle.Magic
            type.isRanged -> DuelStyle.Ranged
            else -> DuelStyle.Melee
        }
    }
}

@Singleton
class DuelDeathHook @Inject constructor(private val manager: DuelManager) :
    PlayerDeathHook, PlayerDeathCleanupHook {
    override val priority: Int
        get() = 1000

    override fun handleDeath(context: PlayerDeathContext): PlayerDeathHandling? {
        if (!manager.keepsEverythingOnDeath(context.player)) {
            return null
        }
        return PlayerDeathHandling(
            keepCount = 0,
            dropReceiver = null,
            dropDuration = 0,
            revealDelay = 0,
            supplyPile = false,
            untradeableHandling = UntradeableHandling.KEEP,
            keepEverything = true,
        )
    }

    override fun cleanup(player: Player) {
        manager.clearDeathExemption(player)
    }
}

@Singleton
class DuelTeleportHook @Inject constructor(private val manager: DuelManager) :
    PlayerTeleportValidateHook {
    override fun validate(player: Player, type: TeleportType, areaChecker: AreaChecker): String? {
        if (type == TeleportType.Exempt || manager.activeSession(player) == null) {
            return null
        }
        return "You can't teleport during a duel."
    }
}

class DuelConsumableGate @Inject constructor(private val manager: DuelManager) :
    ConsumableActivityGate {
    override fun isInside(player: Player, activity: String): Boolean = false

    override fun refusal(player: Player, consumable: ActivityConsumable): String? {
        val rules = manager.activeSession(player)?.rules ?: return null
        return when (consumable.type) {
            ConsumableType.FOOD,
            ConsumableType.COMBO_FOOD ->
                if (rules.has(DuelRule.NoFood)) "Food has been disabled for this duel!" else null
            ConsumableType.POTION ->
                if (rules.has(DuelRule.NoDrinks)) "Drinks have been disabled for this duel!" else null
        }
    }
}

object DuelEquipRestriction {
    fun failure(manager: DuelManager, player: Player, type: ItemServerType): String? {
        val session = manager.activeSession(player) ?: return null
        val rules = session.rules
        val slots = listOf(type.wearpos1, type.wearpos2, type.wearpos3)
        for (slot in slots) {
            if (rules.wornBlocked(slot)) {
                return "Current duel rules restrict this from being worn!"
            }
            if (rules.has(DuelRule.NoWeaponSwitch) && (slot == WEAPON_SLOT || slot == SHIELD_SLOT)) {
                return "Weapon switching has been disabled for this duel!"
            }
        }
        return null
    }
}

@Singleton
class DuelPostTickHook
@Inject
constructor(private val manager: DuelManager, private val collision: CollisionFlagMap) :
    PlayerPostTickHook {
    override fun onPostTick(player: Player) {
        refreshPlayerOp(player)
        val session = manager.sessionOf(player)
        if (session == null) {
            if (player.currentMapClock % PENDING_INTERVAL == 0) {
                DuelStakes.settlePending(player)
            }
            return
        }
        if (!session.isActive()) {
            return
        }
        val now = player.currentMapClock
        val elapsed = now - session.countdownStartTick
        if (DuelCountdown.fightBegun(elapsed) && session.phase == DuelPhase.Countdown) {
            session.phase = DuelPhase.Fight
        }
        if (session.rules.has(DuelRule.NoPrayer)) {
            player.disablePrayers()
        }
        if (session.rules.has(DuelRule.NoMovement)) {
            val anchor = session.anchors[session.indexOf(player)]
            if (anchor != null && player.coords != anchor) {
                PathingEntityCommon.telejump(player, collision, anchor)
            }
        }
    }

    private fun refreshPlayerOp(player: Player) {
        val current = player.options.getOrNull(COMBAT_OP_SLOT)
        val fighting = manager.activeSession(player) != null
        val op = if (fighting) FIGHT_OP else CHALLENGE_OP
        if (current == op || current == WILDERNESS_ATTACK_OP) {
            return
        }
        MiscOutput.setPlayerOp(player, COMBAT_OP_SLOT, op, priority = fighting)
    }

    private companion object {
        const val PENDING_INTERVAL = 25
        const val COMBAT_OP_SLOT = 2
        const val FIGHT_OP = "Fight"
        const val CHALLENGE_OP = "Challenge"
        const val WILDERNESS_ATTACK_OP = "Attack"
    }
}
