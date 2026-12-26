package org.rsmod.content.other.welcomenews

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifSetHide
import org.rsmod.api.player.ui.ifSetText
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOpen
import org.rsmod.api.table.DidyouknowRow
import org.rsmod.game.entity.Player
import org.rsmod.game.queue.WorldQueueList
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WelcomeNewsScript
@Inject
internal constructor(private val news: NewsRepository, private val worldQueues: WorldQueueList) :
    PluginScript() {
    override fun ScriptContext.startup() {
        news.refresh()
        scheduleRefresh()
        onIfOpen("interface.welcome_screen") { player.showBannerAndNews() }
        onIfModalButton(URL) {
            if (news.latest != null) {
                mes("The full news post will be readable on our website soon.")
            }
        }
    }

    private fun scheduleRefresh() {
        worldQueues.add(REFRESH_CYCLES) {
            news.refresh()
            scheduleRefresh()
        }
    }

    private fun Player.showBannerAndNews() {
        news.refreshIfStale()
        val post = news.latest
        ifSetHide("component.welcome_screen:banner_loading", true)
        ifSetHide("component.welcome_screen:banner_crmcanvas", true)
        runClientScript(
            BANNER_INIT.asRSCM(RSCMType.CLIENTSCRIPT),
            BANNER_ART.asRSCM(RSCMType.COMPONENT),
            URL.asRSCM(RSCMType.COMPONENT),
            if (post != null) 1 else 0,
        )
        ifSetText(MOTW, if (post != null) motwText(post) else randomTip())
    }

    private fun randomTip(): String =
        DidyouknowRow.all().filter { it.mobileonly != true }.mapNotNull { it.tip }.random()

    private fun motwText(post: NewsPost): String {
        val title = NewsExcerpt.of(post.title, TITLE_MAX_CHARS)
        val excerpt = NewsExcerpt.of(post.body, EXCERPT_MAX_CHARS)
        return "<col=$TITLE_COLOUR>$title</col><br>$excerpt <col=$LINK_COLOUR><u>Read more</u></col>"
    }

    private companion object {
        const val BANNER_INIT = "clientscript.welcome_banner_init"
        const val BANNER_ART = "component.welcome_screen:banner_artcanvas"
        const val URL = "component.welcome_screen:url"
        const val MOTW = "component.welcome_screen:motw"
        const val TITLE_MAX_CHARS = 60
        const val EXCERPT_MAX_CHARS = 150
        const val TITLE_COLOUR = "7f0000"
        const val LINK_COLOUR = "0000a0"
        const val REFRESH_CYCLES = 100
    }
}
