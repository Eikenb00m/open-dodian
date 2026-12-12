package org.rsmod.content.minigames.duelarena

import dev.openrune.definition.type.widget.IfEvent
import jakarta.inject.Inject
import jakarta.inject.Singleton
import net.rsprot.protocol.common.game.outgoing.inv.InventoryObject
import net.rsprot.protocol.game.outgoing.inv.UpdateInvFull
import org.rsmod.api.player.output.ClientScripts.interfaceInvInit
import org.rsmod.api.player.startInvTransmit
import org.rsmod.api.player.stat.baseAttackLvl
import org.rsmod.api.player.stat.baseDefenceLvl
import org.rsmod.api.player.stat.baseHitpointsLvl
import org.rsmod.api.player.stat.baseMagicLvl
import org.rsmod.api.player.stat.basePrayerLvl
import org.rsmod.api.player.stat.baseRangedLvl
import org.rsmod.api.player.stat.baseStrengthLvl
import org.rsmod.api.player.ui.ifClose
import org.rsmod.api.player.ui.ifOpenMain
import org.rsmod.api.player.ui.ifOpenMainSidePair
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.ui.ifSetHide
import org.rsmod.api.player.ui.ifSetPosition
import org.rsmod.api.player.ui.ifSetText
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory

private const val OPPONENT_DETAIL_X = 140
private const val OPPONENT_DETAIL_Y = 2
private const val STATUS_X = 140
private const val STATUS_Y = 121
private const val RULES_INSTRUCTIONS =
    "Choose the options for your duel on the left. Restrict usable worn slots on the right."

const val OPTIONS_INTERFACE = "interface.pvp_arena_legacyduel_options"
const val STAKE_INTERFACE = "interface.trademain"
const val STAKE_SIDE_INTERFACE = "interface.tradeside"
const val CONFIRM_INTERFACE = "interface.tradeconfirm"

const val OPTIONS_ACCEPT = "component.pvp_arena_legacyduel_options:accept"
const val OPTIONS_DECLINE = "component.pvp_arena_legacyduel_options:decline"
const val STAKE_ACCEPT = "component.trademain:accept"
const val STAKE_DECLINE = "component.trademain:decline"
const val STAKE_OWN = "component.trademain:your_offer"
const val STAKE_OTHER = "component.trademain:other_offer"
const val STAKE_SIDE = "component.tradeside:side_layer"
const val CONFIRM_ACCEPT = "component.tradeconfirm:trade2accept"
const val CONFIRM_DECLINE = "component.tradeconfirm:trade2decline"

private const val DUEL_OPTIONS_VARP = "varp.dueloptions"
private const val ACCEPT_VARBIT = "varbit.pvpa_legacyduel_transmit_iacceptoptions"
private const val OFFER_INV_ID = 90
private const val MIRROR_COMBINED_ID = -70001
private const val OWN_COMBINED_ID = -1

@Singleton
class DuelScreens @Inject constructor(private val eventBus: EventBus) {
    fun openRules(player: Player, opponent: Player, rules: DuelRules) {
        player.ifOpenMain(OPTIONS_INTERFACE, eventBus)
        sendRules(player, rules)
        VarPlayerIntMapSetter.set(player, ACCEPT_VARBIT, 0)
        val prefix = "component.pvp_arena_legacyduel_options"
        player.ifSetPosition("$prefix:opponent_detail", OPPONENT_DETAIL_X, OPPONENT_DETAIL_Y)
        player.ifSetHide("$prefix:preset_layer", hide = true)
        player.ifSetHide("$prefix:instructions", hide = true)
        player.ifSetPosition("$prefix:duelstatus", STATUS_X, STATUS_Y)
        player.ifSetText("$prefix:opponent_name", opponent.displayName)
        player.ifSetText("$prefix:opponent_level", "Level: ${opponent.appearance.combatLevel}")
        player.ifSetText("$prefix:attack_level", opponent.baseAttackLvl.toString())
        player.ifSetText("$prefix:strength_level", opponent.baseStrengthLvl.toString())
        player.ifSetText("$prefix:defence_level", opponent.baseDefenceLvl.toString())
        player.ifSetText("$prefix:hitpoints_level", opponent.baseHitpointsLvl.toString())
        player.ifSetText("$prefix:prayer_level", opponent.basePrayerLvl.toString())
        player.ifSetText("$prefix:ranged_level", opponent.baseRangedLvl.toString())
        player.ifSetText("$prefix:magic_level", opponent.baseMagicLvl.toString())
        setRulesStatus(player, "")
    }

    fun sendRules(player: Player, rules: DuelRules) {
        VarPlayerIntMapSetter.set(player, DUEL_OPTIONS_VARP, rules.bits)
    }

    fun setRulesAccepted(player: Player, accepted: Boolean) {
        VarPlayerIntMapSetter.set(player, ACCEPT_VARBIT, if (accepted) 1 else 0)
    }

    fun setRulesStatus(player: Player, text: String) {
        val shown = text.ifEmpty { RULES_INSTRUCTIONS }
        player.ifSetText("component.pvp_arena_legacyduel_options:duelstatus", shown)
    }

    fun resetRulesVars(player: Player) {
        VarPlayerIntMapSetter.set(player, DUEL_OPTIONS_VARP, 0)
        VarPlayerIntMapSetter.set(player, ACCEPT_VARBIT, 0)
    }

    fun openStake(player: Player, opponent: Player) {
        player.startInvTransmit(player.inv)
        player.ifOpenMainSidePair(STAKE_INTERFACE, STAKE_SIDE_INTERFACE, -1, -1, eventBus)
        player.ifSetText("component.trademain:title", "Duel stake with: ${opponent.displayName}")
        player.ifSetText("component.trademain:your_offer_header", "Your stake")
        player.ifSetText("component.trademain:other_offer_header", "${opponent.displayName}'s stake")
        player.ifSetEvents(
            STAKE_OWN,
            0 until STAKE_SIZE,
            IfEvent.Op1,
            IfEvent.Op2,
            IfEvent.Op3,
            IfEvent.Op4,
            IfEvent.Op5,
            IfEvent.Op10,
        )
        player.ifSetEvents(STAKE_OTHER, 0 until STAKE_SIZE, IfEvent.Op10)
        interfaceInvInit(
            player = player,
            inv = player.inv,
            target = STAKE_SIDE,
            objRowCount = 4,
            objColCount = 7,
            op1 = "Offer",
            op2 = "Offer-5",
            op3 = "Offer-10",
            op4 = "Offer-All",
            op5 = "Offer-X",
        )
        player.ifSetEvents(
            STAKE_SIDE,
            0 until player.inv.size,
            IfEvent.Op1,
            IfEvent.Op2,
            IfEvent.Op3,
            IfEvent.Op4,
            IfEvent.Op5,
            IfEvent.Op10,
        )
        VarPlayerIntMapSetter.set(player, "varbit.trade_this_player_removed", 0)
        VarPlayerIntMapSetter.set(player, "varbit.trade_other_player_removed", 0)
        setStakeStatus(player, "")
    }

    fun setStakeStatus(player: Player, text: String) {
        player.ifSetText("component.trademain:status", text)
    }

    fun sendOffers(player: Player, own: Inventory, other: Inventory, opponentFreeSlots: Int) {
        player.client.write(UpdateInvFull(OWN_COMBINED_ID, OFFER_INV_ID, STAKE_SIZE, provider(own)))
        player.client.write(
            UpdateInvFull(MIRROR_COMBINED_ID, OFFER_INV_ID, STAKE_SIZE, provider(other))
        )
        player.ifSetText(
            "component.trademain:free_space_text",
            "Opponent has $opponentFreeSlots free slots",
        )
    }

    fun markModified(remover: Player, other: Player) {
        VarPlayerIntMapSetter.set(remover, "varbit.trade_this_player_removed", 1)
        VarPlayerIntMapSetter.set(other, "varbit.trade_other_player_removed", 1)
    }

    fun openConfirm(player: Player, opponent: Player) {
        player.ifOpenMain(CONFIRM_INTERFACE, eventBus)
        player.ifSetText("component.tradeconfirm:title", "Confirm duel stake")
        player.ifSetText("component.tradeconfirm:tradeopponent", opponent.displayName)
    }

    fun close(player: Player) {
        player.ifClose(eventBus)
    }

    private fun provider(inv: Inventory) =
        object : UpdateInvFull.ObjectProvider {
            override fun provide(slot: Int): Long {
                val obj = inv.objs.getOrNull(slot) ?: return InventoryObject.NULL
                return InventoryObject(slot, obj.id, obj.count)
            }
        }

    companion object {
        const val STAKE_SIZE = 28
    }
}
