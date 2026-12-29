package dev.openrune.tools.droplist

import dev.openrune.OsrsCacheProvider
import dev.openrune.cache.filestore.definition.ModelDecoder
import dev.openrune.cache.filestore.definition.SpriteDecoder
import dev.openrune.definition.Recolourable
import dev.openrune.definition.game.render.draw.Rasterizer3D
import dev.openrune.definition.game.render.draw.SpritePixels
import dev.openrune.definition.game.render.model.Model
import dev.openrune.definition.game.render.model.ModelContext
import dev.openrune.definition.game.render.util.JagexColor
import dev.openrune.definition.type.SpriteType
import dev.openrune.definition.type.TextureType
import dev.openrune.definition.type.model.ModelType
import dev.openrune.filesystem.Cache
import kotlin.math.sqrt

private const val HIDDEN = -2

/** Where the model's origin lands on the canvas, and how far everything is scaled up. */
internal data class Projection(
    val width: Int,
    val height: Int,
    val originX: Int,
    val originY: Int,
    val zoom: Int,
)

/** Angles run from 0 to 2047. */
internal data class ModelView(
    val yaw: Int,
    val roll: Int,
    val pitch: Int,
    val x: Int,
    val y: Int,
    val z: Int,
)

/**
 * Draws a model as the client does. The library's own `Model.draw` never draws faces with render
 * priority 10 or 11, which leaves holes in items and monsters.
 */
internal class ModelRenderer(cache: Cache, revision: Int) {
    private val textures =
        mutableMapOf<Int, TextureType>().also {
            OsrsCacheProvider.TextureDecoder(revision).load(cache, it)
        }
    private val sprites = mutableMapOf<Int, SpriteType>().also { SpriteDecoder().load(cache, it) }
    private val models = ModelDecoder(cache)

    fun mesh(id: Int): ModelType = checkNotNull(models.getModel(id)) { "Model $id is missing." }

    fun recolour(mesh: ModelType, colours: Recolourable) {
        colours.originalColours?.zip(colours.modifiedColours.orEmpty())?.forEach { (from, to) ->
            mesh.recolor(from.toShort(), to.toShort())
        }
        colours.originalTextureColours?.zip(colours.modifiedTextureColours.orEmpty())?.forEach {
            (from, to) ->
            mesh.retexture(from.toShort(), to.toShort())
        }
    }

    /** Two backgrounds tell transparent pixels apart from black ones. */
    fun draw(model: Model, view: ModelView, projection: Projection): SpritePixels =
        SpritePixels.fromOpaquePasses(
            render(model, view, projection, 0x000000),
            render(model, view, projection, 0xffffff),
        )

    private fun render(
        model: Model,
        view: ModelView,
        projection: Projection,
        background: Int,
    ): SpritePixels {
        val pixels = SpritePixels(projection.width, projection.height)
        val graphics =
            Rasterizer3D(textures, sprites).apply {
                setBrightness(JagexColor.BRIGHTNESS_MAX)
                setRasterBuffer(pixels.pixels, projection.width, projection.height)
                reset()
                setRasterClipping()
                setOffset(projection.originX, projection.originY)
                isGouraudShadingLowRes = false
                zoom = projection.zoom
            }
        pixels.pixels.fill(background)
        drawFaces(model, view, graphics)
        return pixels
    }

    private fun drawFaces(model: Model, view: ModelView, graphics: Rasterizer3D) {
        val context = ModelContext()
        fun project() {
            model.projectAndDraw(
                graphics,
                context,
                0,
                view.yaw,
                view.roll,
                view.pitch,
                view.x,
                view.y,
                view.z,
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
