package com.pulse.music.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.poppins_bold
import pulsemusic.composeapp.generated.resources.poppins_medium
import pulsemusic.composeapp.generated.resources.poppins_regular

@Composable
fun fontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.poppins_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.poppins_medium, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.poppins_medium, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.poppins_bold, FontWeight.Bold, FontStyle.Normal),
    )

/**
 * When true, [typo] keeps the original always-light text colors (pure white titles, #A8A8A8 body)
 * regardless of theme. Immersive screens drawn over dark artwork provide `true` so their text stays
 * readable at light theme. Everything else leaves it false and gets theme-aware colors.
 */
val LocalForceDarkText = staticCompositionLocalOf { false }

/**
 * Pixel / Material 3 Expressive typography helpers used on Home, Search, and Mood/Genre surfaces.
 * Uses the multi-weight Poppins family with tight expressive tracking on headlines and open tracking
 * on eyebrows and subtitles.
 */
object PixelTypography {
    @Composable
    fun heroTitle(color: Color = MaterialTheme.colorScheme.onBackground): TextStyle =
        TextStyle(
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun eyebrow(color: Color = MaterialTheme.colorScheme.primary): TextStyle =
        TextStyle(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.25.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun sectionTitle(color: Color = MaterialTheme.colorScheme.onBackground): TextStyle =
        TextStyle(
            fontSize = 22.sp,
            lineHeight = 27.sp,
            letterSpacing = (-0.35).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun sectionSubtitle(color: Color = MaterialTheme.colorScheme.onSurfaceVariant): TextStyle =
        TextStyle(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.15.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun cardTitle(color: Color = MaterialTheme.colorScheme.onSurface): TextStyle =
        TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            letterSpacing = (-0.1).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun cardSubtitle(color: Color = MaterialTheme.colorScheme.onSurfaceVariant): TextStyle =
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.1.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun chipLabel(color: Color = Color.Unspecified): TextStyle =
        TextStyle(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.15.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily(),
            color = color,
        )

    @Composable
    fun genreTitle(color: Color = MaterialTheme.colorScheme.onSurface): TextStyle =
        TextStyle(
            fontSize = 15.sp,
            lineHeight = 19.sp,
            letterSpacing = (-0.15).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily(),
            color = color,
        )
}

@Composable
fun typo(
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    forceDark: Boolean = LocalForceDarkText.current,
): Typography {
    val fontFamily = fontFamily()

    // Titles were pure white, everything else muted gray (#A8A8A8) in the old dark-only palette.
    // forceDark keeps that; otherwise both come from the scheme (theme-aware light/dark).
    val titleColor = if (forceDark) Color.White else colorScheme.onBackground
    val bodyColor = if (forceDark) Color(0xFFA8A8A8) else colorScheme.onSurfaceVariant

    val typo =
        Typography(
            /***
             * This typo().is use for the title of the Playlist, Artist, Song, Album, etc. in Home, Mood, Genre, Playlist, etc.
             */
            titleSmall =
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    letterSpacing = (-0.05).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = titleColor,
                ),
            titleMedium =
                TextStyle(
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    letterSpacing = (-0.2).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = titleColor,
                ),
            titleLarge =
                TextStyle(
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.4).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = titleColor,
                ),
            bodySmall =
                TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    letterSpacing = 0.15.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            bodyMedium =
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    letterSpacing = 0.1.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            bodyLarge =
                TextStyle(
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            displayLarge =
                TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    letterSpacing = (-0.25).sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            headlineMedium =
                TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    letterSpacing = (-0.25).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            headlineLarge =
                TextStyle(
                    fontSize = 23.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.35).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            labelMedium =
                TextStyle(
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = 0.1.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            labelSmall =
                TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    letterSpacing = 0.15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                ),
            // ...
        )
    return typo
}
