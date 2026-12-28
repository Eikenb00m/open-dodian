package org.rsmod.content.drops.tables.thieving

import dtx.rs.RSDropTable
import dtx.rs.locs
import org.rsmod.api.droptable.DropRollItem
import org.rsmod.api.droptable.RegisterDropTable
import org.rsmod.api.droptable.rsPlayerWeightedTable
import org.rsmod.game.entity.Player

@field:RegisterDropTable
@JvmField
public val dodianBakersStallDropTable: RSDropTable<Player, DropRollItem> = RSDropTable(
    tableIdentifier = "Baker's Stall, Ardougne (Dodian)",
    locs = locs("loc.cakethiefstall"),
    mainTable = rsPlayerWeightedTable(total = 1) {
        name("Baker's Stall, Ardougne (Dodian)")
        1 weight "obj.bread" count 1
    },
)

@field:RegisterDropTable
@JvmField
public val dodianFurStallDropTable: RSDropTable<Player, DropRollItem> = RSDropTable(
    tableIdentifier = "Fur Stall, Ardougne (Dodian)",
    locs = locs("loc.furthiefstall"),
    mainTable = rsPlayerWeightedTable(total = 100) {
        name("Fur Stall, Ardougne (Dodian)")
        5 weight "obj.dragonhide_blue" count 1
        5 weight "obj.dragonhide_green" count 1
        5 weight "obj.cow_hide" count 1
        5 weight "obj.ball_of_wool" count 1
        80 weight "obj.coins" count 150..350
    },
)

@field:RegisterDropTable
@JvmField
public val dodianSilverStallDropTable: RSDropTable<Player, DropRollItem> = RSDropTable(
    tableIdentifier = "Silver Stall, Ardougne (Dodian)",
    locs = locs("loc.silverthiefstall"),
    mainTable = rsPlayerWeightedTable(total = 100) {
        name("Silver Stall, Ardougne (Dodian)")
        5 weight "obj.bronze_bar" count 1
        5 weight "obj.iron_bar" count 1
        5 weight "obj.steel_bar" count 1
        5 weight "obj.gold_bar" count 1
        5 weight "obj.mithril_bar" count 1
        75 weight "obj.coins" count 300..600
    },
)

@field:RegisterDropTable
@JvmField
public val dodianSpiceStallDropTable: RSDropTable<Player, DropRollItem> = RSDropTable(
    tableIdentifier = "Spice Stall, Ardougne (Dodian)",
    locs = locs("loc.spicethiefstall"),
    mainTable = rsPlayerWeightedTable(total = 100) {
        name("Spice Stall, Ardougne (Dodian)")
        5 weight "obj.unidentified_cadantine" count 1
        5 weight "obj.unidentified_kwuarm" count 1
        10 weight "obj.unidentified_irit" count 1
        15 weight "obj.unidentified_ranarr" count 1
        20 weight "obj.unidentified_tarromin" count 1
        45 weight "obj.unidentified_guam" count 1
    },
)

@field:RegisterDropTable
@JvmField
public val dodianGemStallDropTable: RSDropTable<Player, DropRollItem> = RSDropTable(
    tableIdentifier = "Gem Stall, Ardougne (Dodian)",
    locs = locs("loc.gemthiefstall"),
    mainTable = rsPlayerWeightedTable(total = 100) {
        name("Gem Stall, Ardougne (Dodian)")
        2 weight "obj.uncut_diamond" count 1
        3 weight "obj.uncut_ruby" count 1
        3 weight "obj.uncut_emerald" count 1
        7 weight "obj.uncut_sapphire" count 1
        85 weight "obj.coins" count 500..850
    },
)
