package dev.openrune.tools.droplist

import dev.openrune.OsrsCacheProvider
import dev.openrune.cache.filestore.definition.ModelDecoder
import dev.openrune.cache.filestore.definition.SpriteDecoder
import dev.openrune.definition.game.render.draw.Rasterizer3D
import dev.openrune.definition.game.render.draw.SpritePixels
import dev.openrune.definition.game.render.model.Model
import dev.openrune.definition.game.render.model.ModelContext
import dev.openrune.definition.game.render.util.JagexColor
import dev.openrune.definition.type.ItemType
import dev.openrune.definition.type.SpriteType
import dev.openrune.definition.type.TextureType
import dev.openrune.filesystem.Cache
import java.awt.image.BufferedImage
import kotlin.math.sqrt

private const val CANVAS = 36
private const val ICON_HEIGHT = 32
private const val ORIGIN = 16
private const val PROJECTION_ZOOM = 512
private const val SHADOW_COLOUR = 3153952
private const val HIDDEN = -2

/**
 * Draws an item as the inventory does. This replaces the library's `ItemSpriteFactory`, which
 * never draws faces with render priority 10 or 11 and so leaves some items blank.
 */
internal class ItemIconRenderer(cache: Cache, revision: Int) {
    private val items =
        mutableMapOf<Int, ItemType>().also {
            OsrsCacheProvider.ItemDecoder(revision).load(cache, it)
        }
    private val textures =
        mutableMapOf<Int, TextureType>().also {
            OsrsCacheProvider.TextureDecoder(revision).load(cache, it)
        }
    private val sprites = mutableMapOf<Int, SpriteType>().also { SpriteDecoder().load(cache, it) }
    private val models = ModelDecoder(cache)

    fun draw(id: Int): BufferedImage {
        val item = checkNotNull(items[id]) { "Not in the cache." }
        check(item.noteTemplateId == -1 && item.notedId == -1 && item.placeholderTemplate == -1) {
            "Notes and placeholders cannot be drawn."
        }
        val model = modelOf(item)

        // Two backgrounds tell transparent pixels apart from black ones.
        val sprite =
            SpritePixels.fromOpaquePasses(
                render(item, model, 0x000000),
                render(item, model, 0xffffff),
            )
        sprite.drawBorder(1)
        sprite.drawShadow(SHADOW_COLOUR)
        return sprite.toBufferedImage().getSubimage(0, 0, CANVAS, ICON_HEIGHT)
    }

    private fun modelOf(item: ItemType): Model {
        val mesh = checkNotNull(models.getModel(item.inventoryModel)) { "Model is missing." }
        if (item.resizeX != 128 || item.resizeY != 128 || item.resizeZ != 128) {
            mesh.resize(item.resizeX, item.resizeY, item.resizeZ)
        }
        item.originalColours?.zip(item.modifiedColours.orEmpty())?.forEach { (from, to) ->
            mesh.recolor(from.toShort(), to.toShort())
        }
        item.originalTextureColours?.zip(item.modifiedTextureColours.orEmpty())?.forEach {
            (from, to) ->
            mesh.retexture(from.toShort(), to.toShort())
        }
        return mesh.toModel(item.ambient + 64, item.contrast * 5 + 768, -50, -10, -50)
    }

    private fun render(item: ItemType, model: Model, background: Int): SpritePixels {
        val pixels = SpritePixels(CANVAS, CANVAS)
        val graphics =
            Rasterizer3D(textures, sprites).apply {
                setBrightness(JagexColor.BRIGHTNESS_MAX)
                setRasterBuffer(pixels.pixels, CANVAS, CANVAS)
                reset()
                setRasterClipping()
                setOffset(ORIGIN, ORIGIN)
                isGouraudShadingLowRes = false
                zoom = PROJECTION_ZOOM
            }
        pixels.pixels.fill(background)
        drawFaces(item, model, graphics)
        return pixels
    }

    private fun drawFaces(item: ItemType, model: Model, graphics: Rasterizer3D) {
        val context = ModelContext()
        model.calculateBoundsCylinder()
        val sine = item.zoom2d * Rasterizer3D.SINE[item.xan2d] shr 16
        val cosine = item.zoom2d * Rasterizer3D.COSINE[item.xan2d] shr 16
        fun project() {
            model.projectAndDraw(
                graphics,
                context,
                0,
                item.yan2d,
                item.zan2d,
                item.xan2d,
                item.xOffset2d,
                model.modelHeight / 2 + sine + item.yOffset2d,
                cosine + item.yOffset2d,
            )
        }

        val priorities = model.facePriorities
        if (priorities == null) {
            project()
            return
        }

        val colours = model.faceColors3.copyOf()
        model.facePriorities = null
        model.faceColors3.fill(HIDDEN)
        project()
        val order = faceOrder(model, context, priorities, colours)
        var start = 0
        while (start < order.size) {
            var end = start
            while (end < order.size && priorities[order[end]] == priorities[order[start]]) {
                model.faceColors3[order[end]] = colours[order[end]]
                end++
            }
            project()
            model.faceColors3.fill(HIDDEN)
            start = end
        }
        colours.copyInto(model.faceColors3)
        model.facePriorities = priorities
    }

    /**
     * The client's draw order: priorities 0 to 9 in turn, with the faces of 10 and then 11 slotted
     * in before priority 0, 3 and 5 while they lie further away than the faces around that point.
     */
    private fun faceOrder(
        model: Model,
        context: ModelContext,
        priorities: IntArray,
        colours: IntArray,
    ): List<Int> {
        val radius = radiusOf(model)
        val x = context.viewportYCoordinates
        val y = context.viewportXCoordinates
        val depth = IntArray(colours.size)
        val visible =
            colours.indices.filter { face ->
                val a = model.triangleVertex1[face]
                val b = model.triangleVertex2[face]
                val c = model.triangleVertex3[face]
                val z = context.viewportZCoordinates
                depth[face] = (z[a] + z[b] + z[c]) / 3 + radius
                colours[face] != HIDDEN &&
                    (x[a] - x[b]) * (y[c] - y[b]) - (x[c] - x[b]) * (y[a] - y[b]) > 0
            }
        val groups = visible.sortedByDescending { depth[it] }.groupBy { priorities[it] }

        fun average(first: Int, second: Int): Int {
            val faces = groups[first].orEmpty() + groups[second].orEmpty()
            return if (faces.isEmpty()) 0 else faces.sumOf { depth[it] } / faces.size
        }
        val limits = mapOf(0 to average(1, 2), 3 to average(3, 4), 5 to average(6, 8))
        val floating = ArrayDeque(groups[10].orEmpty() + groups[11].orEmpty())

        return buildList {
            for (priority in 0 until 10) {
                val limit = limits[priority]
                while (limit != null && floating.isNotEmpty() && depth[floating.first()] > limit) {
                    add(floating.removeFirst())
                }
                addAll(groups[priority].orEmpty())
            }
            addAll(floating)
        }
    }

    private fun radiusOf(model: Model): Int {
        var widest = 0
        for (i in 0 until model.vertexCount) {
            val x = model.verticesX[i]
            val z = model.verticesZ[i]
            widest = maxOf(widest, x * x + z * z)
        }
        val across = (sqrt(widest.toDouble()) + 0.99).toInt()
        val height = model.modelHeight
        return (sqrt((across * across + height * height).toDouble()) + 0.99).toInt()
    }
}
