package org.rsmod.api.net.rsprot.websocket

import net.rsprot.protocol.api.InetAddressValidator
import net.rsprot.protocol.api.implementation.DefaultInetAddressValidator

/**
 * Every web player reaches the game port from loopback, so the limit per address would apply to all
 * of them together. [WebSocketBridge] limits them by their real address instead.
 */
internal class BridgeAddressValidator(
    private val default: InetAddressValidator = DefaultInetAddressValidator()
) : InetAddressValidator {
    override fun acceptGameConnection(address: String, activeGameConnections: Int): Boolean =
        address == LOOPBACK || default.acceptGameConnection(address, activeGameConnections)

    override fun acceptJs5Connection(
        address: String,
        activeJs5Connections: Int,
        seed: IntArray,
    ): Boolean =
        address == LOOPBACK || default.acceptJs5Connection(address, activeJs5Connections, seed)

    private companion object {
        private const val LOOPBACK = "127.0.0.1"
    }
}
