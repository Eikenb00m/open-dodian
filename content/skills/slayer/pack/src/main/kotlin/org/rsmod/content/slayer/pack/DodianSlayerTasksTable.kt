package org.rsmod.content.slayer.pack

import dev.openrune.definition.dbtables.DBTableBuilder
import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object DodianSlayerTasksTable {

    const val MASTER_ID = 0
    const val TASK = 1
    const val NAME = 2
    const val WEIGHT = 3
    const val MIN_LEVEL = 4
    const val MAX_LEVEL = 5
    const val MIN_AMOUNT = 6
    const val MAX_AMOUNT = 7
    const val REQUIRES_OBJ = 8
    const val FORBIDS_OBJ = 9
    const val ANY_COMBAT_MAGIC_RANGED = 10

    private const val MAZCHNA = 2
    private const val VANNAKA = 3
    private const val DURADEL = 5

    private const val NO_CAP = 200
    private const val STYLE_REQUIREMENT = 80

    private const val RED_KEY = "obj.redkey"
    private const val ORANGE_KEY = "obj.orangekey"
    private const val YELLOW_KEY = "obj.yellowkey"
    private const val CRYSTAL_KEY = "obj.crystal_key"
    private const val CYAN_CRYSTAL = "obj.powering_crystal3"
    private const val GREY_CRYSTAL = "obj.powering_crystal4"

    private const val CRAWLING_HANDS = 39
    private const val PYREFIENDS = 47
    private const val JELLIES = 50
    private const val HILL_GIANTS = 14
    private const val CHAOS_DWARVES = 57
    private const val LESSER_DEMONS = 28
    private const val FIRE_GIANTS = 16
    private const val ICE_GIANTS = 15
    private const val GREATER_DEMONS = 29
    private const val MITHRIL_DRAGONS = 93
    private const val BLOODVELD = 48
    private const val GARGOYLES = 46
    private const val ABERRANT_SPECTRES = 41
    private const val HELLHOUNDS = 31
    private const val TZHAAR = 96
    private const val ABYSSAL_DEMONS = 42
    private const val GREEN_DRAGONS = 24
    private const val BLUE_DRAGONS = 25
    private const val BLACK_DEMONS = 30
    private const val NECHRYAEL = 52

    private const val DEATH_SPAWNS = 200
    private const val HEAD_MOURNERS = 201
    private const val MUMMIES = 202
    private const val DRUIDS = 203
    private const val BERSERK_BARBARIAN_SPIRITS = 204
    private const val DAD = 205
    private const val SAN_TOJALON = 206
    private const val BLACK_KNIGHT_TITAN = 207
    private const val JUNGLE_DEMON = 208
    private const val UNGADULU = 209
    private const val ICE_QUEEN = 210
    private const val ABYSSAL_GUARDIAN = 211
    private const val KING_BLACK_DRAGON = 212
    private const val DAGANNOTH_PRIME = 213

    fun tasks() =
        dbTable("dbtable.slayer_dodian_tasks", serverOnly = true) {
            column("master_id", MASTER_ID, VarType.INT)
            column("task", TASK, VarType.INT)
            column("name", NAME, VarType.STRING)
            column("weight", WEIGHT, VarType.INT)
            column("min_level", MIN_LEVEL, VarType.INT)
            column("max_level", MAX_LEVEL, VarType.INT)
            column("min_amount", MIN_AMOUNT, VarType.INT)
            column("max_amount", MAX_AMOUNT, VarType.INT)
            column("requires_obj", REQUIRES_OBJ, VarType.OBJ)
            column("forbids_obj", FORBIDS_OBJ, VarType.OBJ)
            column("any_combat_magic_ranged", ANY_COMBAT_MAGIC_RANGED, VarType.INT)

            mazchna()
            vannaka()
            duradel()
        }

    private fun DBTableBuilder.mazchna() {
        entry("mazchna_crawling_hands", MAZCHNA, CRAWLING_HANDS, "Crawling Hands", 1, 40, 20, 100)
        entry("mazchna_pyrefiends", MAZCHNA, PYREFIENDS, "Pyrefiends", 20, 60, 20, 60)
        entry("mazchna_death_spawns", MAZCHNA, DEATH_SPAWNS, "Death Spawns", 30, 60, 20, 60)
        entry("mazchna_jellies", MAZCHNA, JELLIES, "Jellies", 40, 75, 30, 70)
        entry(
            "mazchna_head_mourners", MAZCHNA, HEAD_MOURNERS, "Head Mourners", 45, NO_CAP, 10, 30,
            styleRequirement = STYLE_REQUIREMENT,
        )
        entry("mazchna_hill_giants", MAZCHNA, HILL_GIANTS, "Hill Giants", 1, 50, 20, 40)
        entry("mazchna_chaos_dwarves", MAZCHNA, CHAOS_DWARVES, "Chaos Dwarves", 50, NO_CAP, 20, 40)
        entry(
            "mazchna_lesser_demons", MAZCHNA, LESSER_DEMONS, "Lesser Demon", 50, NO_CAP, 30, 80,
            weight = 2, forbids = arrayOf(GREY_CRYSTAL, CRYSTAL_KEY),
        )
        entry("mazchna_ice_giants", MAZCHNA, ICE_GIANTS, "Ice Giants", 30, 60, 30, 50)
        entry(
            "mazchna_berserk_barbarian_spirits", MAZCHNA, BERSERK_BARBARIAN_SPIRITS,
            "Berserk Barbarian Spirits", 70, NO_CAP, 25, 60,
        )
        entry("mazchna_mithril_dragons", MAZCHNA, MITHRIL_DRAGONS, "Mithril Dragons", 83, NO_CAP, 10, 25)
        entry(
            "mazchna_skeleton_hellhounds", MAZCHNA, HELLHOUNDS, "Skeleton HellHound", 50, NO_CAP,
            30, 80, weight = 2, forbids = arrayOf(CYAN_CRYSTAL, CRYSTAL_KEY),
        )
        entry(
            "mazchna_fire_giants", MAZCHNA, FIRE_GIANTS, "Fire Giants", 1, NO_CAP, 30, 80,
            requires = RED_KEY,
        )
        entry("mazchna_bloodveld", MAZCHNA, BLOODVELD, "Bloodveld", 53, 93, 25, 60)
    }

    private fun DBTableBuilder.vannaka() {
        entry("vannaka_greater_demons", VANNAKA, GREATER_DEMONS, "Greater Demon", 55, NO_CAP, 30, 60)
        entry("vannaka_black_demons", VANNAKA, BLACK_DEMONS, "Black Demon", 60, NO_CAP, 10, 30)
        entry(
            "vannaka_berserk_barbarian_spirits", VANNAKA, BERSERK_BARBARIAN_SPIRITS,
            "Berserk Barbarian Spirits", 70, NO_CAP, 25, 60,
        )
        entry("vannaka_mithril_dragons", VANNAKA, MITHRIL_DRAGONS, "Mithril Dragons", 83, NO_CAP, 10, 25)
        entry("vannaka_tzhaar", VANNAKA, TZHAAR, "TzHaar-Ket", 80, NO_CAP, 30, 60)
        entry("vannaka_mummies", VANNAKA, MUMMIES, "Mummy", 1, NO_CAP, 30, 80, requires = ORANGE_KEY)
        entry("vannaka_abyssal_demons", VANNAKA, ABYSSAL_DEMONS, "Abyssal Demons", 85, NO_CAP, 30, 60)
        entry("vannaka_green_dragons", VANNAKA, GREEN_DRAGONS, "Green Dragons", 50, NO_CAP, 30, 60)
        entry("vannaka_blue_dragons", VANNAKA, BLUE_DRAGONS, "Blue Dragons", 50, NO_CAP, 30, 60)
        entry("vannaka_gargoyles", VANNAKA, GARGOYLES, "Gargoyles", 63, NO_CAP, 25, 60)
        entry("vannaka_bloodveld", VANNAKA, BLOODVELD, "Bloodveld", 53, 93, 25, 60)
        entry("vannaka_aberrant_spectres", VANNAKA, ABERRANT_SPECTRES, "Aberrant spectre", 73, NO_CAP, 25, 60)
    }

    private fun DBTableBuilder.duradel() {
        entry("duradel_dad", DURADEL, DAD, "Dad", 1, NO_CAP, 10, 30)
        entry(
            "duradel_san_tojalon", DURADEL, SAN_TOJALON, "San Tojalon", 1, NO_CAP, 10, 30,
            requires = ORANGE_KEY,
        )
        entry(
            "duradel_black_knight_titan", DURADEL, BLACK_KNIGHT_TITAN, "Black knight titan", 1,
            NO_CAP, 10, 30, requires = ORANGE_KEY,
        )
        entry(
            "duradel_jungle_demon", DURADEL, JUNGLE_DEMON, "Jungle demon", 1, NO_CAP, 10, 30,
            requires = YELLOW_KEY,
        )
        entry(
            "duradel_black_demons", DURADEL, BLACK_DEMONS, "Black Demon", 60, NO_CAP, 10, 30,
            requires = CRYSTAL_KEY,
        )
        entry("duradel_ungadulu", DURADEL, UNGADULU, "Ungadulu", 1, NO_CAP, 10, 30)
        entry("duradel_ice_queen", DURADEL, ICE_QUEEN, "Ice queen", 1, NO_CAP, 10, 30)
        entry("duradel_nechryael", DURADEL, NECHRYAEL, "Nechryael", 1, NO_CAP, 10, 30)
        entry("duradel_king_black_dragon", DURADEL, KING_BLACK_DRAGON, "King black dragon", 1, NO_CAP, 10, 30)
        entry("duradel_dagannoth_prime", DURADEL, DAGANNOTH_PRIME, "Dagannoth prime", 86, NO_CAP, 12, 24)
        entry(
            "duradel_head_mourners", DURADEL, HEAD_MOURNERS, "Head Mourners", 45, NO_CAP, 10, 30,
            styleRequirement = STYLE_REQUIREMENT,
        )
        entry("duradel_abyssal_guardian", DURADEL, ABYSSAL_GUARDIAN, "Abyssal guardian", 1, NO_CAP, 10, 30)
    }

    private fun DBTableBuilder.entry(
        row: String,
        master: Int,
        task: Int,
        name: String,
        minLevel: Int,
        maxLevel: Int,
        minAmount: Int,
        maxAmount: Int,
        weight: Int = 1,
        requires: String? = null,
        forbids: Array<String> = emptyArray(),
        styleRequirement: Int? = null,
    ) {
        row("dbrow.slayer_dodian_$row") {
            column(MASTER_ID, master)
            column(TASK, task)
            column(NAME, name)
            column(WEIGHT, weight)
            column(MIN_LEVEL, minLevel)
            column(MAX_LEVEL, maxLevel)
            column(MIN_AMOUNT, minAmount)
            column(MAX_AMOUNT, maxAmount)
            requires?.let { columnRSCM(REQUIRES_OBJ, it) }
            if (forbids.isNotEmpty()) columnRSCM(FORBIDS_OBJ, *forbids)
            styleRequirement?.let { column(ANY_COMBAT_MAGIC_RANGED, it) }
        }
    }
}
