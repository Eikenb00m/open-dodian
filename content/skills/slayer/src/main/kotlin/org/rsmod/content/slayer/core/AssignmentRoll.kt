package org.rsmod.content.slayer.core

import org.rsmod.api.table.slayer.SlayerTaskSublistRow

sealed class AssignmentRoll {
    data class Boss(val masterTask: MasterTask, val boss: SlayerTaskSublistRow) :
        AssignmentRoll()

    data class Regular(val masterTask: MasterTask, val amount: Int) : AssignmentRoll()
}
