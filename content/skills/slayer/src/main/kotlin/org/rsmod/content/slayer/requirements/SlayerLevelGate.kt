package org.rsmod.content.slayer.requirements

import dev.openrune.types.NpcServerType
import dev.openrune.types.SlayerTaskKey
import jakarta.inject.Inject
import org.rsmod.api.config.SlayerTaskCredit
import org.rsmod.api.config.refs.BaseParams
import org.rsmod.api.death.NpcAttackValidateHook
import org.rsmod.api.death.NpcAttackValidateResult
import org.rsmod.api.enums.DodianSlayerEnums.dodian_slayer_attack_levels
import org.rsmod.api.player.stat.slayerLvl
import org.rsmod.api.table.slayer.SlayerTaskRow
import org.rsmod.api.table.slayer.SlayerTaskSublistRow
import org.rsmod.content.slayer.core.DodianTask
import org.rsmod.content.slayer.core.DodianTaskRows
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

internal object SlayerLevelGate {
    const val MESSAGE = "You need a higher Slayer level to know how to wound this monster."

    private const val NO_REQUIREMENT = 1
    private const val SLAYER_STAT = "stat.slayer"

    private val levelByKey: Map<Int, Int> = buildMap {
        for (task in SlayerTaskRow.all()) {
            if (task.id > 0) put(task.id, slayerLevel(task))
        }
        for (boss in SlayerTaskSublistRow.all()) {
            put(SlayerTaskKey.of(SlayerTaskKey.BOSS_TASK_ID, boss.taskSubtableId), slayerLevel(boss.task))
        }
    }

    private val dodianLevelByNpc: Map<Int, Int> by lazy {
        dodian_slayer_attack_levels.backing.entries
            .mapNotNull { (npc, level) -> level?.let { npc.id to it } }
            .toMap()
    }

    private val dodianLevelByKey: Map<Int, Int> by lazy { dodianTaskLevels(DodianTaskRows.all) }

    fun dodianTaskLevels(tasks: List<DodianTask>): Map<Int, Int> =
        tasks.groupBy(DodianTask::taskId).mapValues { (_, rows) -> rows.minOf(DodianTask::minLevel) }

    fun required(npc: Npc): Int = required(npc.visType) ?: required(npc.type) ?: NO_REQUIREMENT

    fun required(type: NpcServerType): Int? {
        dodianLevelByNpc[type.id]?.let { return it }
        val keys = SlayerTaskCredit.keys(type)
        val osrs = type.paramOrNull(BaseParams.slayer_level) ?: keys.mapNotNull(levelByKey::get).maxOrNull()
        val dodian = keys.mapNotNull(dodianLevelByKey::get).minOrNull()
        return if (osrs != null && dodian != null) minOf(osrs, dodian) else osrs
    }

    fun verdict(slayerLevel: Int, required: Int): NpcAttackValidateResult =
        if (slayerLevel >= required) {
            NpcAttackValidateResult.Pass
        } else {
            NpcAttackValidateResult.Deny(MESSAGE)
        }

    private fun slayerLevel(task: SlayerTaskRow): Int =
        task.minStatRequirementAll
            .filter { (_, stat) -> stat.internalName == SLAYER_STAT }
            .maxOfOrNull { (level, _) -> level } ?: NO_REQUIREMENT
}

internal class SlayerLevelAttackHook @Inject constructor() : NpcAttackValidateHook {
    override fun validate(player: Player, npc: Npc): NpcAttackValidateResult =
        SlayerLevelGate.verdict(player.slayerLvl, SlayerLevelGate.required(npc))
}
