package com.pulse.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.pulse.music.Platform
import com.pulse.music.getPlatform
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.manikandan.domain.manager.DataStoreManager
import com.pulse.music.expect.ui.SystemBarAppearanceEffect
import com.pulse.music.expect.ui.platformDynamicColorScheme

/**
 * Semantic colors that sit outside the Material 3 ColorScheme.
 * Read them via [LocalAppColors] inside composables.
 */
@Immutable
data class AppColors(
    val favorite: Color,
    val lyricActive: Color,
    val shimmerBackground: Color,
    val shimmerLine: Color,
    val overlay: Color,
    val overlayHeavy: Color,
)

private val DarkAppColors =
    AppColors(
        favorite = favoriteColor,
        lyricActive = lyricActiveColor,
        shimmerBackground = shimmerBackground,
        shimmerLine = shimmerLine,
        overlay = overlay,
        overlayHeavy = blackMoreOverlay,
    )

// Overlays stay dark in both themes: they cover artwork, where content is always light.
private val LightAppColors =
    DarkAppColors.copy(
        shimmerBackground = shimmerBackgroundLight,
        shimmerLine = shimmerLineLight,
    )

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/** True in dark theme. Provided by [AppTheme] so platform glass (blur/tint) can adapt reliably. */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * Whether liquid-glass surfaces may actually draw glass.
 *
 * Provided by [AppTheme] from the user's setting; the default is true so previews and anything
 * composed outside [AppTheme] keep today's look. The setting row is Android-only, so Desktop always
 * provides true — its capsule player and detail-screen buttons are glass by design, with no switch.
 */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

/** True when High Performance Mode is enabled to maximize frame pacing and responsiveness (default ON). */
val LocalHighPerformanceMode = staticCompositionLocalOf { true }

/** True when decorative motion, infinite shimmers, and ambient pulses should be minimized. */
val LocalReduceAnimations = staticCompositionLocalOf { false }

/**
 * Header haze blur is disabled on Android (hardware/battery heavy) and when High Performance Mode
 * is active, falling back to an opaque-tinted surface bar.
 */
@Composable
fun rememberAppHeaderBlurEnabled(): Boolean =
    getPlatform() != Platform.Android && !LocalHighPerformanceMode.current

/**
 * True when offscreen layer-backdrop capture should run for glass surfaces. Disabled whenever
 * Liquid Glass is off, and disabled on Desktop while High Performance Mode is active.
 */
@Composable
fun rememberLayerBackdropEnabled(): Boolean =
    LocalLiquidGlassEnabled.current &&
        (getPlatform() != Platform.Desktop || !LocalHighPerformanceMode.current)

/** True when infinite ambient/decorative motion should be simplified or paused. */
@Composable
fun rememberReducedMotion(): Boolean = LocalReduceAnimations.current || LocalHighPerformanceMode.current

/**
 * The dark scheme to use for immersive screens while the app itself is on the light theme.
 * Provided by [AppTheme], consumed by [ForceDarkContent]; null only outside of [AppTheme].
 */
val LocalForcedDarkColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/** Parses "RRGGBB" or "AARRGGBB" (optionally "#"-prefixed) into a [Color]; null if malformed. */
fun parseThemeColorHex(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    val argb =
        when (clean.length) {
            6 -> "FF$clean"
            8 -> clean
            else -> return null
        }
    return argb.toLongOrNull(16)?.let { Color(it) }
}

/**
 * Neutral surfaces for the light theme, on a pure neutral-grey ramp (R=G=B, no seed tint);
 * primary/secondary/tertiary stay seed-derived. The page background is #FAFAFA (neutral tone 98,
 * the Material 3 stance) rather than pure white: a full-bleed #FFFFFF expanse glares on a large
 * desktop window, and even Apple — who pins systemBackground to white — puts #F2F2F7 behind
 * list pages. Pure white is kept for surfaceBright/surfaceContainerLowest so cards and sheets
 * still have a brighter-than-page tier to lift onto. Dark stays pure-black AMOLED: black does
 * not glare and saves OLED.
 */
private fun ColorScheme.withNeutralLightSurfaces(): ColorScheme =
    copy(
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1A1108),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A1108),
        surfaceVariant = Color(0xFFF5F4F2),
        onSurfaceVariant = Color(0xFF5D4B38),
        surfaceTint = primary,
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFF0EFEC),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFF4F4F4),
        surfaceContainerHigh = Color(0xFFEEEEEE),
        surfaceContainerHighest = Color(0xFFE5E5E5),
        outline = Color(0xFF8D6740),
        outlineVariant = Color(0xFFDCD8D2),
        inverseSurface = Color(0xFF141414),
        inverseOnSurface = Color(0xFFFFFFFF),
    )

val ChocolateTruffleLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = chocolateCocoa,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF7EBDD),
        onPrimaryContainer = Color(0xFF38240D),
        inversePrimary = Color(0xFFE08334),
        secondary = chocolateCaramel,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF4EDE4),
        onSecondaryContainer = Color(0xFF38240D),
        tertiary = Color(0xFF8D4400),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF7E5CE),
        onTertiaryContainer = Color(0xFF38240D),
        error = Color(0xFFB33A19),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFCE8E2),
        onErrorContainer = Color(0xFF4A190B),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1A1108),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A1108),
        surfaceVariant = Color(0xFFF5F4F2),
        onSurfaceVariant = Color(0xFF5D4B38),
        surfaceTint = chocolateCaramel,
        inverseSurface = Color(0xFF141414),
        inverseOnSurface = Color(0xFFFFFFFF),
        outline = Color(0xFF8D6740),
        outlineVariant = Color(0xFFDCD8D2),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFF0EFEC),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFF4F4F4),
        surfaceContainerHigh = Color(0xFFEEEEEE),
        surfaceContainerHighest = Color(0xFFE5E5E5),
    )

val ChocolateTruffleDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFE08334),
        onPrimary = Color(0xFF1A0D00),
        primaryContainer = chocolateCocoa,
        onPrimaryContainer = Color(0xFFFFFFFF),
        inversePrimary = chocolateCaramel,
        secondary = chocolateCaramel,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF24160A),
        onSecondaryContainer = chocolateCream,
        tertiary = chocolateCaramel,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF3B2008),
        onTertiaryContainer = Color(0xFFFFFFFF),
        error = Color(0xFFE07A4B),
        onError = Color(0xFF1A0D00),
        errorContainer = Color(0xFF4F220E),
        onErrorContainer = Color(0xFFFFFFFF),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF000000),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF161616),
        onSurfaceVariant = Color(0xFFCCBFA8),
        surfaceTint = chocolateCaramel,
        inverseSurface = Color(0xFFFFFFFF),
        inverseOnSurface = Color(0xFF000000),
        outline = chocolateCocoa,
        outlineVariant = Color(0xFF2A231C),
        surfaceBright = Color(0xFF1E1E1E),
        surfaceDim = Color(0xFF000000),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0B0B0B),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1B1612),
        surfaceContainerHighest = Color(0xFF251E17),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(
    themeMode: String = DataStoreManager.THEME_MODE_LIGHT,
    themeColorSource: String = DataStoreManager.THEME_COLOR_DEFAULT,
    customThemeColor: Color? = null,
    liquidGlassEnabled: Boolean = true,
    highPerformanceMode: Boolean = true,
    reduceAnimations: Boolean = false,
    content:
        @Composable()
        () -> Unit,
) {
    val isDark = isDarkTheme(themeMode)
    val wallpaperScheme =
        if (themeColorSource == DataStoreManager.THEME_COLOR_WALLPAPER) {
            platformDynamicColorScheme(isDark)
        } else {
            null
        }
    val customSeedColor =
        if (themeColorSource == DataStoreManager.THEME_COLOR_CUSTOM) {
            customThemeColor ?: chocolateCaramel
        } else {
            null
        }
    val colorScheme =
        when {
            wallpaperScheme != null -> wallpaperScheme
            customSeedColor != null ->
                rememberDynamicColorScheme(
                    seedColor = customSeedColor,
                    isDark = isDark,
                    isAmoled = isDark,
                    style = PaletteStyle.Vibrant,
                    modifyColorScheme = { cs ->
                        if (isDark) {
                            cs.copy(
                                background = Color(0xFF000000),
                                surface = Color(0xFF000000),
                                surfaceDim = Color(0xFF000000),
                                surfaceContainerLowest = Color(0xFF000000),
                                surfaceContainerLow = Color(0xFF0B0B0B),
                                surfaceContainer = Color(0xFF121212),
                                surfaceContainerHigh = Color(0xFF1B1612),
                                surfaceContainerHighest = Color(0xFF251E17),
                                outlineVariant = Color(0xFF2A231C),
                            )
                        } else {
                            cs.withNeutralLightSurfaces()
                        }
                    },
                )
            else -> if (isDark) ChocolateTruffleDarkColorScheme else ChocolateTruffleLightColorScheme
        }
    val forcedDarkScheme =
        if (isDark && customSeedColor == null && wallpaperScheme == null) {
            ChocolateTruffleDarkColorScheme
        } else if (customSeedColor != null) {
            rememberDynamicColorScheme(
                seedColor = customSeedColor,
                isDark = true,
                isAmoled = true,
                style = PaletteStyle.Vibrant,
                modifyColorScheme = { cs ->
                    cs.copy(
                        background = Color(0xFF000000),
                        surface = Color(0xFF000000),
                        surfaceDim = Color(0xFF000000),
                        surfaceContainerLowest = Color(0xFF000000),
                        surfaceContainerLow = Color(0xFF0B0B0B),
                        surfaceContainer = Color(0xFF121212),
                        surfaceContainerHigh = Color(0xFF1B1612),
                        surfaceContainerHighest = Color(0xFF251E17),
                        outlineVariant = Color(0xFF2A231C),
                    )
                },
            )
        } else {
            ChocolateTruffleDarkColorScheme
        }
    SystemBarAppearanceEffect(isDark)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        content = {
            CompositionLocalProvider(
                LocalRippleConfiguration provides SoftRippleConfiguration,
                LocalContentColor provides colorScheme.onSurfaceVariant,
                LocalAppColors provides if (isDark) DarkAppColors else LightAppColors,
                LocalIsDarkTheme provides isDark,
                LocalForcedDarkColorScheme provides forcedDarkScheme,
                LocalLiquidGlassEnabled provides liquidGlassEnabled,
                LocalHighPerformanceMode provides highPerformanceMode,
                LocalReduceAnimations provides reduceAnimations,
                content = content,
            )
        },
        typography = typo(colorScheme),
    )
}

/**
 * A quieter ripple than the Material default, applied app-wide.
 *
 * Material 3's own alphas are tuned for light surfaces; on the near-black background this app
 * uses they read as a grey flash rather than a touch response. Each value is roughly 40% of
 * the default — enough to register the touch, not enough to wash the surface.
 *
 * The colour is left unspecified on purpose, so the ripple keeps deriving from LocalContentColor
 * and stays correct inside [ForceDarkContent] subtrees, which run a different scheme.
 *
 * This reaches bare `Modifier.clickable` too, not just Material components: MaterialTheme
 * already provides `material3.ripple()` as LocalIndication, and that is the one indication that
 * reads this configuration. Nothing extra has to be provided for it.
 *
 * The (color, rippleAlpha) constructor is deprecated in favour of one that also takes a `focus`,
 * but that three-argument version is internal to material3, and the two public replacements —
 * (color) and (focus, color) — drop rippleAlpha entirely. Adjusting ripple alpha therefore has
 * no non-deprecated path in this version, so the warning is suppressed rather than designed
 * around. Revisit once material3 opens up the full constructor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
private val SoftRippleConfiguration =
    RippleConfiguration(
        // Colour is deliberately left alone. Ripple derives it from LocalContentColor, which is
        // light on the dark theme and dark on the light one — always contrasting with what it
        // covers. Pinning a dark grey here instead made the ripple paint *darker* than the black
        // surface underneath, so a tap read as a sooty smudge rather than a highlight.
        // Alpha is the only lever that softens without changing which way the contrast runs.
        rippleAlpha =
            RippleAlpha(
                draggedAlpha = 0.10f,
                focusedAlpha = 0.08f,
                hoveredAlpha = 0.07f,
                pressedAlpha = 0.11f,
            ),
    )

/**
 * Wraps immersive screens — artist, album, playlist, local playlist, podcast and the players — which
 * always draw over dark artwork and must therefore render dark even on the light theme.
 *
 * [LocalForceDarkText] alone is not enough: it only recolors text through [typo]. Icons, buttons and
 * every other Material default read [LocalContentColor] and [MaterialTheme.colorScheme], which at
 * light theme resolve to dark-on-light and turn grey and unreadable over the artwork. Providing the
 * dark scheme here fixes the whole subtree in one place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ForceDarkContent(content: @Composable () -> Unit) {
    val darkScheme = LocalForcedDarkColorScheme.current ?: MaterialTheme.colorScheme
    MaterialExpressiveTheme(
        colorScheme = darkScheme,
        content = {
            CompositionLocalProvider(
                LocalForceDarkText provides true,
                LocalIsDarkTheme provides true,
                LocalContentColor provides darkScheme.onSurfaceVariant,
                LocalAppColors provides DarkAppColors,
                content = content,
            )
        },
        typography = typo(darkScheme, forceDark = true),
    )
}

/**
 * Resolves the stored theme mode to a plain boolean.
 *
 * Pulled out of [AppTheme] so chrome living *outside* it can ask the same question — the desktop
 * title bar is drawn before AppTheme is entered, so it has no MaterialTheme to read and would
 * otherwise need its own copy of this `when`.
 */
@Composable
fun isDarkTheme(themeMode: String): Boolean =
    when (themeMode) {
        DataStoreManager.THEME_MODE_DARK -> true
        DataStoreManager.THEME_MODE_SYSTEM -> isSystemInDarkTheme()
        else -> false
    }
