package dev.openrune.tools.droplist

import dev.openrune.OsrsCacheProvider
import dev.openrune.definition.game.render.draw.Rasterizer3D
import dev.openrune.definition.game.render.draw.SpritePixels
import dev.openrune.definition.type.NpcType
import dev.openrune.definition.type.model.ModelType
import dev.openrune.filesystem.Cache
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import java.awt.Rectangle
import java.awt.image.BufferedImage
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val MONSTER_WIDTH = 128
private const val MONSTER_HEIGHT = 150

private const val OVERSAMPLING = 4
private const val MARGIN = 24
private const val FIT_WIDTH = MONSTER_WIDTH * OVERSAMPLING
private const val FIT_HEIGHT = MONSTER_HEIGHT * OVERSAMPLING
private const val CANVAS_WIDTH = FIT_WIDTH + 2 * MARGIN
private const val CANVAS_HEIGHT = FIT_HEIGHT + 2 * MARGIN

/** Projected points are whole pixels, so the fit aims just inside the box. */
private const val SLACK = 4

/** 0 is head-on and -90 looks fully to the right, where the list shows the drops. */
private const val YAW_DEGREES = -40

/** 0 is level with the monster and 90 is straight from above. */
private const val PITCH_DEGREES = 28

/** Models stored turned away from the others, with the degrees that bring them back. */
private val TURNED = mapOf("npc.slayer_abberant_spectre_1" to -90)

/**
 * Render priorities of attack effects that only the animations hide. Venenatis has a spiral far
 * above her (5) and a disc under the ground (1), next to which she would be tiny.
 */
private val EFFECTS = mapOf("npc.venenatis" to setOf(1, 5))

private const val PITCH = PITCH_DEGREES * 2048 / 360
private const val CAMERA_DISTANCE = 8
private const val FIRST_FILL = 0.9

/** Draws a monster in the rest pose of its model, as large as the box allows. */
internal class MonsterRenderer(cache: Cache, revision: Int, private val renderer: ModelRenderer) {
    private val npcs =
        mutableMapOf<Int, NpcType>().also { OsrsCacheProvider.NPCDecoder(revision).load(cache, it) }

    fun draw(symbol: String): BufferedImage {
        val id = symbol.asRSCM(RSCMType.NPC)
        val npc = withModels(checkNotNull(npcs[id]) { "$symbol is not in the cache." })
        val mesh = meshOf(npc)
        EFFECTS[symbol]?.let { hidden -> mesh.removeTrianglesByPriority { it in hidden } }
        val xs = checkNotNull(mesh.vertexPositionsX)
        val ys = checkNotNull(mesh.vertexPositionsY)
        val zs = checkNotNull(mesh.vertexPositionsZ)
        val middle = (ys.min() + ys.max()) / 2
        val radius =
            xs.indices
                .maxOf { hypot(hypot(xs[it].toDouble(), zs[it].toDouble()), ys[it] - middle + 0.0) }
                .roundToInt()
                .coerceAtLeast(1)
        val distance = radius * CAMERA_DISTANCE
        val view =
            ModelView(
                yaw = angleOf(YAW_DEGREES + TURNED.getOrDefault(symbol, 0)),
                roll = 0,
                pitch = PITCH,
                x = 0,
                y = -middle + (distance * Rasterizer3D.SINE[PITCH] shr 16),
                z = distance * Rasterizer3D.COSINE[PITCH] shr 16,
            )
        val model = mesh.toModel(npc.ambient + 64, npc.contrast * 5 + 850, -30, -50, -30)
        model.calculateBoundsCylinder()

        var projection =
            Projection(
                CANVAS_WIDTH,
                CANVAS_HEIGHT,
                CANVAS_WIDTH / 2,
                CANVAS_HEIGHT / 2,
                (CANVAS_WIDTH / 2 * FIRST_FILL * distance / radius).toInt(),
            )
        // The second fit corrects the rounding of the first, small drawing.
        repeat(2) { projection = fit(projection, boundsOf(renderer.draw(model, view, projection))) }

        val sprite = renderer.draw(model, view, projection)
        val bounds = boundsOf(sprite)
        val image = sprite.toBufferedImage()
        val picture = shrink(image.getSubimage(bounds.x, bounds.y, bounds.width, bounds.height))
        check(picture.width <= MONSTER_WIDTH && picture.height <= MONSTER_HEIGHT) {
            "The picture is ${picture.width} by ${picture.height}."
        }
        return picture
    }

    private fun angleOf(degrees: Int): Int = Math.floorMod(degrees * 2048 / 360, 2048)

    /** An npc that changes with a varbit or varp has no models, only its variants do. */
    private fun withModels(npc: NpcType): NpcType {
        if (!npc.models.isNullOrEmpty()) {
            return npc
        }
        val variants = listOf(npc.multiDefault) + npc.transforms.orEmpty()
        return checkNotNull(variants.mapNotNull(npcs::get).find { !it.models.isNullOrEmpty() }) {
            "No models."
        }
    }

    private fun meshOf(npc: NpcType): ModelType {
        val parts = npc.models.orEmpty().filter { it != -1 }.map(renderer::mesh)
        check(parts.isNotEmpty()) { "No models." }
        val mesh = parts.singleOrNull() ?: ModelType().apply { append(parts) }
        renderer.recolour(mesh, npc)
        if (npc.widthScale != 128 || npc.heightScale != 128) {
            mesh.resize(npc.widthScale, npc.heightScale, npc.widthScale)
        }
        return mesh
    }

    private fun boundsOf(sprite: SpritePixels): Rectangle {
        val bounds = checkNotNull(sprite.contentBounds()) { "The picture is fully transparent." }
        val inside = Rectangle(1, 1, sprite.width - 2, sprite.height - 2)
        check(inside.contains(bounds)) { "The picture is cut off." }
        return bounds
    }

    private fun fit(from: Projection, bounds: Rectangle): Projection {
        val scale =
            minOf(
                (FIT_WIDTH - SLACK) / bounds.width.toDouble(),
                (FIT_HEIGHT - SLACK) / bounds.height.toDouble(),
            )
        return from.copy(
            originX = (CANVAS_WIDTH / 2 + (from.originX - bounds.centerX) * scale).roundToInt(),
            originY = (CANVAS_HEIGHT / 2 + (from.originY - bounds.centerY) * scale).roundToInt(),
            zoom = (from.zoom * scale).toInt(),
        )
    }
}

/** Averages blocks of pixels, weighted by opacity so that no dark edge appears. */
private fun shrink(large: BufferedImage): BufferedImage {
    val width = (large.width + OVERSAMPLING - 1) / OVERSAMPLING
    val height = (large.height + OVERSAMPLING - 1) / OVERSAMPLING
    val small = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
    for (y in 0 until height) {
        for (x in 0 until width) {
            small.setRGB(x, y, averageOf(large, x * OVERSAMPLING, y * OVERSAMPLING))
        }
    }
    return small
}

private fun averageOf(image: BufferedImage, left: Int, top: Int): Int {
    var alpha = 0
    var red = 0
    var green = 0
    var blue = 0
    for (y in top until minOf(top + OVERSAMPLING, image.height)) {
        for (x in left until minOf(left + OVERSAMPLING, image.width)) {
            val pixel = image.getRGB(x, y)
            val opacity = pixel ushr 24
            alpha += opacity
            red += (pixel shr 16 and 0xff) * opacity
            green += (pixel shr 8 and 0xff) * opacity
            blue += (pixel and 0xff) * opacity
        }
    }
    if (alpha == 0) {
        return 0
    }
    val opacity = alpha / (OVERSAMPLING * OVERSAMPLING)
    return (opacity shl 24) or (red / alpha shl 16) or (green / alpha shl 8) or (blue / alpha)
}
