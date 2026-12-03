package org.rsmod.content.slayer.core

import org.rsmod.api.table.slayer.SlayerAreaRow
import org.rsmod.api.table.slayer.SlayerMasterTaskRow
import org.rsmod.api.table.slayer.SlayerUnlockRow

sealed interface MasterTask {
    val taskId: Int
    val taskName: String
    val weight: Int
    val minAmount: Int
    val maxAmount: Int
    val areas: List<SlayerAreaRow>
    val taskUnlock: SlayerUnlockRow?
    val modifier: List<Int>
}

class UpstreamMasterTask(val row: SlayerMasterTaskRow) : MasterTask {
    override val taskId: Int get() = row.task.id
    override val taskName: String get() = row.task.nameUppercase
    override val weight: Int get() = row.weight
    override val minAmount: Int get() = row.minAmount
    override val maxAmount: Int get() = row.maxAmount
    override val areas: List<SlayerAreaRow> get() = row.areas
    override val taskUnlock: SlayerUnlockRow? get() = row.taskUnlock
    override val modifier: List<Int> get() = row.modifier
}

class DodianMasterTask(val entry: DodianTask) : MasterTask {
    override val taskId: Int get() = entry.taskId
    override val taskName: String get() = entry.name
    override val weight: Int get() = entry.weight
    override val minAmount: Int get() = entry.minAmount
    override val maxAmount: Int get() = entry.maxAmount
    override val areas: List<SlayerAreaRow> get() = emptyList()
    override val taskUnlock: SlayerUnlockRow? get() = null
    override val modifier: List<Int> get() = emptyList()
}
