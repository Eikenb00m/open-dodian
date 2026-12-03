package org.rsmod.content.other.charterboats.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType
import dev.openrune.pack.columnCoord
import org.rsmod.map.CoordGrid

/**
 * Dodian's charter ports, served by the customs officers. Catherby is the home port and needs no
 * unlock; every other port is unlocked once with a ship ticket, as bit [UNLOCK_BIT] of
 * `varp.dodian_charter_unlocks`.
 */
object CharterDestinationsTable {
    const val NAME = 0
    const val COORD = 1
    const val UNLOCK_BIT = 2
    const val HOME = -1

    fun destinations() =
        dbTable("dbtable.charter_destinations", serverOnly = true) {
            column("name", NAME, VarType.STRING)
            column("coord", COORD, VarType.COORDGRID)
            column("unlock_bit", UNLOCK_BIT, VarType.INT)

            fun port(row: String, name: String, coord: CoordGrid, unlockBit: Int) {
                row(row) {
                    column(NAME, name)
                    columnCoord(COORD, coord)
                    column(UNLOCK_BIT, unlockBit)
                }
            }

            port("dbrow.charter_catherby", "Catherby", CoordGrid(2803, 3421, 0), HOME)
            port("dbrow.charter_brimhaven", "Brimhaven", CoordGrid(2772, 3234, 0), 0)
            port("dbrow.charter_canifis", "Canifis", CoordGrid(3511, 3506, 0), 1)
            port("dbrow.charter_shilo", "Shilo Village", CoordGrid(2863, 2971, 0), 2)
            port("dbrow.charter_sophanem", "Sophanem", CoordGrid(3274, 2798, 0), 3)
        }
}
