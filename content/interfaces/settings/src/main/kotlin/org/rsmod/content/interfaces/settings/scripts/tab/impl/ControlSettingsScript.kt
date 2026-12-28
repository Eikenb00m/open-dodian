package org.rsmod.content.interfaces.settings.scripts.tab.impl

import jakarta.inject.Inject
import org.rsmod.api.config.constants
import org.rsmod.api.player.ironman.IronmanActivity
import org.rsmod.api.player.ironman.IronmanRestrictions
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.player.vars.resyncVar
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.table.SettingsConfigsRow
import org.rsmod.content.interfaces.settings.scripts.SettingUtils
import org.rsmod.content.interfaces.settings.scripts.Settings
import org.rsmod.content.interfaces.settings.scripts.varValue
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class ControlSettingsScript
@Inject
constructor(private val protectedAccess: ProtectedAccessLauncher) : PluginScript() {

    private var Player.pohTeleportOutside by intVarBit("varbit.poh_tele_toggle")
    private var Player.pohDefaultBuildMode by intVarBit("varbit.poh_teleport_building_mode")
    private var Player.pohDoorsOption by intVarBit("varbit.poh_doors_option")

    override fun ScriptContext.startup() {
        onIfOverlayButton("component.settings_side:skull_prevention") { player.toggleSkullPrevention() }

        onIfOverlayButton("component.settings_side:attack_priority_player_buttons") {
            player.selectPlayerPriority(it.comsub)
        }

        onIfOverlayButton("component.settings_side:attack_priority_npc_buttons") {
            player.selectNpcPriority(it.comsub)
        }

        onIfOverlayButton("component.settings_side:acceptaid") { player.toggleAcceptAid() }
        onIfOverlayButton("component.settings_side:houseoptions") { player.selectHouseOptions() }
        onIfOverlayButton("component.settings_side:bondoptions") { player.selectBondPouch() }

        onIfModalButton("component.poh_options:tele_on") { player.pohTeleportOutside = 0 }
        onIfModalButton("component.poh_options:tele_off") { player.pohTeleportOutside = 1 }
        onIfModalButton("component.poh_options:default_build_mode_on") {
            player.pohDefaultBuildMode = 1
        }
        onIfModalButton("component.poh_options:default_build_mode_off") {
            player.pohDefaultBuildMode = 0
            player.resyncVar("varbit.poh_tele_toggle")
        }
        for (component in POH_DOORS_CLOSED) {
            onIfModalButton(component) { player.pohDoorsOption = 0 }
        }
        for (component in POH_DOORS_OPEN) {
            onIfModalButton(component) { player.pohDoorsOption = 1 }
        }
        for (component in POH_DOORS_NONE) {
            onIfModalButton(component) { player.pohDoorsOption = 2 }
        }
        for (component in POH_BUILD_MODE) {
            onIfModalButton(component) { mes("You can only change building mode inside your own house.") }
        }
        onIfModalButton("component.poh_options:viewer") { mes("You do not own a house.") }
        onIfModalButton("component.poh_options:expel_guests") { mes("You are not in your own house.") }
        onIfModalButton("component.poh_options:leave_house") { mes("You are not in a house.") }
        onIfModalButton("component.poh_options:call_servant") { mes("You do not have a servant.") }

        for (component in BOND_BUTTONS) {
            onIfModalButton(component) { mes("Bonds are not available.") }
        }
    }

    private fun Player.toggleSkullPrevention() {
        val row = SettingsConfigsRow.all().find { it.settingId == 206 }
        row?.varValue?.let {
            VarPlayerIntMapSetter.toggle(this, it)
        }
    }

    private fun Player.selectPlayerPriority(comsub: Int) {
        val setting = Settings.getSetting(55)
        // UNVERIFIED: Player attack-option clicks (fork live test).
        SettingUtils.setDropdown(this, comsub - 1, setting)
    }

    private fun Player.selectNpcPriority(comsub: Int) {
        val setting = Settings.getSetting(56)
        SettingUtils.setDropdown(this, comsub - 1, setting)
    }

    private fun Player.toggleAcceptAid() {
        if (IronmanRestrictions.block(this, IronmanActivity.ACCEPT_AID)) {
            return
        }
        val row = SettingsConfigsRow.all().find { it.settingId == 59 }
        row?.varValue?.let {
            VarPlayerIntMapSetter.toggle(this, it)
        }
    }

    private fun Player.selectHouseOptions() {
        protectedAccess.launch(this) { ifOpenSide("interface.poh_options") }
    }

    private fun Player.selectBondPouch() {
        val opened = protectedAccess.launch(this) { ifOpenMainModal("interface.bond_main", -1, -2) }
        if (!opened) {
            mes(constants.dm_busy)
        }
    }

    private companion object {
        val POH_DOORS_CLOSED =
            listOf("component.poh_options:icon_doors_closed", "component.poh_options:doors_closed")
        val POH_DOORS_OPEN =
            listOf("component.poh_options:icon_doors_open", "component.poh_options:doors_open")
        val POH_DOORS_NONE =
            listOf("component.poh_options:icon_doors_none", "component.poh_options:doors_none")
        val POH_BUILD_MODE =
            listOf("component.poh_options:build_mode_on", "component.poh_options:build_mode_off")

        val BOND_BUTTONS =
            listOf(
                "component.bond_main:bond_pouch_top",
                "component.bond_main:bond_store",
                "component.bond_main:bond_pouch_body",
                "component.bond_main:membership_store",
                "component.bond_main:package_00",
                "component.bond_main:package_01",
                "component.bond_main:package_02",
                "component.bond_main:package_03",
                "component.bond_main:package_04",
                "component.bond_main:package_05",
                "component.bond_main:package_06",
                "component.bond_main:package_07",
                "component.bond_main:package_08",
                "component.bond_main:package_09",
                "component.bond_main:package_10",
                "component.bond_main:package_11",
                "component.bond_main:package_12",
                "component.bond_main:package_13",
                "component.bond_main:package_14",
            )
    }
}
