package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Theme — Classic Chalkboard Emerald, Warm Ivory, Brass Gold & Crisp Slate
val EmeraldPrimaryLight = Color(0xFF0F5A3E)
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldPrimaryContainerLight = Color(0xFFCBEEDE)
val EmeraldOnPrimaryContainerLight = Color(0xFF05291B)

val BrassSecondaryLight = Color(0xFFB37B16)
val BrassOnSecondaryLight = Color(0xFFFFFFFF)
val BrassSecondaryContainerLight = Color(0xFFFDECC8)
val BrassOnSecondaryContainerLight = Color(0xFF362200)

val SlateTertiaryLight = Color(0xFF2B5B6C)
val SlateOnTertiaryLight = Color(0xFFFFFFFF)
val SlateTertiaryContainerLight = Color(0xFFD2EBF4)
val SlateOnTertiaryContainerLight = Color(0xFF0A2833)

val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFCE4E2)
val OnErrorContainerLight = Color(0xFF410002)

val IvoryBackgroundLight = Color(0xFFF7F5EF)
val InkOnBackgroundLight = Color(0xFF18221E)
val WhiteSurfaceLight = Color(0xFFFFFFFF)
val ParchmentSurfaceVariantLight = Color(0xFFEBE7DC)
val OliveSlateOnSurfaceVariantLight = Color(0xFF4F5D57)
val HairlineOutlineLight = Color(0xFFD6D1C4)
val SubtleOutlineVariantLight = Color(0xFFE5E0D5)

val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF3F0E8)
val SurfaceContainerLight = Color(0xFFECE8DE)
val SurfaceContainerHighLight = Color(0xFFE5E0D4)
val SurfaceContainerHighestLight = Color(0xFFDDD7C9)

// Dark Theme — Deep Slate Charcoal, Soft Mint Emerald & Warm Gold
val EmeraldPrimaryDark = Color(0xFF7AD8B0)
val EmeraldOnPrimaryDark = Color(0xFF033824)
val EmeraldPrimaryContainerDark = Color(0xFF0B462F)
val EmeraldOnPrimaryContainerDark = Color(0xFFBDFFE0)

val BrassSecondaryDark = Color(0xFFF0C36D)
val BrassOnSecondaryDark = Color(0xFF3E2900)
val BrassSecondaryContainerDark = Color(0xFF5A3D02)
val BrassOnSecondaryContainerDark = Color(0xFFFDECC8)

val SlateTertiaryDark = Color(0xFF9ACCE0)
val SlateOnTertiaryDark = Color(0xFF083443)
val SlateTertiaryContainerDark = Color(0xFF1E4959)
val SlateOnTertiaryContainerDark = Color(0xFFD2EBF4)

val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF7D241E)
val OnErrorContainerDark = Color(0xFFFCE4E2)

val CharcoalBackgroundDark = Color(0xFF101714)
val SoftIvoryOnBackgroundDark = Color(0xFFE8ECEA)
val ForestSurfaceDark = Color(0xFF16201C)
val ForestSurfaceVariantDark = Color(0xFF23312B)
val MutedMintOnSurfaceVariantDark = Color(0xFFAAB8B1)
val OutlineDark = Color(0xFF3C4C44)
val OutlineVariantDark = Color(0xFF28352F)

val SurfaceContainerLowestDark = Color(0xFF0C120F)
val SurfaceContainerLowDark = Color(0xFF151E1A)
val SurfaceContainerDark = Color(0xFF1B2621)
val SurfaceContainerHighDark = Color(0xFF22302A)
val SurfaceContainerHighestDark = Color(0xFF2B3B34)

@Immutable
data class ExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroText: Color,
    val heroSubtext: Color,
    val heroAccent: Color,
    val chartPalette: List<Color>,
    val statusPresent: Color,
    val statusLate: Color,
    val statusAbsent: Color,
)

val LightExtendedColors = ExtendedColors(
    income = Color(0xFF13734E),
    incomeContainer = Color(0xFFD8F3E6),
    expense = Color(0xFFB8372B),
    expenseContainer = Color(0xFFFBE2DF),
    warning = Color(0xFFA86F0C),
    warningContainer = Color(0xFFFEF0CF),
    heroStart = Color(0xFF0F5A3E),
    heroEnd = Color(0xFF083424),
    heroText = Color(0xFFF7F5EF),
    heroSubtext = Color(0xFFCDE5D9),
    heroAccent = Color(0xFFE6B85C),
    chartPalette = listOf(
        Color(0xFF0F5A3E),
        Color(0xFFB37B16),
        Color(0xFF2B5B6C),
        Color(0xFFB84A39),
        Color(0xFF547A5E),
        Color(0xFF6B5B8C),
        Color(0xFF8C6D46),
    ),
    statusPresent = Color(0xFF13734E),
    statusLate = Color(0xFFB37B16),
    statusAbsent = Color(0xFFB8372B),
)

val DarkExtendedColors = ExtendedColors(
    income = Color(0xFF6CE0B0),
    incomeContainer = Color(0xFF103F2C),
    expense = Color(0xFFF28B82),
    expenseContainer = Color(0xFF4D1F1C),
    warning = Color(0xFFF2C66D),
    warningContainer = Color(0xFF473308),
    heroStart = Color(0xFF0E4933),
    heroEnd = Color(0xFF07261A),
    heroText = Color(0xFFF3F6F4),
    heroSubtext = Color(0xFFBBD7CA),
    heroAccent = Color(0xFFF0C36D),
    chartPalette = listOf(
        Color(0xFF7AD8B0),
        Color(0xFFF0C36D),
        Color(0xFF8CC5DB),
        Color(0xFFF08A7B),
        Color(0xFF9AC49E),
        Color(0xFFB9A8DE),
        Color(0xFFD4B287),
    ),
    statusPresent = Color(0xFF6CE0B0),
    statusLate = Color(0xFFF0C36D),
    statusAbsent = Color(0xFFF28B82),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
