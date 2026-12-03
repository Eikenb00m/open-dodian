package org.rsmod.content.skills.prayer

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.firemakingLvl
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onOpLocU
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.api.table.prayer.SkillPrayerRow
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * Dodian's bone offering: bones used on an ordinary altar are sacrificed one at a time, every
 * three ticks, for their burying xp times a multiplier of 2 plus (Firemaking level + 1)%.
 */
class DodianAltarEvents @Inject constructor(private val worldRepo: WorldRepository) :
    PluginScript() {
    override fun ScriptContext.startup() {
        for (bone in PrayerBuryEvents.bones.filterNot { it.ashes }) {
            onOpLocU(ALTAR, bone.item.internalName) { startOffering(Offering(bone, it.vis)) }
        }
        onPlayerQueueWithArgs(OFFER_QUEUE) { offer(it.args) }
    }

    private fun ProtectedAccess.startOffering(offering: Offering) {
        if (!canOffer(offering)) return
        stopAction()
        weakQueue(OFFER_QUEUE, 1, offering)
    }

    private fun ProtectedAccess.offer(offering: Offering) {
        if (!canOffer(offering)) return
        val bone = offering.bone.item
        if (invDel(inv, bone.internalName).failure) return
        anim(SACRIFICE_SEQ)
        spotanimMap(worldRepo, SACRIFICE_SPOTANIM, offering.altar.coords)
        val multiplier = BASE_MULTIPLIER + (player.firemakingLvl + 1) / 100.0
        statAdvance(PRAYER, offering.bone.exp * multiplier)
        val percent = (multiplier * 100).toInt()
        mes("You sacrifice the ${bone.name.lowercase()} and your multiplier was $multiplier ($percent%)")
        weakQueue(OFFER_QUEUE, OFFER_TICKS, offering)
    }

    private fun ProtectedAccess.canOffer(offering: Offering): Boolean =
        inv.count(offering.bone.item.internalName) > 0 && isWithinDistance(offering.altar, 1)

    private data class Offering(val bone: SkillPrayerRow, val altar: BoundLocInfo)

    private companion object {
        const val ALTAR = "loc.altar"
        const val OFFER_QUEUE = "queue.prayer_dodian_altar_offer"
        const val PRAYER = "stat.prayer"
        const val SACRIFICE_SEQ = "seq.human_bone_sacrifice"
        const val SACRIFICE_SPOTANIM = "spotanim.poh_bone_sacrifice"
        const val BASE_MULTIPLIER = 2.0
        const val OFFER_TICKS = 3
    }
}
