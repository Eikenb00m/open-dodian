package org.rsmod.content.slayer.requirements

import jakarta.inject.Inject
import org.rsmod.api.death.NpcAttackValidateHook
import org.rsmod.api.death.NpcAttackValidateResult
import org.rsmod.api.enums.DodianSlayerEnums.dodian_slayer_only_npcs
import org.rsmod.content.other.dodiankeys.KeyedNpcs
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

internal object SlayerTaskOnlyGate {
    const val MESSAGE = "You need a slayer task to kill this monster."

    private const val MUMMIES_TASK = 202

    private val taskByNpc: Map<Int, Int> by lazy {
        dodian_slayer_only_npcs.backing.entries
            .mapNotNull { (npc, task) -> task?.let { npc.id to it } }
            .toMap()
    }

    fun requiredTask(npcId: Int): Int? = taskByNpc[npcId]

    fun verdict(
        requiredTask: Int?,
        playerTask: Int,
        remaining: Int,
        at: CoordGrid,
    ): NpcAttackValidateResult {
        if (requiredTask == null) return NpcAttackValidateResult.Pass
        if (requiredTask == MUMMIES_TASK && KeyedNpcs.inKeyDungeon(at)) {
            return NpcAttackValidateResult.Pass
        }
        if (playerTask == requiredTask && remaining > 0) return NpcAttackValidateResult.Pass
        return NpcAttackValidateResult.Deny(MESSAGE)
    }
}

internal class SlayerTaskOnlyAttackHook @Inject constructor() : NpcAttackValidateHook {
    override fun validate(player: Player, npc: Npc): NpcAttackValidateResult =
        SlayerTaskOnlyGate.verdict(
            SlayerTaskOnlyGate.requiredTask(npc.visType.id) ?: SlayerTaskOnlyGate.requiredTask(npc.id),
            player.vars["varp.slayer_target"],
            player.vars["varp.slayer_count"],
            npc.coords,
        )
}
