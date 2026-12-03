package org.rsmod.content.slayer.core

import kotlin.random.Random

data class DodianTask(
    val masterId: Int,
    val taskId: Int,
    val name: String,
    val weight: Int,
    val minLevel: Int,
    val maxLevel: Int,
    val minAmount: Int,
    val maxAmount: Int,
    val requires: String? = null,
    val forbids: List<String> = emptyList(),
    val anyCombatMagicRanged: Int? = null,
)

class DodianCandidate(
    val slayer: Int,
    val combat: Int,
    val magic: Int,
    val ranged: Int,
    val lastTaskId: Int,
    val blockedTaskIds: Set<Int>,
    val holds: (String) -> Boolean,
)

object DodianTaskList {

    fun eligible(tasks: List<DodianTask>, who: DodianCandidate): List<DodianTask> =
        tasks.filter { isEligible(it, who) && it.taskId != who.lastTaskId }

    fun isEligible(task: DodianTask, who: DodianCandidate): Boolean {
        if (task.taskId in who.blockedTaskIds) return false
        if (who.slayer !in task.minLevel..task.maxLevel) return false
        task.requires?.let { if (!who.holds(it)) return false }
        if (task.forbids.any(who.holds)) return false
        task.anyCombatMagicRanged?.let { min ->
            if (maxOf(who.combat, who.magic, who.ranged) < min) return false
        }
        return true
    }

    fun roll(tasks: List<DodianTask>, who: DodianCandidate, random: Random): DodianTask? {
        val pool = eligible(tasks, who)
        val total = pool.sumOf { it.weight.coerceAtLeast(0) }
        if (total <= 0) return null
        var roll = random.nextInt(total)
        for (task in pool) {
            roll -= task.weight.coerceAtLeast(0)
            if (roll < 0) return task
        }
        return null
    }

    fun rollAmount(task: DodianTask, random: Random): Int =
        random.nextInt(task.minAmount, task.maxAmount + 1)
}
