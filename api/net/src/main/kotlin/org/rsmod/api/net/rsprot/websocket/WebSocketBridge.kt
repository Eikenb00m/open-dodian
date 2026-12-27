package org.rsmod.api.net.rsprot.websocket

import com.github.michaelbull.logging.InlineLogger
import io.netty.bootstrap.Bootstrap
import io.netty.bootstrap.ServerBootstrap
import io.netty.buffer.ByteBuf
import io.netty.channel.Channel
import io.netty.channel.ChannelFutureListener
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInboundHandlerAdapter
import io.netty.channel.ChannelInitializer
import io.netty.channel.MultiThreadIoEventLoopGroup
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.channel.nio.NioIoHandler
import io.netty.channel.socket.SocketChannel
import io.netty.channel.socket.nio.NioServerSocketChannel
import io.netty.channel.socket.nio.NioSocketChannel
import io.netty.handler.codec.http.HttpObjectAggregator
import io.netty.handler.codec.http.HttpServerCodec
import io.netty.handler.codec.http.websocketx.BinaryWebSocketFrame
import io.netty.handler.codec.http.websocketx.WebSocketFrame
import io.netty.handler.codec.http.websocketx.WebSocketFrameAggregator
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolConfig
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap

/**
 * Relays raw bytes between browser clients, which only speak WebSocket, and the game port on this
 * machine. It never looks inside the protocol. TLS is left to the proxy in front of it.
 *
 * Both ends of a connection run on one event loop, so their state needs no locking.
 */
internal class WebSocketBridge(
    private val host: String,
    private val port: Int,
    private val gamePort: Int,
    private val maxPerAddress: Int = 10,
) {
    private val boss = MultiThreadIoEventLoopGroup(1, NioIoHandler.newFactory())
    private val workers = MultiThreadIoEventLoopGroup(NioIoHandler.newFactory())
    private val connections = ConcurrentHashMap<String, Int>()

    /** Returns the port it listens on. */
    fun start(): Int {
        val channel =
            ServerBootstrap()
                .group(boss, workers)
                .channel(NioServerSocketChannel::class.java)
                .childHandler(
                    object : ChannelInitializer<SocketChannel>() {
                        override fun initChannel(ch: SocketChannel) {
                            ch.pipeline()
                                .addLast(HttpServerCodec())
                                .addLast(HttpObjectAggregator(MAX_HANDSHAKE_BYTES))
                                .addLast(WebSocketServerProtocolHandler(WS_CONFIG))
                                .addLast(WebSocketFrameAggregator(MAX_MESSAGE_BYTES))
                                .addLast(BrowserHandler())
                        }
                    }
                )
                .bind(host, port)
                .sync()
                .channel()
        return (channel.localAddress() as InetSocketAddress).port
    }

    fun stop() {
        boss.shutdownGracefully()
        workers.shutdownGracefully()
    }

    private fun register(address: String): Boolean {
        val count = connections.merge(address, 1, Int::plus) ?: 1
        if (count <= maxPerAddress) {
            return true
        }
        deregister(address)
        return false
    }

    private fun deregister(address: String) {
        connections.computeIfPresent(address) { _, count -> (count - 1).takeIf { it > 0 } }
    }

    private inner class BrowserHandler : SimpleChannelInboundHandler<WebSocketFrame>() {
        private var address: String? = null
        private var game: Channel? = null
        private val waiting = ArrayDeque<ByteBuf>()

        override fun userEventTriggered(ctx: ChannelHandlerContext, evt: Any) {
            if (evt !is WebSocketServerProtocolHandler.HandshakeComplete) {
                super.userEventTriggered(ctx, evt)
                return
            }
            val visitor =
                evt.requestHeaders()[VISITOR_HEADER]
                    ?: (ctx.channel().remoteAddress() as InetSocketAddress).address.hostAddress
            if (!register(visitor)) {
                logger.info { "WebSocket connection refused: $maxPerAddress already open" }
                ctx.close()
                return
            }
            address = visitor
            connectGame(ctx)
        }

        private fun connectGame(ctx: ChannelHandlerContext) {
            val browser = ctx.channel()
            browser.config().isAutoRead = false
            Bootstrap()
                .group(browser.eventLoop())
                .channel(NioSocketChannel::class.java)
                .handler(GameHandler(browser))
                .connect("127.0.0.1", gamePort)
                .addListener(
                    ChannelFutureListener { future ->
                        when {
                            !future.isSuccess -> {
                                logger.warn { "WebSocket bridge cannot reach port $gamePort" }
                                browser.close()
                            }
                            !browser.isActive -> future.channel().close()
                            else -> {
                                game = future.channel()
                                while (waiting.isNotEmpty()) {
                                    future.channel().write(waiting.removeFirst())
                                }
                                future.channel().flush()
                                browser.config().isAutoRead = true
                            }
                        }
                    }
                )
        }

        override fun channelRead0(ctx: ChannelHandlerContext, frame: WebSocketFrame) {
            if (frame !is BinaryWebSocketFrame || address == null) {
                return
            }
            val content = frame.content().retain()
            val game = game
            if (game == null) {
                waiting += content
                return
            }
            game.writeAndFlush(content)
            ctx.channel().config().isAutoRead = game.isWritable
        }

        override fun channelWritabilityChanged(ctx: ChannelHandlerContext) {
            game?.config()?.isAutoRead = ctx.channel().isWritable
            super.channelWritabilityChanged(ctx)
        }

        override fun channelInactive(ctx: ChannelHandlerContext) {
            waiting.forEach(ByteBuf::release)
            waiting.clear()
            address?.let(::deregister)
            address = null
            game?.close()
            super.channelInactive(ctx)
        }

        override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
            logger.debug(cause) { "WebSocket connection failed" }
            ctx.close()
        }
    }

    private class GameHandler(private val browser: Channel) : ChannelInboundHandlerAdapter() {
        override fun channelRead(ctx: ChannelHandlerContext, msg: Any) {
            browser.writeAndFlush(BinaryWebSocketFrame(msg as ByteBuf))
            ctx.channel().config().isAutoRead = browser.isWritable
        }

        override fun channelWritabilityChanged(ctx: ChannelHandlerContext) {
            browser.config().isAutoRead = ctx.channel().isWritable
            super.channelWritabilityChanged(ctx)
        }

        override fun channelInactive(ctx: ChannelHandlerContext) {
            browser.close()
            super.channelInactive(ctx)
        }

        override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
            ctx.close()
        }
    }

    private companion object {
        /** The visitor's own address, set by Cloudflare on requests through the tunnel. */
        private const val VISITOR_HEADER = "CF-Connecting-IP"
        private const val MAX_HANDSHAKE_BYTES = 8 * 1024
        private const val MAX_MESSAGE_BYTES = 64 * 1024

        private val WS_CONFIG =
            WebSocketServerProtocolConfig.newBuilder()
                .websocketPath("/")
                .checkStartsWith(true)
                .maxFramePayloadLength(MAX_MESSAGE_BYTES)
                .build()

        private val logger = InlineLogger()
    }
}
