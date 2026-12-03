package org.rsmod.content.skills.smithing.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class SmithingPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(RockShellArmourTable.recipes())
}
