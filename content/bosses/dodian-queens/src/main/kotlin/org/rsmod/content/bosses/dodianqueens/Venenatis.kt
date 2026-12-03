package org.rsmod.content.bosses.dodianqueens

import jakarta.inject.Inject
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.spec.Condition
import org.rsmod.api.bosses.spec.Effect
import org.rsmod.api.bosses.spec.ProjectileConfig
import org.rsmod.api.bosses.spec.TargetExpr
import org.rsmod.plugin.scripts.ScriptContext

class DodianVenenatis @Inject constructor(deps: BossDeps) : BossPluginScript(deps) {
    private val second = SecondTargets(deps)

    override val spec =
        boss(QueenStyle.VENENATIS) {
            stats(attackRate = ATTACK_RATE)

            val melee =
                ability("melee") {
                    anim("seq.npc_venenatis_melee_01")
                    hit {
                        damage(Accuracy(Roll(0..MELEE_MAX_HIT), meleeAttackType = MeleeAttackType.Crush))
                        type(Melee)
                    }
                    include(
                        whenever(
                            second.exists,
                            Effect.Hit(
                                target = second.players,
                                damage = Accuracy(Roll(0..MELEE_MAX_HIT), meleeAttackType = MeleeAttackType.Crush),
                                type = Melee,
                            ),
                        )
                    )
                }

            val magic =
                ability("magic") {
                    anim("seq.npc_venenatis_magic_01")
                    include(wave(TargetExpr.CurrentTarget, hit = true))
                    include(
                        whenever(
                            second.exists,
                            sequence(
                                wave(second.tile, hit = false),
                                Effect.Hit(
                                    target = second.players,
                                    damage = Accuracy(Roll(0..MAGIC_MAX_HIT)),
                                    type = Magic,
                                    delay = SECOND_HIT_DELAY,
                                    spotanim = "spotanim.earthwave_impact",
                                ),
                            ),
                        )
                    )
                }

            phase(PHASE_FIGHT) {
                weightedSelectorRandom {
                    +random(melee, weight = 1, requires = WithinMeleeRange)
                    +random(magic, weight = 5)
                }
            }
        }

    private fun wave(at: TargetExpr.Single, hit: Boolean): Effect =
        Effect.Projectile(
            spotanim = "spotanim.earthwave_travel",
            config = WAVE_PROJECTILE,
            target = at,
            launch = "spotanim.earthwave_casting",
            hit =
                if (hit) {
                    Effect.Hit(
                        damage = Accuracy(Roll(0..MAGIC_MAX_HIT)),
                        type = Magic,
                        spotanim = "spotanim.earthwave_impact",
                    )
                } else {
                    null
                },
        )

    override fun ScriptContext.startup() {
        BossCombat.register(this, spec, deps)
    }

    private companion object {
        const val PHASE_FIGHT = "fight"
        const val ATTACK_RATE = 4
        const val MELEE_MAX_HIT = 18
        const val MAGIC_MAX_HIT = 45
        const val SECOND_HIT_DELAY = 2

        val WAVE_PROJECTILE =
            ProjectileConfig(
                startHeight = 150,
                endHeight = 31,
                startDelay = 25,
                travelTime = 0,
                angle = 14,
                progress = 48,
                stepMultiplier = 5,
            )
    }
}
