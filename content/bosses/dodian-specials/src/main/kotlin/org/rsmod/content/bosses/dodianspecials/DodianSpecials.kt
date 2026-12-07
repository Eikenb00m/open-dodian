package org.rsmod.content.bosses.dodianspecials

enum class StrikeStyle {
    Magic,
    Ranged,
    Dragonfire,
}

enum class BoostStat {
    Attack,
    Strength,
    Defence,
    Ranged,
    Magic,
}

data class Strike(
    val oneIn: Int,
    val style: StrikeStyle,
    val anim: String,
    val spotanim: String,
    val percentOfMelee: Int = 100,
    val snareTicks: Int = 0,
    val impactHeight: Int = 100,
)

data class Boost(
    val oneIn: Int,
    val shout: String,
    val anim: String,
    val amount: Int,
    val watched: BoostStat,
    val stats: List<BoostStat>,
)

data class Special(val npc: String, val boost: Boost? = null, val strike: Strike? = null)

object DodianSpecials {
    const val ABYSSAL_GUARDIAN = "npc.abyssal_pyramid"
    const val ICE_QUEEN = "npc.ice_queen"
    const val BLACK_DEMON = "npc.grandtree_blackdemon"
    const val UNGADULU = "npc.ungadulu_good"
    const val DAGANNOTH_PRIME = "npc.dagcave_magic_boss"
    const val NECHRYAEL = "npc.slayer_nechryael"
    const val MITHRIL_DRAGON = "npc.brut_mithril_dragon"

    const val MITHRIL_FIRE_MAX_HIT = 50
    const val FIRE_PROJECTILE = "projanim.dragonfire"
    const val FIRE_SPOTANIM = "spotanim.dragon_ranged_fire_attack"
    const val STRIKE_HIT_DELAY = 1

    private val ABYSSAL_GUARDIAN_STRIKE =
        Strike(
            oneIn = 5,
            style = StrikeStyle.Magic,
            anim = "seq.abyssal_pyramid_ranged_attack",
            spotanim = "spotanim.ibanblast_impact",
            percentOfMelee = 365,
        )

    private val ICE_QUEEN_STRIKE =
        Strike(
            oneIn = 6,
            style = StrikeStyle.Magic,
            anim = "seq.zaros_vertical_casting",
            spotanim = "spotanim.ice_barrage_impact",
            percentOfMelee = 220,
            impactHeight = 0,
        )

    private val BLACK_DEMON_STRIKE =
        Strike(
            oneIn = 6,
            style = StrikeStyle.Magic,
            anim = "seq.demon_casting",
            spotanim = "spotanim.shadow_blitz_impact",
            percentOfMelee = 165,
        )

    private val UNGADULU_STRIKE =
        Strike(
            oneIn = 4,
            style = StrikeStyle.Ranged,
            anim = "seq.zaros_casting",
            spotanim = "spotanim.snare_impact",
            snareTicks = 5,
        )

    private val PRIME_STRIKE =
        Strike(
            oneIn = 5,
            style = StrikeStyle.Ranged,
            anim = "seq.dagannoth_meganoth_attack_range",
            spotanim = "spotanim.dagannoth_arrow_spotanim_hit",
        )

    private val PRIME_BOOST =
        Boost(
            oneIn = 5,
            shout = "Rawr!",
            anim = "seq.dagannoth_meganoth_attack_mage",
            amount = 60,
            watched = BoostStat.Ranged,
            stats = listOf(BoostStat.Attack, BoostStat.Ranged),
        )

    private val NECHRYAEL_BOOST =
        Boost(
            oneIn = 6,
            shout = "I HAVE AWAKEN!",
            anim = "seq.demons_bringdead",
            amount = 40,
            watched = BoostStat.Defence,
            stats = listOf(BoostStat.Defence, BoostStat.Attack, BoostStat.Strength),
        )

    private val MITHRIL_STRIKE =
        Strike(
            oneIn = 6,
            style = StrikeStyle.Dragonfire,
            anim = "seq.dragon_firebreath_all_attack",
            spotanim = FIRE_SPOTANIM,
        )

    val ALL: List<Special> =
        listOf(
            Special(ABYSSAL_GUARDIAN, strike = ABYSSAL_GUARDIAN_STRIKE),
            Special(ICE_QUEEN, strike = ICE_QUEEN_STRIKE),
            Special(BLACK_DEMON, strike = BLACK_DEMON_STRIKE),
            Special(UNGADULU, strike = UNGADULU_STRIKE),
            Special(DAGANNOTH_PRIME, boost = PRIME_BOOST, strike = PRIME_STRIKE),
            Special(NECHRYAEL, boost = NECHRYAEL_BOOST),
            Special(MITHRIL_DRAGON, strike = MITHRIL_STRIKE),
        )

    fun triggers(oneIn: Int, roll: (maxExclusive: Int) -> Int): Boolean = roll(oneIn) == 0

    /** A boost only fires while the bonus left on the watched stat is at or under half of it. */
    fun boostDue(boost: Boost, currentBonus: Int): Boolean = currentBonus <= boost.amount / 2

    fun boostedLevel(base: Int, boost: Boost): Int = base + boost.amount

    fun strikeCeiling(meleeMaxHit: Int, strike: Strike): Int =
        meleeMaxHit * strike.percentOfMelee / 100
}
