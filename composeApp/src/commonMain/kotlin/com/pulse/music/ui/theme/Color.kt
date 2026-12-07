package com.pulse.music.ui.theme

import androidx.compose.ui.graphics.Color

// ===== Brand: Chocolate Truffle Palette =====

val chocolateCocoa = Color(0xFF713600)
val chocolateCaramel = Color(0xFFC05800)
val chocolateCream = Color(0xFFFDFBD4)
val chocolateEspresso = Color(0xFF38240D)

/**
 * Brand seed color for Pulse (Chocolate Truffle caramel accent).
 */
val seed = chocolateCaramel

// ===== Semantic colors =====

/** Liked/favorite state (warm caramelized amber — never pink). */
val favoriteColor = chocolateCaramel

/** Currently playing lyric line (warm vanilla cream). */
val lyricActiveColor = chocolateCream

val shimmerBackground = Color(0xFF141414)
val shimmerLine = Color(0xFF242424)

// Light-theme counterparts of the shimmer tokens.
val shimmerBackgroundLight = Color(0xFFF3F3F3)
val shimmerLineLight = Color(0xFFE5E5E5)

val overlay = Color(0x32000000)
val blackMoreOverlay = Color(0x8F000000)

// ===== Desktop shell =====
val desktopWindowDark = Color(0xFF000000)
val desktopWindowLight = Color(0xFFFFFFFF)
val desktopPanelDark = Color(0xFF0A0A0A)

// ===== Desktop window controls =====
val windowCloseButton = Color(0xFFD96B43)
val windowCloseButtonHover = Color(0xFFC05800)
val windowMinimiseButton = Color(0xFFE0A458)
val windowMinimiseButtonHover = Color(0xFFC98C3E)
val windowMaximiseButton = Color(0xFF9C6B30)
val windowMaximiseButtonHover = Color(0xFF845722)

// ===== Legacy =====
@Deprecated("Legacy storage bar color only — use MaterialTheme.colorScheme.primary in new code")
val md_theme_dark_primary = chocolateCaramel

