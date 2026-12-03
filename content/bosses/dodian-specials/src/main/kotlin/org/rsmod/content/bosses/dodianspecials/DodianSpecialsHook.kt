package org.rsmod.content.bosses.dodianspecials

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SpotanimType
import jakarta.inject.Inject
import org.rsmod.api.combat.commons.CombatEffects
import org.rsmod.api.combat.commons.DragonfireProtection
import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.combat.commons.player.finishNpcHit
import org.rsmod.api.combat.formulas.MaxHitFormulae
import org.rsmod.api.player.hit.modifier.PlayerHitModifier
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitType

class DodianSpecialsHook
@Inject
constructor(
    private val random: GameRandom,
    private val maxHits: MaxHitFormulae,
    private val hitModifier: PlayerHitModifier,
    private val worldRepo: WorldRepository,
) : NpcAttackHook {
    private val specials: Map<Int, Special> by lazy {
        DodianSpecials.ALL.associateBy { it.npc.asRSCM(RSCMType.NPC) }
    }

    override fun onAttack(npc: Npc, target: Player) = Unit

    override fun replacesAttack(npc: Npc, target: Player): Boolean {
        val special = specials[npc.id] ?: return false
        val boost = special.boost
        if (boost != null && tryBoost(npc, boost)) return true
        val strike = special.strike ?: return false
        if (!DodianSpecials.triggers(strike.oneIn) { random.of(it) }) return false
        strike(npc, target, strike)
        return true
    }

    private fun tryBoost(npc: Npc, boost: Boost): Boolean {
        if (!DodianSpecials.triggers(boost.oneIn) { random.of(it) }) return false
        if (!DodianSpecials.boostDue(boost, npc.bonus(boost.watched))) return false
        npc.say(boost.shout)
        npc.anim(boost.anim)
        for (stat in boost.stats) {
            npc.setLevel(stat, DodianSpecials.boostedLevel(npc.baseLevel(stat), boost))
        }
        npc.actionDelay += 1
        return true
    }

    private fun strike(npc: Npc, target: Player, strike: Strike) {
        npc.anim(strike.anim)
        when (strike.style) {
            StrikeStyle.Dragonfire -> dragonfire(npc, target, strike)
            StrikeStyle.Magic,
            StrikeStyle.Ranged -> {
                target.spotanim(strike.spotanim, height = IMPACT_HEIGHT)
                val ceiling = DodianSpecials.strikeCeiling(npc.meleeMaxHit(target), strike)
                val hitType =
                    if (strike.style == StrikeStyle.Magic) HitType.Magic else HitType.Ranged
                val damage = random.of(0..ceiling)
                target.finishNpcHit(
                    npc,
                    DodianSpecials.STRIKE_HIT_DELAY,
                    hitType,
                    damage,
                    hitModifier,
                )
                if (strike.snareTicks > 0) CombatEffects.freeze(target, strike.snareTicks)
            }
        }
    }

    private fun dragonfire(npc: Npc, target: Player, strike: Strike) {
        val spotanim = SpotanimType(strike.spotanim.asRSCM(RSCMType.SPOTANIM))
        val proj = worldRepo.projAnim(npc, target, spotanim, DodianSpecials.FIRE_PROJECTILE)
        val cap =
            DragonfireProtection.resolveMaxHit(
                target,
                DragonfireProtection.DragonfireType.Metal,
                DodianSpecials.MITHRIL_FIRE_MAX_HIT,
            )
        val damage = if (cap <= 0) 0 else random.of(0..cap)
        target.finishNpcHit(npc, proj.serverCycles, HitType.Magic, damage, hitModifier)
    }

    private fun Npc.meleeMaxHit(target: Player): Int = maxHits.getMeleeMaxHit(this, target, null)

    private fun Npc.bonus(stat: BoostStat): Int = level(stat) - baseLevel(stat)

    private fun Npc.level(stat: BoostStat): Int =
        when (stat) {
            BoostStat.Attack -> attackLvl
            BoostStat.Strength -> strengthLvl
            BoostStat.Defence -> defenceLvl
            BoostStat.Ranged -> rangedLvl
            BoostStat.Magic -> magicLvl
        }

    private fun Npc.setLevel(stat: BoostStat, value: Int) {
        when (stat) {
            BoostStat.Attack -> attackLvl = value
            BoostStat.Strength -> strengthLvl = value
            BoostStat.Defence -> defenceLvl = value
            BoostStat.Ranged -> rangedLvl = value
            BoostStat.Magic -> magicLvl = value
        }
    }

    private fun Npc.baseLevel(stat: BoostStat): Int =
        when (stat) {
            BoostStat.Attack -> baseAttackLvl
            BoostStat.Strength -> baseStrengthLvl
            BoostStat.Defence -> baseDefenceLvl
            BoostStat.Ranged -> baseRangedLvl
            BoostStat.Magic -> baseMagicLvl
        }

    private companion object {
        const val IMPACT_HEIGHT = 100
    }
}
