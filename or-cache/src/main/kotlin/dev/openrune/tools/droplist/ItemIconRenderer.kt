package dev.openrune.tools.droplist

import dev.openrune.OsrsCacheProvider
import dev.openrune.definition.game.render.draw.Rasterizer3D
import dev.openrune.definition.game.render.model.Model
import dev.openrune.definition.type.ItemType
import dev.openrune.filesystem.Cache
import java.awt.image.BufferedImage

private const val CANVAS = 36
private const val ICON_HEIGHT = 32
private const val ORIGIN = 16
private const val PROJECTION_ZOOM = 512
private const val SHADOW_COLOUR = 3153952
private val PROJECTION = Projection(CANVAS, CANVAS, ORIGIN, ORIGIN, PROJECTION_ZOOM)

/** Draws an item as the inventory does. */
internal class ItemIconRenderer(
    cache: Cache,
    revision: Int,
    private val renderer: ModelRenderer,
) {
    private val items =
        mutableMapOf<Int, ItemType>().also {
            OsrsCacheProvider.ItemDecoder(revision).load(cache, it)
        }

    fun draw(id: Int): BufferedImage {
        val item = checkNotNull(items[id]) { "Not in the cache." }
        check(item.noteTemplateId == -1 && item.notedId == -1 && item.placeholderTemplate == -1) {
            "Notes and placeholders cannot be drawn."
        }
        val model = modelOf(item)
        val sprite = renderer.draw(model, viewOf(item, model), PROJECTION)
        sprite.drawBorder(1)
        sprite.drawShadow(SHADOW_COLOUR)
        return sprite.toBufferedImage().getSubimage(0, 0, CANVAS, ICON_HEIGHT)
    }

    private fun modelOf(item: ItemType): Model {
        val mesh = renderer.mesh(item.inventoryModel)
        if (item.resizeX != 128 || item.resizeY != 128 || item.resizeZ != 128) {
            mesh.resize(item.resizeX, item.resizeY, item.resizeZ)
        }
        renderer.recolour(mesh, item)
        return mesh.toModel(item.ambient + 64, item.contrast * 5 + 768, -50, -10, -50)
    }

    private fun viewOf(item: ItemType, model: Model): ModelView {
        model.calculateBoundsCylinder()
        val sine = item.zoom2d * Rasterizer3D.SINE[item.xan2d] shr 16
        val cosine = item.zoom2d * Rasterizer3D.COSINE[item.xan2d] shr 16
        return ModelView(
            yaw = item.yan2d,
            roll = item.zan2d,
            pitch = item.xan2d,
            x = item.xOffset2d,
            y = model.modelHeight / 2 + sine + item.yOffset2d,
            z = cosine + item.yOffset2d,
        )
    }
}
