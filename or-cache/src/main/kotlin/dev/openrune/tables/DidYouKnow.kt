package dev.openrune.tables

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object DidYouKnow {

    const val COL_IS_TIP = 0
    const val COL_TIP = 1
    const val COL_MEMBERS_ONLY = 2
    const val COL_ON_MOBILE = 3
    const val COL_MOBILE_ONLY = 4
    const val COL_COL_EXTRA_REQ = 5

    fun didYouknow() = dbTable("dbtable.didyouknow", serverOnly = true) {

        column("istip", COL_IS_TIP, VarType.BOOLEAN)
        column("tip", COL_TIP, VarType.STRING)
        column("membersonly", COL_MEMBERS_ONLY, VarType.BOOLEAN)
        column("onmobile", COL_ON_MOBILE, VarType.BOOLEAN)
        column("mobileonly", COL_MOBILE_ONLY, VarType.BOOLEAN)
        column("extrareq", COL_COL_EXTRA_REQ, VarType.INT)

        row("dbrow.didyouknow_uberon_stab_defence") {
            column(COL_TIP, "Did you know that the Ub3r 3.0 server only calculated your stab defence bonus, making all the others useless?")
        }

        row("dbrow.didyouknow_uberon_willow_walls") {
            column(COL_TIP, "Did you know that on the Ub3r 3.0 server, lighting willow logs could make walls disappear, because of some leftover \"replace object\" code tied specifically to willows?")
        }

        row("dbrow.didyouknow_uberon_crawling_hands") {
            column(COL_TIP, "Did you know that Crawling Hands accidentally dropped Barrows gloves when Slayer first launched, all because of a wrong ID?")
        }

        row("dbrow.didyouknow_uberon_barrows_gloves") {
            column(COL_TIP, "Did you know that Barrows gloves became quite rare once Crawling Hands stopped dropping them?")
        }

        row("dbrow.didyouknow_uberon_jungle_demon") {
            column(COL_TIP, "Did you know that the Jungle Demon was coded differently than any other NPC from Dodian 2.0?")
        }

        row("dbrow.didyouknow_uberon_first_rsps") {
            column(COL_TIP, "Did you know that Dodian 1.0 was one of the first RSPS that came online?")
        }

        row("dbrow.didyouknow_uberon_first_creation") {
            column(COL_TIP, "Did you know that the first creation of Dodian was on November 10, 2005?")
        }

        row("dbrow.didyouknow_uberon_npcs_through_walls") {
            column(COL_TIP, "Did you know that NPCs in Ub3r 3.0 could walk through walls, until an update stopped it because people kept griefing bosses?")
        }

        row("dbrow.didyouknow_uberon_uber_1_bugs") {
            column(COL_TIP, "Did you know that Ub3r 1.0 was full of bugs?")
        }

        row("dbrow.didyouknow_uberon_uber_2_golden_era") {
            column(COL_TIP, "Did you know that Ub3r 2.0 was the start of the Golden Era of Dodian?")
        }

        row("dbrow.didyouknow_uberon_uber_2_release") {
            column(COL_TIP, "Did you know that Ub3r 2.0 was released in 2006?")
        }

        row("dbrow.didyouknow_uberon_uber_2_dupes") {
            column(COL_TIP, "Did you know that Ub3r 2.0 suffered from dupes and other exploits?")
        }

        row("dbrow.didyouknow_uberon_uber_3_release") {
            column(COL_TIP, "Did you know that Ub3r 3.0 was released in 2007?")
        }

        row("dbrow.didyouknow_uberon_sql_svn_rails") {
            column(COL_TIP, "Did you know that Dodian was one of the first RSPS to use SQL, along with SVN and Ruby on Rails?")
        }

        row("dbrow.didyouknow_uberon_mod_panel") {
            column(COL_TIP, "Did you know that the original Ub3r servers had a web-based Mod panel?")
        }

        row("dbrow.didyouknow_uberon_ip_login") {
            column(COL_TIP, "Did you know that players used to log in to RSPS by entering an IP address in clients like Moparscape and Silabsoft?")
        }

        row("dbrow.didyouknow_uberon_cheat_client_checks") {
            column(COL_TIP, "Did you know that Ub3r 3.0 had cheat client checks in its code, because players could connect with third-party clients?")
        }

        row("dbrow.didyouknow_uberon_own_client") {
            column(COL_TIP, "Did you know that Dodian eventually made its own webclient and standalone client?")
        }

        row("dbrow.didyouknow_uberon_uber_3_shutdown") {
            column(COL_TIP, "Did you know that the original Ub3r 3.0 server on Dodian.com was shut down and taken offline on June 7, 2009?")
        }

        row("dbrow.didyouknow_uberon_dodian_net") {
            column(COL_TIP, "Did you know that Dodian.net has been hosting a remake of Ub3r 3.0 since 2014?")
        }

        row("dbrow.didyouknow_uberon_founder") {
            column(COL_TIP, "Did you know that the founder of Ub3r is called \"Winten\"?")
        }

        row("dbrow.didyouknow_uberon_whip_strength") {
            column(COL_TIP, "Did you know that there was a bug that let you train only Strength with a whip?")
        }

        row("dbrow.didyouknow_uberon_concurrent_players") {
            column(COL_TIP, "Did you know that Dodian used to have around 100 concurrent players, until a PvP update made that number spike to above 300?")
        }
    }
}
