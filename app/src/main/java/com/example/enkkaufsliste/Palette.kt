package com.example.enkkaufsliste

import androidx.compose.ui.graphics.Color

val PaletteNames = listOf(
    "Grün", "Blau", "Violett", "Rot", "Orange", "Türkis", "Pink", "Grau"
)

val PaletteColors = listOf(
    Color(0xFF1F6F4A),
    Color(0xFF1F5F9F),
    Color(0xFF6A3FA0),
    Color(0xFFB23A3A),
    Color(0xFFB35C00),
    Color(0xFF0F766E),
    Color(0xFFA8347A),
    Color(0xFF4A5560)
)

fun paletteColor(index: Int): Color = PaletteColors.getOrElse(index) { PaletteColors[0] }