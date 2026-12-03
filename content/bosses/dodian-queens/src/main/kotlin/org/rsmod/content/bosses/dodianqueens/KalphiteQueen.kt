package org.rsmod.content.bosses.dodianqueens

import jakarta.inject.Inject
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.spec.Effect
import org.rsmod.api.bosses.spec.ProjectileConfig
import org.rsmod.api.bosses.spec.TargetExpr
import org.rsmod.plugin.scripts.ScriptContext

class DodianKalphiteQueen @Inject constructor(deps: BossDeps) : BossPluginScript(deps) {
    private val second = SecondTargets(deps)

    override val spec =
        boss(QueenStyle.KALPHITE_QUEEN) {
            stats(attackRate = ATTACK_RATE)

            val melee =
                ability("melee") {
                    anim("seq.kalphite_update_queen_jaws_attack")
                    hit {
                        damage(Accuracy(Roll(0..MELEE_MAX_HIT), meleeAttackType = MeleeAttackType.Slash))
                        type(Melee)
                    }
                    include(
                        whenever(
                            second.exists,
                            Effect.Hit(
                                target = second.players,
                                damage = Accuracy(Roll(0..MELEE_MAX_HIT), meleeAttackType = MeleeAttackType.Slash),
                                type = Melee,
                            ),
                        )
                    )
                }

            val ray =
                ability("ray") {
                    anim("seq.kalphite_update_queen_ranged_attack")
                    include(shot(TargetExpr.CurrentTarget, hit = true))
                    include(
                        whenever(
                            second.exists,
                            sequence(
                                shot(second.tile, hit = false),
                                Effect.Hit(
                                    target = second.players,
                                    damage = Accuracy(Roll(0..RAY_MAX_HIT)),
                                    type = Magic,
                                    delay = SECOND_HIT_DELAY,
                                    spotanim = "spotanim.kalphite_glow_impact",
                                ),
                            ),
                        )
                    )
                }

            phase(PHASE_FIGHT) {
                weightedSelectorRandom {
                    +random(melee, weight = 5, requires = WithinMeleeRange)
                    +random(ray, weight = 1)
                }
            }
        }

    private fun shot(at: TargetExpr.Single, hit: Boolean): Effect =
        Effect.Projectile(
            spotanim = "spotanim.kalphite_glow_travel",
            config = RAY_PROJECTILE,
            target = at,
            launch = "spotanim.kalphite_glow",
            hit =
                if (hit) {
                    Effect.Hit(
                        damage = Accuracy(Roll(0..RAY_MAX_HIT)),
                        type = Magic,
                        spotanim = "spotanim.kalphite_glow_impact",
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
        const val MELEE_MAX_HIT = 30
        const val RAY_MAX_HIT = 30
        const val SECOND_HIT_DELAY = 2

        val RAY_PROJECTILE =
            ProjectileConfig(
                startHeight = 90,
                endHeight = 31,
                startDelay = 25,
                travelTime = 0,
                angle = 14,
                progress = 48,
                stepMultiplier = 5,
            )
    }
}
