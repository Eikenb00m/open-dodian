package dev.openrune.tools.droplist

import dev.openrune.cache.tools.item.ItemSpriteFactory
import dev.openrune.filesystem.Cache
import java.io.File
import javax.imageio.ImageIO

private const val ICON_WIDTH = 36
private const val ICON_HEIGHT = 32

/**
 * Draws each item as the client's inventory does. The library renders a square canvas with the
 * client's projection anchored top-left, so the rows below the inventory frame are cut off.
 */
internal fun writeIcons(liveCache: Cache, revision: Int, items: Set<Int>, directory: File) {
    val factory = ItemSpriteFactory.fromCache(liveCache, revision)
    directory.mkdirs()
    val failed = items.sorted().filterNot { id ->
        val sprite = runCatching { factory.item(id).create() }.getOrNull() ?: return@filterNot false
        val icon = sprite.getSubimage(0, 0, ICON_WIDTH, ICON_HEIGHT)
        ImageIO.write(icon, "png", File(directory, "$id.png"))
    }
    check(failed.isEmpty()) { "Could not draw icons for items: ${failed.joinToString()}" }
}
