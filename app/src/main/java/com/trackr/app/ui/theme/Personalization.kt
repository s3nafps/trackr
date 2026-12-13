package com.trackr.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class Accent(val bright: Color, val deep: Color) {
    Lime(Color(0xFFE2FB58), Color(0xFF485900)),
    Orange(Color(0xFFFFAC58), Color(0xFF903C00)),
    Red(Color(0xFFFF7979), Color(0xFFA12032)),
    Mint(Color(0xFF67EBC3), Color(0xFF00634D))
}

enum class Shelf(val label: String) {
    Featured("Featured"), Queue("Continue watching"), Picks("Tonight’s Pick"), Releases("Upcoming releases"),
    Movies("Movies"), Shows("TV shows"), Personal("For You"), Anime("Trending anime"), Airing("Anime schedule")
}

@Serializable
data class Personalization(
    val accent: Accent = Accent.Lime,
    val black: Boolean = false,
    val compact: Boolean = false,
    val haptics: Boolean = true,
    val order: List<Shelf> = Shelf.entries.toList(),
    val hidden: Set<Shelf> = emptySet(),
) {
    val shelves get() = (order + Shelf.entries).distinct()
}

val LocalDesign = staticCompositionLocalOf { Personalization() }
val LocalUpdateDesign = staticCompositionLocalOf<(Personalization) -> Unit> { {} }
