package org.rsmod.api.net.rsprot.websocket

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BridgeAddressValidatorTest {
    private val validator = BridgeAddressValidator()

    @Test
    fun `web players share the loopback address without a limit`() {
        assertTrue(validator.acceptGameConnection("127.0.0.1", 500))
        assertTrue(validator.acceptJs5Connection("127.0.0.1", 500, IntArray(4)))
    }

    @Test
    fun `other addresses keep the default limit`() {
        assertTrue(validator.acceptGameConnection("203.0.113.1", 9))
        assertFalse(validator.acceptGameConnection("203.0.113.1", 10))
        assertFalse(validator.acceptJs5Connection("203.0.113.1", 10, IntArray(4)))
    }
}
