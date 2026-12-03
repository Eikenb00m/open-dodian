package org.rsmod.content.other.login.pack

import dev.openrune.cache.tools.tasks.CacheTask
import dev.openrune.pack.PluginPack
import java.io.File

class LoginPluginPack : PluginPack() {
    override fun extraTasks(): List<CacheTask> {
        val background = resourceRoot()?.let { File(it, TITLE_BACKGROUND) } ?: return emptyList()
        return if (background.isFile) listOf(PackTitleBackground(background)) else emptyList()
    }

    private companion object {
        const val TITLE_BACKGROUND = "title/background.png"
    }
}
