package org.rsmod.api.net.rsprot.websocket

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.server.services.Service

/** Runs [WebSocketBridge] when `websocket.enabled` is on in game.yml. */
class WebSocketBridgeService @Inject constructor(private val config: ServerConfig) : Service {
    private val logger = InlineLogger()
    private var bridge: WebSocketBridge? = null

    override suspend fun startup() {
        val settings = config.webSocket
        if (!settings.enabled) {
            return
        }
        val bridge = WebSocketBridge(settings.host, settings.port, config.gamePort)
        this.bridge = bridge
        val port = bridge.start()
        logger.info { "WebSocket bridge for browser clients listening on port $port" }
    }

    override suspend fun shutdown() {
        bridge?.stop()
    }
}
