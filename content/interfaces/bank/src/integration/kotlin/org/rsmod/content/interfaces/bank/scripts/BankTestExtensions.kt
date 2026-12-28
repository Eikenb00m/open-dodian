package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.ComponentType
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import com.google.inject.AbstractModule
import com.google.inject.Scopes
import kotlin.reflect.KClass
import org.rsmod.api.combat.weapon.scripts.WeaponAttackStylesScript
import org.rsmod.api.combat.weapon.styles.AttackStyles
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.enumVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankFillerMode
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.QuantityMode
import org.rsmod.content.interfaces.bank.TabDisplayMode
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.content.interfaces.bank.configs.BankConstants
import org.rsmod.content.interfaces.bank.configs.BankSubComponents
import org.rsmod.content.interfaces.bank.openBank
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory
import org.rsmod.plugin.scripts.PluginScript

typealias bank_comsubs = BankSubComponents

fun component(name: String): ComponentType =
    ServerCacheManager.fromComponent(name.asRSCM(RSCMType.COMPONENT))

object bank_components {
    val main_inventory = component("component.bankmain:items")
    val side_inventory = component("component.bankside:items")
    val looting_bag_inventory = component("component.bankside:lootingbag_items")
    val looting_bag_bank_all = component("component.bankside:lootingbag_bankall")
    val deposit_inventory = component("component.bankmain:depositinv")
    val deposit_worn = component("component.bankmain:depositworn")
    val tabs = component("component.bankmain:tabs")
    val incinerator_confirm = component("component.bankmain:incinerator_confirm")
    val release_placeholders = component("component.bankmain:release_placeholders")
    val bank_filler_confirm = component("component.bankmain:bank_filler_confirm")
    val bank_filler_one = component("component.bankmain:bank_filler_1")
    val bank_filler_x = component("component.bankmain:bank_filler_x")
    val bank_filler_all = component("component.bankmain:bank_filler_all")
    val quantity_one = component("component.bankmain:quantity1")
    val quantity_five = component("component.bankmain:quantity5")
    val quantity_ten = component("component.bankmain:quantity10")
    val quantity_all = component("component.bankmain:quantityall")
    val quantity_x = component("component.bankmain:quantityx")
    val tab_display = component("component.bankmain:dropdown_content")
}

object bank_varbits {
    const val rearrange_mode = "varbit.bank_insertmode"
    const val withdraw_mode = "varbit.bank_withdrawnotes"
    const val selected_tab = "varbit.bank_currenttab"
    const val always_placehold = "varbit.bank_leaveplaceholders"
    const val last_quantity = "varbit.bank_requestedquantity"
    const val tab_display = "varbit.bank_tab_display"
}

val SIDE_INV_DEPOSIT_1 = IfButtonOp.Op3
val SIDE_INV_DEPOSIT_5 = IfButtonOp.Op4
val SIDE_INV_DEPOSIT_X = IfButtonOp.Op7
val SIDE_INV_DEPOSIT_ALL = IfButtonOp.Op8

val MAIN_INV_WITHDRAW_DEFAULT = IfButtonOp.Op1
val MAIN_INV_WITHDRAW_1 = IfButtonOp.Op2
val MAIN_INV_WITHDRAW_5 = IfButtonOp.Op3
val MAIN_INV_WITHDRAW_10 = IfButtonOp.Op4
val MAIN_INV_WITHDRAW_LAST_X = IfButtonOp.Op5
val MAIN_INV_WITHDRAW_X = IfButtonOp.Op6
val MAIN_INV_WITHDRAW_ALL = IfButtonOp.Op7
val MAIN_INV_WITHDRAW_ALL_BUT_ONE = IfButtonOp.Op8
val MAIN_INV_WITHDRAW_PLACEHOLDER = IfButtonOp.Op10
val BANK_FILLER_RELEASE = IfButtonOp.Op7
val BANK_FILLER_CLEAR_ALL = IfButtonOp.Op8
val BANK_TAB_COLLAPSE = IfButtonOp.Op6
val BANK_TAB_RELEASE_PLACEHOLDERS = IfButtonOp.Op7
val MAIN_INV_CONFIGURE_CHARGES = IfButtonOp.Op9
val MAIN_INV_PLACEHOLDER = IfButtonOp.Op10
val MAIN_INV_EXAMINE = IfButtonOp.Op11

var Player.bankTabSizeMain by intVarBit(BankTab.Main.sizeVarBit)
var Player.bankTabSize1 by intVarBit(BankTab.Tab1.sizeVarBit)
var Player.bankTabSize2 by intVarBit(BankTab.Tab2.sizeVarBit)
var Player.bankTabSize3 by intVarBit(BankTab.Tab3.sizeVarBit)
var Player.insertMode by boolVarBit(bank_varbits.rearrange_mode)
var Player.withdrawCert by boolVarBit(bank_varbits.withdraw_mode)
var Player.selectedTab by enumVarBit<BankTab>(bank_varbits.selected_tab)
var Player.alwaysPlacehold by boolVarBit(bank_varbits.always_placehold)
var Player.lastQuantity by intVarBit(bank_varbits.last_quantity)
var Player.quantityMode by enumVarBit<QuantityMode>("varbit.bank_quantity_type")
var Player.fillerMode by enumVarBit<BankFillerMode>("varbit.bank_fillermode")
var Player.tabDisplay by enumVarBit<TabDisplayMode>(bank_varbits.tab_display)

val GameTestScope.objTypes: Map<Int, ItemServerType>
    get() = ServerCacheManager.getItems()

fun GameTestScope.firstItemServerType(predicate: (ItemServerType) -> Boolean): ItemServerType =
    firstObjType(predicate)

fun GameTestState.bank(player: Player): Inventory = player.invMap.getOrPut("inv.bank")

fun GameTestState.runBankTest(
    vararg extraScripts: KClass<out PluginScript>,
    testBody: GameTestScope.() -> Unit,
) {
    runInjectedGameTest(
        AttackStyles::class,
        object : AbstractModule() {
            override fun configure() {
                bind(AttackStyles::class.java).`in`(Scopes.SINGLETON)
            }
        },
        BankInvScript::class,
        BankOpenScript::class,
        BankSettingsScript::class,
        WeaponAttackStylesScript::class,
        *extraScripts,
    ) { testBody() }
}

fun GameTestScope.bank(player: Player): Inventory = player.invMap.getOrPut("inv.bank")

fun GameTestScope.openBank(player: Player): Inventory {
    val bank = bank(player)
    player.bankCapacity = BankConstants.default_capacity
    player.openBank(eventBus)
    return bank
}

fun BankTab.occupiedSpace(player: Player): Int {
    return player.vars[sizeVarBit]
}
