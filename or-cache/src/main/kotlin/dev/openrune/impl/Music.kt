package dev.openrune.impl

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

public const val Z_BIT_COUNT: Int = 14
public const val X_BIT_COUNT: Int = 14

public const val Z_BIT_OFFSET: Int = 0
public const val X_BIT_OFFSET: Int = Z_BIT_OFFSET + Z_BIT_COUNT

public const val Z_BIT_MASK: Int = (1 shl Z_BIT_COUNT) - 1
public const val X_BIT_MASK: Int = (1 shl X_BIT_COUNT) - 1
public const val LENGTH: Int = 64

fun packVertex(mx: Int, mz: Int, lx: Int, lz: Int): Int {
    require(mx in 0..X_BIT_MASK)
    require(mz in 0..Z_BIT_MASK)
    require(lx in 0..X_BIT_MASK)
    require(lz in 0..Z_BIT_MASK)

    val x = mx * LENGTH + lx
    val z = mz * LENGTH + lz

    require(x in 0..X_BIT_MASK)
    require(z in 0..Z_BIT_MASK)

    return ((x and X_BIT_MASK) shl X_BIT_OFFSET) or ((z and Z_BIT_MASK) shl Z_BIT_OFFSET)
}

object Music {

    fun musicModern() =
        dbTable("dbtable.music_modern", serverOnly = true) {
            column("area", 0, VarType.STRING)
            column("tracks", 1, VarType.DBROW)
            column("auto_script", 2, VarType.BOOLEAN)

            row("dbrow.music_modern_lumbridge") {
                column(0, "lumbridge")
                columnRSCM(
                    1,
                    "dbrow.music_autumn_voyage",
                    "dbrow.music_book_of_spells",
                    "dbrow.music_dream",
                    "dbrow.music_flute_salad",
                    "dbrow.music_harmony",
                    "dbrow.music_yesteryear",
                )
                column(2, true)
            }

            row("dbrow.music_modern_draynor") {
                column(0, "music_draynor")
                columnRSCM(
                    1,
                    "dbrow.music_start",
                    "dbrow.music_unknown_land",
                    "dbrow.music_wander",
                )
                column(2, true)
            }

            row("dbrow.music_modern_al_kharid") {
                column(0, "music_al_kharid")
                columnRSCM(
                    1,
                    "dbrow.music_al_kharid",
                    "dbrow.music_arabian",
                    "dbrow.music_arabian2",
                )
                column(2, true)
            }

            row("dbrow.music_modern_varrock") {
                column(0, "music_varrock")
                columnRSCM(
                    1,
                    "dbrow.music_adventure",
                    "dbrow.music_garden",
                    "dbrow.music_medieval",
                    "dbrow.music_spirit",
                )
                column(2, true)
            }

            row("dbrow.music_modern_falador") {
                column(0, "music_falador")
                columnRSCM(
                    1,
                    "dbrow.music_arrival",
                    "dbrow.music_fanfare",
                    "dbrow.music_workshop",
                )
                column(2, true)
            }

            row("dbrow.music_modern_south_falador") {
                column(0, "music_south_falador")
                columnRSCM(
                    1,
                    "dbrow.music_long_way_home",
                    "dbrow.music_miles_away",
                    "dbrow.music_nightfall",
                )
                column(2, true)
            }

            row("dbrow.music_modern_north_falador") {
                column(0, "music_north_falador")
                columnRSCM(
                    1,
                    "dbrow.music_lightness",
                    "dbrow.music_scape_soft",
                )
                column(2, true)
            }

            row("dbrow.music_modern_varrock_surroundings") {
                column(0, "music_varrock_surroundings")
                columnRSCM(
                    1,
                    "dbrow.music_doorways",
                    "dbrow.music_expanse",
                    "dbrow.music_greatness",
                    "dbrow.music_still_night",
                )
                column(2, true)
            }

            row("dbrow.music_modern_rimmington") {
                column(0, "music_rimmington")
                columnRSCM(
                    1,
                    "dbrow.music_attention",
                    "dbrow.music_emperor",
                )
                column(2, true)
            }

            row("dbrow.music_modern_wilderness") {
                column(0, "wilderness")
                columnRSCM(
                    1,
                    "dbrow.music_army_of_darkness",
                    "dbrow.music_close_quarters",
                    "dbrow.music_crystal_sword",
                    "dbrow.music_dangerous",
                    "dbrow.music_dark",
                    "dbrow.music_dead_can_dance",
                    "dbrow.music_deep_wildy",
                    "dbrow.music_everlasting_fire",
                    "dbrow.music_faithless",
                    "dbrow.music_forbidden",
                    "dbrow.music_inspiration",
                    "dbrow.music_moody",
                    "dbrow.music_regal",
                    "dbrow.music_scape_sad",
                    "dbrow.music_scape_wild",
                    "dbrow.music_shining",
                    "dbrow.music_troubled",
                    "dbrow.music_undercurrent",
                    "dbrow.music_underground",
                    "dbrow.music_venomous",
                    "dbrow.music_wild_isle",
                    "dbrow.music_wild_side",
                    "dbrow.music_wilderness",
                    "dbrow.music_wilderness2",
                    "dbrow.music_wilderness3",
                    "dbrow.music_wildwood",
                    "dbrow.music_witching",
                    "dbrow.music_wonder",
                )
                column(2, false)
            }

            row("dbrow.music_modern_musa_point") {
                column(0, "music_musa_point")
                columnRSCM(
                    1,
                    "dbrow.music_jungle_island",
                    "dbrow.music_sea_shanty",
                )
                column(2, true)
            }

            row("dbrow.music_modern_farming_guild") {
                column(0, "music_farming_guild")
                columnRSCM(
                    1,
                    "dbrow.music_a_farmers_grind",
                    "dbrow.music_grow_grow_grow",
                    "dbrow.music_hoe_down",
                )
                column(2, true)
            }

            row("dbrow.music_modern_karuulm") {
                column(0, "karuulm_slayer_dungeon")
                columnRSCM(
                    1,
                    "dbrow.music_ful_to_the_brim",
                    "dbrow.music_kanon_of_khalith",
                    "dbrow.music_way_of_the_wyrm",
                )
                column(2, true)
            }

            row("dbrow.music_modern_kharidian_desert") {
                column(0, "music_kharidian_desert")
                columnRSCM(
                    1,
                    "dbrow.music_arabian3",
                    "dbrow.music_desert_heat",
                    "dbrow.music_desert_voyage",
                    "dbrow.music_egypt",
                    "dbrow.music_scarab",
                    "dbrow.music_sphinx",
                    "dbrow.music_sunburn",
                    "dbrow.music_the_desert",
                )
                column(2, true)
            }

            row("dbrow.music_modern_karamja") {
                column(0, "music_karamja")
                columnRSCM(
                    1,
                    "dbrow.music_jungle_troubles",
                    "dbrow.music_jungly1",
                    "dbrow.music_jungly2",
                    "dbrow.music_jungly3",
                    "dbrow.music_reggae",
                    "dbrow.music_reggae2",
                    "dbrow.music_tribal",
                    "dbrow.music_tribal2",
                )
                column(2, true)
            }

            row("dbrow.music_modern_brimhaven") {
                column(0, "music_brimhaven")
                columnRSCM(
                    1,
                    "dbrow.music_high_seas",
                    "dbrow.music_jollyr",
                    "dbrow.music_landlubber",
                )
                column(2, true)
            }

            row("dbrow.music_modern_brimhaven_dungeon") {
                column(0, "brimhaven_dungeon")
                columnRSCM(
                    1,
                    "dbrow.music_7th_realm",
                    "dbrow.music_karamja_jam",
                    "dbrow.music_nether_realm",
                    "dbrow.music_pathways",
                )
                column(2, true)
            }

            row("dbrow.music_modern_digsite") {
                column(0, "music_digsite")
                columnRSCM(
                    1,
                    "dbrow.music_lullaby",
                    "dbrow.music_venture",
                )
                column(2, true)
            }

            row("dbrow.music_modern_mort_myre") {
                column(0, "music_mort_myre")
                columnRSCM(
                    1,
                    "dbrow.music_dead_quiet",
                    "dbrow.music_stagnant",
                    "dbrow.music_waterlogged",
                )
                column(2, true)
            }

            row("dbrow.music_modern_meiyerditch") {
                column(0, "meiyerditch_laboratories")
                columnRSCM(
                    1,
                    "dbrow.music_lament_of_meiyerditch",
                    "dbrow.music_night_of_the_vampyre",
                    "dbrow.music_the_last_shanty",
                )
                column(2, true)
            }

            row("dbrow.music_modern_mos_le_harmless") {
                column(0, "music_mos_le_harmless")
                columnRSCM(
                    1,
                    "dbrow.music_in_the_brine",
                    "dbrow.music_lifes_a_beach",
                )
                column(2, true)
            }

            row("dbrow.music_modern_ape_atoll") {
                column(0, "music_ape_atoll")
                columnRSCM(
                    1,
                    "dbrow.music_anywhere",
                    "dbrow.music_island_life",
                    "dbrow.music_monkey_madness",
                )
                column(2, true)
            }

            row("dbrow.music_modern_taverley") {
                column(0, "music_taverley")
                columnRSCM(
                    1,
                    "dbrow.music_horizon",
                    "dbrow.music_splendour",
                )
                column(2, true)
            }

            row("dbrow.music_modern_burthorpe") {
                column(0, "music_burthorpe")
                columnRSCM(
                    1,
                    "dbrow.music_kingdom",
                    "dbrow.music_principality",
                )
                column(2, true)
            }

            row("dbrow.music_modern_catherby") {
                column(0, "music_catherby")
                columnRSCM(
                    1,
                    "dbrow.music_fishing",
                    "dbrow.music_lightwalk",
                )
                column(2, true)
            }

            row("dbrow.music_modern_seers_village") {
                column(0, "music_seers_village")
                columnRSCM(
                    1,
                    "dbrow.music_overture",
                    "dbrow.music_talking_forest",
                )
                column(2, true)
            }

            row("dbrow.music_modern_rellekka") {
                column(0, "music_rellekka")
                columnRSCM(
                    1,
                    "dbrow.music_borderland",
                    "dbrow.music_legend",
                    "dbrow.music_saga",
                )
                column(2, true)
            }

            row("dbrow.music_modern_lunar_isle") {
                column(0, "music_lunar_isle")
                columnRSCM(
                    1,
                    "dbrow.music_isle_of_everywhere",
                    "dbrow.music_the_lunar_isle",
                )
                column(2, true)
            }

            row("dbrow.music_modern_east_ardougne") {
                column(0, "music_east_ardougne")
                columnRSCM(
                    1,
                    "dbrow.music_baroque",
                    "dbrow.music_knightly",
                    "dbrow.music_the_tower",
                )
                column(2, true)
            }

            row("dbrow.music_modern_north_ardougne") {
                column(0, "music_north_ardougne")
                columnRSCM(
                    1,
                    "dbrow.music_mellow",
                    "dbrow.music_voyage",
                    "dbrow.music_waterfall",
                )
                column(2, true)
            }

            row("dbrow.music_modern_south_seers") {
                column(0, "music_south_seers")
                columnRSCM(
                    1,
                    "dbrow.music_lasting",
                    "dbrow.music_magical_journey",
                    "dbrow.music_wonderous",
                )
                column(2, true)
            }

            row("dbrow.music_modern_north_west_ardougne") {
                column(0, "music_north_west_ardougne")
                columnRSCM(
                    1,
                    "dbrow.music_march",
                    "dbrow.music_neverland",
                    "dbrow.music_tree_spirits",
                )
                column(2, true)
            }

            row("dbrow.music_modern_tree_gnome_stronghold") {
                column(0, "music_tree_gnome_stronghold")
                columnRSCM(
                    1,
                    "dbrow.music_gnome_king",
                    "dbrow.music_gnome_village",
                    "dbrow.music_gnome_village2",
                )
                column(2, true)
            }

            row("dbrow.music_modern_piscatoris") {
                column(0, "music_piscatoris")
                columnRSCM(
                    1,
                    "dbrow.music_joy_of_the_hunt",
                    "dbrow.music_on_the_wing",
                )
                column(2, true)
            }

            row("dbrow.music_modern_isafdar") {
                column(0, "music_isafdar")
                columnRSCM(
                    1,
                    "dbrow.music_breeze",
                    "dbrow.music_elven_mist",
                    "dbrow.music_forest",
                    "dbrow.music_meridian",
                    "dbrow.music_riverside",
                    "dbrow.music_woodland",
                )
                column(2, true)
            }

            row("dbrow.music_modern_south_ardougne") {
                column(0, "music_south_ardougne")
                columnRSCM(
                    1,
                    "dbrow.music_ballad_of_enchantment",
                    "dbrow.music_upcoming",
                )
                column(2, true)
            }

            row("dbrow.music_modern_yanille") {
                column(0, "music_yanille")
                columnRSCM(
                    1,
                    "dbrow.music_big_chords",
                    "dbrow.music_magic_dance",
                )
                column(2, true)
            }

            row("dbrow.music_modern_north_west_yanille") {
                column(0, "music_north_west_yanille")
                columnRSCM(
                    1,
                    "dbrow.music_melodrama",
                    "dbrow.music_serenade",
                    "dbrow.music_soundscape",
                )
                column(2, true)
            }

            row("dbrow.music_modern_feldip_hills") {
                column(0, "music_feldip_hills")
                columnRSCM(
                    1,
                    "dbrow.music_chompy_hunt",
                    "dbrow.music_grumpy",
                    "dbrow.music_jungle_hunt",
                )
                column(2, true)
            }

            row("dbrow.music_modern_waterbirth") {
                column(0, "waterbirth_dungeon")
                columnRSCM(
                    1,
                    "dbrow.music_dagannoth_dawn",
                    "dbrow.music_subterranea",
                    "dbrow.music_the_monsters_below",
                )
                column(2, true)
            }

            row("dbrow.music_modern_fremennik_slayer") {
                column(0, "fremennik_slayer_dungeon")
                columnRSCM(
                    1,
                    "dbrow.music_masquerade",
                    "dbrow.music_the_slayer",
                )
                column(2, true)
            }

            row("dbrow.music_modern_keldagrim") {
                column(0, "keldagrim")
                columnRSCM(
                    1,
                    "dbrow.music_land_of_the_dwarves",
                    "dbrow.music_tale_of_keldagrim",
                )
                column(2, true)
            }

            row("dbrow.music_modern_taverley_dungeon") {
                column(0, "taverley_dungeon")
                columnRSCM(
                    1,
                    "dbrow.music_arabique",
                    "dbrow.music_courage",
                    "dbrow.music_dunjun",
                    "dbrow.music_underground",
                )
                column(2, true)
            }

            row("dbrow.music_modern_zanaris") {
                column(0, "zanaris")
                columnRSCM(
                    1,
                    "dbrow.music_crystal_cave",
                    "dbrow.music_faerie",
                )
                column(2, true)
            }

            row("dbrow.music_modern_prifddinas") {
                column(0, "music_prifddinas")
                columnRSCM(
                    1,
                    "dbrow.music_amlodd",
                    "dbrow.music_city_guardians",
                    "dbrow.music_crwys",
                    "dbrow.music_dance_of_the_meilyr",
                    "dbrow.music_faith_of_the_hefin",
                    "dbrow.music_iowerths_lament",
                    "dbrow.music_ithell",
                    "dbrow.music_the_tower_of_voices",
                    "dbrow.music_traehern_toil",
                )
                column(2, true)
            }

            row("dbrow.music_modern_death_office") {
                column(0, "death_office")
                columnRSCM(1, "dbrow.music_restinpeace")
                column(2, false)
            }

            row("dbrow.music_modern_camdozaal_ruins") {
                column(0, "camdozaal_ruins")
                columnRSCM(1, "dbrow.music_camdozaal_ruins")
                column(2, true)
            }

            row("dbrow.music_modern_camdozaal_vault") {
                column(0, "camdozaal_vault")
                columnRSCM(1, "dbrow.music_camdozaal_vault")
                column(2, true)
            }
        }

    fun musicClassic() =
        dbTable("dbtable.music_classic", serverOnly = true) {
            column("area", 0, VarType.AREA)
            column("track", 1, VarType.DBROW)
            column("auto_script", 2, VarType.BOOLEAN)
        }
}
