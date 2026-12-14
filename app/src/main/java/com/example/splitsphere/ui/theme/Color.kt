package com.example.splitsphere.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Fintech Palette
val DeepIndigo = Color(0xFF5146E5)
val SoftPurple = Color(0xFF8B7CF6)
val BackgroundLight = Color(0xFFF7F8FC)
val SurfaceLight = Color(0xFFFFFFFF)
val BackgroundDark = Color(0xFF0F111A)
val SurfaceDark = Color(0xFF1B1E2E)
val PositiveGreen = Color(0xFF16A36A)
val NegativeRed = Color(0xFFEF6262)
val PrimaryTextLight = Color(0xFF171A2C)
val SecondaryTextLight = Color(0xFF85899A)
val PrimaryTextDark = Color(0xFFF0F2F8)
val SecondaryTextDark = Color(0xFF9498AA)

// Solid color brushes (solid fills for clean fintech styling)
val PrimaryGradient = Brush.linearGradient(
    colors = listOf(DeepIndigo, DeepIndigo)
)

val SecondaryGradient = Brush.linearGradient(
    colors = listOf(NegativeRed, NegativeRed)
)

val HeaderGradient = Brush.linearGradient(
    colors = listOf(DeepIndigo, DeepIndigo)
)

val AccentGradient = Brush.linearGradient(
    colors = listOf(PositiveGreen, PositiveGreen)
)

val CardGradient1 = Brush.linearGradient(
    colors = listOf(SurfaceLight, SurfaceLight)
)

val CardGradient2 = Brush.linearGradient(
    colors = listOf(SurfaceLight, SurfaceLight)
)
