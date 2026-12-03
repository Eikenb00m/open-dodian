package org.rsmod.content.other.charterboats.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class CharterBoatsPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(CharterDestinationsTable.destinations())
}
