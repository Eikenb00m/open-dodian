package org.rsmod.api.net.rsprot.websocket

import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.WebSocket
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class WebSocketBridgeTest {
    private val game = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val bridge = WebSocketBridge("127.0.0.1", 0, game.localPort, maxPerAddress = 2)

    @AfterEach
    fun stop() {
        bridge.stop()
        game.close()
    }

    @Test
    fun `bytes sent right after the handshake reach the game in order and come back`() {
        acceptGame { it.getInputStream().copyTo(it.getOutputStream()) }
        val port = bridge.start()
        val sent = ByteArray(200_000) { (it * 31).toByte() }
        val browser = Browser(expected = sent.size)
        val socket = connect(port, browser)
        for (start in sent.indices step 10_000) {
            socket.sendBinary(ByteBuffer.wrap(sent, start, 10_000), true).get(5, TimeUnit.SECONDS)
        }
        assertArrayEquals(sent, browser.received.get(10, TimeUnit.SECONDS))
    }

    @Test
    fun `a message split over several frames is relayed whole`() {
        acceptGame { it.getInputStream().copyTo(it.getOutputStream()) }
        val browser = Browser(expected = 6)
        val socket = connect(bridge.start(), browser)
        socket.sendBinary(ByteBuffer.wrap(byteArrayOf(1, 2, 3)), false).get(5, TimeUnit.SECONDS)
        socket.sendBinary(ByteBuffer.wrap(byteArrayOf(4, 5, 6)), true).get(5, TimeUnit.SECONDS)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6), browser.received.get(5, TimeUnit.SECONDS))
    }

    @Test
    fun `the browser is disconnected when the game closes the connection`() {
        acceptGame { it.close() }
        val browser = Browser(expected = 1)
        connect(bridge.start(), browser)
        browser.closed.get(5, TimeUnit.SECONDS)
    }

    @Test
    fun `the game connection closes when the browser leaves`() {
        val gameClosed = CompletableFuture<Unit>()
        acceptGame {
            it.getInputStream().readAllBytes()
            gameClosed.complete(Unit)
        }
        connect(bridge.start(), Browser(expected = 1)).abort()
        gameClosed.get(5, TimeUnit.SECONDS)
    }

    @Test
    fun `the limit counts visitors by the address Cloudflare passes on`() {
        acceptGame { it.getInputStream().readAllBytes() }
        val port = bridge.start()
        val first = Browser(expected = 1)
        connect(port, first, visitor = "203.0.113.1")
        connect(port, Browser(expected = 1), visitor = "203.0.113.1")
        val tooMany = Browser(expected = 1)
        connect(port, tooMany, visitor = "203.0.113.1")
        tooMany.closed.get(5, TimeUnit.SECONDS)

        val other = Browser(expected = 1)
        connect(port, other, visitor = "203.0.113.2")
        Thread.sleep(300)
        assertFalse(other.closed.isDone)
        assertFalse(first.closed.isDone)
    }

    private fun acceptGame(handle: (Socket) -> Unit) {
        thread(isDaemon = true) {
            while (!game.isClosed) {
                val socket = runCatching { game.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { runCatching { socket.use(handle) } }
            }
        }
    }

    private fun connect(port: Int, browser: Browser, visitor: String = "203.0.113.9"): WebSocket =
        HttpClient.newHttpClient()
            .newWebSocketBuilder()
            .header("CF-Connecting-IP", visitor)
            .buildAsync(URI("ws://127.0.0.1:$port/"), browser)
            .get(5, TimeUnit.SECONDS)

    private class Browser(private val expected: Int) : WebSocket.Listener {
        private val bytes = ByteArrayOutputStream()
        val received = CompletableFuture<ByteArray>()
        val closed = CompletableFuture<Unit>()

        override fun onBinary(socket: WebSocket, data: ByteBuffer, last: Boolean): CompletionStage<*>? {
            val chunk = ByteArray(data.remaining()).also(data::get)
            bytes.write(chunk)
            if (bytes.size() >= expected) received.complete(bytes.toByteArray())
            socket.request(1)
            return null
        }

        override fun onClose(socket: WebSocket, code: Int, reason: String): CompletionStage<*>? {
            closed.complete(Unit)
            return null
        }

        override fun onError(socket: WebSocket, error: Throwable) {
            closed.complete(Unit)
        }
    }
}
