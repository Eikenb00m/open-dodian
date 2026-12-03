package org.rsmod.content.other.login.pack

import dev.openrune.cache.BINARY
import dev.openrune.cache.tools.tasks.CacheTask
import dev.openrune.filesystem.Cache
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/**
 * Replaces the login screen background in the binary index. The client draws the left half of the
 * screen from one of these images and mirrors it for the right half: `titlewide.png`/`.jpg`
 * (545x671) in the current layout, `title.jpg` (383x503) in the classic one. All three are made
 * from the one uploaded 545x671 image.
 */
class PackTitleBackground(private val source: File) : CacheTask() {
    override fun init(cache: Cache) {
        val source = read()
        val full = source.width == WIDE_WIDTH * 2 && source.height == WIDE_HEIGHT
        val wide = if (full) cover(source, source.width, WIDE_HEIGHT) else cover(source, WIDE_WIDTH, WIDE_HEIGHT)
        val leftHalf = wide.getSubimage(0, 0, WIDE_WIDTH, WIDE_HEIGHT)
        val classic = cover(leftHalf, CLASSIC_WIDTH, CLASSIC_HEIGHT)
        val wideJpeg = jpeg(wide)
        val widePng = png(wide).takeIf { it.size <= MAX_GROUP_BYTES } ?: wideJpeg
        write(cache, "titlewide.png", widePng)
        write(cache, "titlewide.jpg", wideJpeg)
        write(cache, "title.jpg", jpeg(classic))
    }

    private fun read(): BufferedImage =
        ImageIO.read(source) ?: error("Login background is not a readable image: $source")

    private fun write(cache: Cache, name: String, bytes: ByteArray) {
        check(bytes.size <= MAX_GROUP_BYTES) { "Login background $name is ${bytes.size} bytes; the client rejects more than $MAX_GROUP_BYTES." }
        val group = cache.archiveId(BINARY, name)
        if (group >= 0) {
            cache.write(BINARY, group, 0, bytes)
        }
    }

    private fun cover(image: BufferedImage, width: Int, height: Int): BufferedImage {
        val scale = maxOf(width.toDouble() / image.width, height.toDouble() / image.height)
        val scaledW = Math.round(image.width * scale).toInt()
        val scaledH = Math.round(image.height * scale).toInt()
        val out = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.drawImage(image, (width - scaledW) / 2, (height - scaledH) / 2, scaledW, scaledH, null)
        g.dispose()
        return out
    }

    private fun png(image: BufferedImage): ByteArray =
        ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()

    private fun jpeg(image: BufferedImage): ByteArray {
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        val params = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = JPEG_QUALITY
        }
        val out = ByteArrayOutputStream()
        ImageIO.createImageOutputStream(out).use { stream ->
            writer.output = stream
            writer.write(null, IIOImage(image, null, null), params)
        }
        writer.dispose()
        return out.toByteArray()
    }

    private companion object {
        const val WIDE_WIDTH = 545
        const val WIDE_HEIGHT = 671
        const val CLASSIC_WIDTH = 383
        const val CLASSIC_HEIGHT = 503
        const val JPEG_QUALITY = 0.9f
        /** The client's cache refuses groups above this size and then hangs on "checking for updates". */
        const val MAX_GROUP_BYTES = 1_000_000
    }
}
