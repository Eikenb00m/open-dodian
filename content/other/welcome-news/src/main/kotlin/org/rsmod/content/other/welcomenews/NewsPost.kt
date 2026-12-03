package org.rsmod.content.other.welcomenews

import java.time.LocalDateTime

internal data class NewsPost(
    val id: Int,
    val title: String,
    val body: String,
    val publishedAt: LocalDateTime,
)
