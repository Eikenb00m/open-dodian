package org.rsmod.content.slayer.core

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.enums.DodianSlayerEnums
import org.rsmod.api.table.slayer.SlayerDodianTasksRow

object DodianTaskRows {

    val all: List<DodianTask> by lazy { SlayerDodianTasksRow.all().map(::toTask) }

    val streakBonuses: Map<Int, Int> by lazy {
        DodianSlayerEnums.dodian_slayer_streak_bonus.backing.entries
            .mapNotNull { (interval, factor) -> factor?.let { interval to it } }
            .toMap()
    }

    private fun toTask(row: SlayerDodianTasksRow) =
        DodianTask(
            masterId = row.masterId,
            taskId = row.task,
            name = row.name,
            weight = row.weight,
            minLevel = row.minLevel,
            maxLevel = row.maxLevel,
            minAmount = row.minAmount,
            maxAmount = row.maxAmount,
            requires = row.requiresObj?.let(::objName),
            forbids = row.forbidsObj.map(::objName),
            anyCombatMagicRanged = row.anyCombatMagicRanged,
        )

    private fun objName(obj: ItemServerType): String = RSCM.getReverseMapping(RSCMType.OBJ, obj.id)
}
