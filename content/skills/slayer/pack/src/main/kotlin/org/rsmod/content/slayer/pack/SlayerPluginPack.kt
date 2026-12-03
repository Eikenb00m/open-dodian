package org.rsmod.content.slayer.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class SlayerPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(DodianSlayerTasksTable.tasks())
}
