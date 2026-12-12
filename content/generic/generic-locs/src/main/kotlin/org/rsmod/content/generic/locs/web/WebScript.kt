package org.rsmod.content.generic.locs.web

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.combat.commons.CombatStance
import org.rsmod.api.combat.commons.fx.MeleeAnimationAndSound
import org.rsmod.api.combat.commons.types.AttackType
import org.rsmod.api.combat.weapon.types.AttackTypes
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.righthand
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.api.script.onOpLoc4
import org.rsmod.api.script.onOpLoc5
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.type.getOrNull
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WebScript
@Inject
constructor(private val locRepo: LocRepository, private val attackTypes: AttackTypes) :
    PluginScript() {
    override fun ScriptContext.startup() {
        for ((web, slashed) in WEBS) {
            val type = ServerCacheManager.getObject(web.asRSCM(RSCMType.LOC)) ?: continue
            val op = (1..5).firstOrNull { type.actions.getOpOrNull(it - 1).equals(SLASH, true) }
            op ?: continue
            bind(op, web) { slash(it, web, slashed) }
        }
    }

    private fun ScriptContext.bind(
        op: Int,
        loc: String,
        action: suspend ProtectedAccess.(BoundLocInfo) -> Unit,
    ) {
        when (op) {
            1 -> onOpLoc1(loc) { action(it.loc) }
            2 -> onOpLoc2(loc) { action(it.loc) }
            3 -> onOpLoc3(loc) { action(it.loc) }
            4 -> onOpLoc4(loc) { action(it.loc) }
            else -> onOpLoc5(loc) { action(it.loc) }
        }
    }

    private suspend fun ProtectedAccess.slash(
        loc: BoundLocInfo,
        web: String,
        slashed: String,
    ) {
        val tool = slashTool()
        if (tool == null) {
            mes("Only a sharp blade can cut through this sticky web.")
            return
        }
        arriveDelay()
        mes("You slash the web...")
        playSlashFx(tool)
        delay(SLASH_DELAY)
        if (random.of(SUCCESS_CHANCE_DENOMINATOR) != 0) {
            mes("You fail to cut through it.")
            return
        }
        mes("You slash the web apart.")
        locRepo.del(loc, Int.MAX_VALUE)
        locRepo.add(
            loc.coords,
            slashed,
            RESPAWN_TICKS,
            loc.angle,
            loc.shape,
            onDespawn = { locRepo.add(loc.coords, web, Int.MAX_VALUE, loc.angle, loc.shape) },
        )
    }

    private fun ProtectedAccess.slashTool(): SlashTool? {
        val weapon = getOrNull(player.righthand)
        val stance =
            (0..3).firstOrNull { attackTypes.resolve(weapon, it) == AttackType.Slash }
        if (weapon != null && stance != null) {
            return SlashTool(weapon, stance)
        }
        if (KNIFE !in player.inv) {
            return null
        }
        val knife = player.inv.filterNotNull { it.id == KNIFE.asRSCM(RSCMType.OBJ) }.firstOrNull()
        return getOrNull(knife)?.let { SlashTool(it, 0) }
    }

    private fun ProtectedAccess.playSlashFx(tool: SlashTool) {
        val fx = MeleeAnimationAndSound.from(CombatStance[tool.stance])
        val seq = tool.item.paramOrNull(fx.animParam)
        val synth = tool.item.paramOrNull(fx.soundParam)
        val seqName = seq?.let { RSCM.getReverseMapping(RSCMType.SEQ, it.id) } ?: fx.defaultAnim
        anim(seqName)
        if (synth != null) {
            player.soundSynth(synth)
        }
    }

    private class SlashTool(val item: ItemServerType, val stance: Int)

    private companion object {
        const val SLASH = "Slash"
        const val KNIFE = "obj.knife"
        const val RESPAWN_TICKS = 100
        const val SLASH_DELAY = 2
        const val SUCCESS_CHANCE_DENOMINATOR = 2

        val WEBS =
            mapOf(
                "loc.bigweb_slashable" to "loc.bigweb_slashed",
                "loc.bigweb_slashable_shape1" to "loc.bigweb_slashed_shape1",
            )
    }
}
