package com.trackr.app.domain.model

import kotlinx.serialization.Serializable

enum class ReleaseKind { Leaving, Sub, Dub }

@Serializable
data class ReleaseDate(val item: MediaItem, val kind: ReleaseKind, val note: String, val day: Long)

fun List<ReleaseDate>.change(value: ReleaseDate, remove: Boolean): List<ReleaseDate> {
    val others = filterNot { it.item.key == value.item.key && it.kind == value.kind && it.note.equals(value.note, true) }
    return if (remove) others else others + value
}
