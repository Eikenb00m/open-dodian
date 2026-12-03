package org.rsmod.content.bosses.keydungeon

import jakarta.inject.Inject
import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.combat.commons.player.finishNpcHit
import org.rsmod.api.combat.formulas.MaxHitFormulae
import org.rsmod.api.npc.heal
import org.rsmod.api.player.hit.modifier.PlayerHitModifier
import org.rsmod.api.random.GameRandom
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitType

class KeyDungeonAttackHook
@Inject
constructor(
    private val random: GameRandom,
    private val maxHits: MaxHitFormulae,
    private val hitModifier: PlayerHitModifier,
) : NpcAttackHook {
    override fun onAttack(npc: Npc, target: Player) = Unit

    override fun replacesAttack(npc: Npc, target: Player): Boolean =
        when {
            npc.type.isType(KeyDungeonBoss.SAN_TOJALON) -> sanTojalonBoost(npc)
            npc.type.isType(KeyDungeonBoss.BLACK_KNIGHT_TITAN) -> blackKnightTitanBoost(npc)
            npc.type.isType(KeyDungeonBoss.JUNGLE_DEMON) -> jungleDemonMagic(npc, target)
            else -> false
        }

    private fun sanTojalonBoost(npc: Npc): Boolean {
        if (!KeyDungeonBoss.boostTriggers(npc.attackLvl, npc.baseAttackLvl, random::of)) {
            return false
        }
        npc.say(KeyDungeonBoss.SAN_TOJALON_SHOUT)
        npc.attackLvl = KeyDungeonBoss.boosted(npc.attackLvl)
        npc.actionDelay += KeyDungeonBoss.BOOST_EXTRA_DELAY
        return true
    }

    private fun blackKnightTitanBoost(npc: Npc): Boolean {
        if (!KeyDungeonBoss.boostTriggers(npc.defenceLvl, npc.baseDefenceLvl, random::of)) {
            return false
        }
        npc.say(KeyDungeonBoss.BLACK_KNIGHT_TITAN_SHOUT)
        npc.defenceLvl = KeyDungeonBoss.boosted(npc.defenceLvl)
        npc.actionDelay += KeyDungeonBoss.BOOST_EXTRA_DELAY
        return true
    }

    private fun jungleDemonMagic(npc: Npc, target: Player): Boolean {
        if (!KeyDungeonBoss.magicTriggers(random::of)) return false
        val heals = KeyDungeonBoss.heals(random::of)
        val baseMaxHit = maxHits.getMeleeMaxHit(npc, target, null)
        val maxHit = KeyDungeonBoss.magicMaxHit(baseMaxHit, heals)
        val damage = random.of(0, maxHit)
        npc.anim(CAST_ANIM)
        target.spotanim(if (heals) HEAL_SPOT else HIT_SPOT)
        target.finishNpcHit(npc, CAST_HIT_DELAY, HitType.Magic, damage, hitModifier)
        val healed = KeyDungeonBoss.healAmount(damage, heals)
        if (healed > 0) npc.heal(healed)
        return true
    }

    private companion object {
        const val CAST_ANIM = "seq.demon_casting"
        const val HEAL_SPOT = "spotanim.spell_blood_barrage_impact"
        const val HIT_SPOT = "spotanim.zamorak_flame"
        const val CAST_HIT_DELAY = 2
    }
}
