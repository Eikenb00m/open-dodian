package org.rsmod.content.slayer.dialogue.masters

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.stat.slayerLvl
import org.rsmod.content.other.dodiankeys.DodianKeys
import org.rsmod.content.other.dodiankeys.holdsKey
import org.rsmod.content.slayer.core.DodianMasterTrades
import org.rsmod.content.slayer.core.SlayerTaskManager
import org.rsmod.content.slayer.dialogue.SlayerAssignmentDialogue.assignNewTask
import org.rsmod.content.slayer.dialogue.SlayerMasters
import org.rsmod.map.CoordGrid

object DodianMasterDialogue {
    private const val REQUIRED_LEVEL = 50
    private val WEST_ARDOUGNE = CoordGrid(2542, 3306, 0)

    suspend fun Dialogue.start(npcId: Int) {
        chatNpc(neutral, "Need help with your slayer assignment?")
        when (choice2("Yes please.", 1, "No thanks.", 2)) {
            1 -> mainMenu(npcId)
        }
    }

    suspend fun Dialogue.assignTask(npcId: Int) {
        if (!meetsRequirements(npcId)) {
            return
        }
        requestTask()
    }

    private suspend fun Dialogue.mainMenu(npcId: Int) {
        if (!meetsRequirements(npcId)) {
            return
        }
        val taskName = SlayerTaskManager.currentTaskName(access)
        val cancelLabel =
            if (taskName != null) "Cancel ${taskName.lowercase()} task" else "No task to skip"
        val upgradeOption = "I'd like to upgrade my ${upgradableLabel()}"
        when (
            choice4(
                "I'd like a task please",
                1,
                cancelLabel,
                2,
                upgradeOption,
                3,
                "Can you teleport me to west ardougne?",
                4,
                title = "What would you like to say?",
            )
        ) {
            1 -> requestTask()
            2 -> cancelTask()
            3 -> upgradeItem()
            4 -> {
                chatNpc(neutral, "Be careful out there!")
                access.telejump(WEST_ARDOUGNE)
            }
        }
    }

    private suspend fun Dialogue.meetsRequirements(npcId: Int): Boolean {
        val player = access.player
        if (npcId == SlayerMasters.Npc.duradel) {
            if (player.combatLevel < REQUIRED_LEVEL || player.slayerLvl < REQUIRED_LEVEL) {
                chatNpc(
                    neutral,
                    "You need $REQUIRED_LEVEL combat and slayer to be assign tasks from me!",
                )
                return false
            }
        }
        if (npcId == SlayerMasters.Npc.vannaka) {
            if (!player.holdsKey(DodianKeys.CRYSTAL) || player.slayerLvl < REQUIRED_LEVEL) {
                chatNpc(
                    neutral,
                    "You need a crystal key and $REQUIRED_LEVEL slayer to be assign tasks from me!",
                )
                return false
            }
        }
        return true
    }

    private suspend fun Dialogue.requestTask() {
        if (SlayerTaskManager.currentTaskName(access) != null) {
            chatNpc(neutral, "You already have a task!")
            return
        }
        assignNewTask(access.npcVisType(npc!!).internalName) { taskName, count ->
            chatNpc(
                neutral,
                "You must go out and kill $count $taskName. " +
                    "If you want a new task that's too bad. " +
                    "Visit Dodian.net for a slayer guide.",
            )
        }
    }

    private suspend fun Dialogue.cancelTask() {
        val taskName = SlayerTaskManager.currentTaskName(access)?.lowercase()
        if (taskName == null) {
            chatNpc(neutral, "You do not have a task currently. Talk to me to get one.")
            return
        }
        val cost =
            DodianMasterTrades.cancelCost(
                SlayerTaskManager.getCurrentAssignedMaster(access.player)?.masterId
            )
        chatNpc(neutral, "I can cancel your $taskName task for $cost coins.")
        val confirmed =
            choice2("Yes", true, "No", false, title = "Do you wish to cancel your $taskName task?")
        if (!confirmed) {
            return
        }
        if (DodianMasterTrades.cancelTask(access.player, cost)) {
            chatNpc(neutral, "I have now canceled your $taskName task!")
        } else {
            chatNpc(neutral, "You do not have enough coins to cancel your task!")
        }
    }

    private suspend fun Dialogue.upgradeItem() {
        val upgrade = DodianMasterTrades.upgradable(access.player)
        if (upgrade == null) {
            chatNpc(worried, "You do not have a black mask or a slayer helmet!")
            return
        }
        chatNpc(
            neutral,
            "Would you like to upgrade your ${upgrade.label}? " +
                "It will cost you 2 million gold pieces.",
        )
        val confirmed =
            choice2("Yes, please", true, "No, please", false, title = "Do you wish to upgrade?")
        if (!confirmed) {
            return
        }
        chatPlayer(neutral, "Yes, thank you.")
        if (DodianMasterTrades.upgrade(access.player)) {
            chatNpc(neutral, "Here is your imbued ${upgrade.label}.")
        } else {
            chatNpc(worried, "You do not have enough money!")
        }
    }

    private fun Dialogue.upgradableLabel(): String =
        DodianMasterTrades.upgradable(access.player)?.label ?: "black mask"
}
