package org.rsmod.content.bosses.jad

import jakarta.inject.Inject
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.spec.Effect

class Jad @Inject constructor(deps: BossDeps) : BossPluginScript(deps) {
    override val spec =
        boss(JadFight.NPC) {
            stats(attackRate = JadFight.ATTACK_RATE)

            val everyone = AllInRadius(radius = JadFight.RADIUS)
            val damage = Accuracy(on = Roll(0..JadFight.MAX_HIT))

            val melee =
                ability("melee") {
                    anim("seq.lordmagmus_attack")
                    include(onEach(everyone, Effect.Hit(damage = damage, type = Melee)))
                }

            val magic =
                ability("magic") {
                    anim("seq.lordmagmus_fire")
                    include(
                        onEach(
                            everyone,
                            Effect.Projectile(
                                spotanim = "spotanim.tzhaar_fire_spit_travel",
                                impact = "spotanim.tzhaar_fire_spit_end_travel",
                                hit = Effect.Hit(damage = damage, type = Magic),
                            ),
                        )
                    )
                }

            val ranged =
                ability("ranged") {
                    anim("seq.lordmagmus_smash")
                    include(
                        onEach(
                            everyone,
                            Effect.Hit(
                                damage = damage,
                                type = Ranged,
                                delay = 3,
                                spotanim = "spotanim.tzhaar_rock_smash",
                            ),
                        )
                    )
                }

            phase("combat") {
                weightedSelectorRandom {
                    +random(melee, weight = JadFight.MELEE_WEIGHT, requires = WithinMeleeRange)
                    +random(magic, weight = JadFight.MAGIC_WEIGHT)
                    +random(ranged, weight = JadFight.RANGED_WEIGHT)
                }
            }
        }
}
