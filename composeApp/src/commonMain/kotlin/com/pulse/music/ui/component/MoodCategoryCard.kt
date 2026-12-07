package com.pulse.music.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pulse.music.extension.angledGradientBackground
import com.pulse.music.ui.theme.PixelTypography
import org.jetbrains.compose.resources.painterResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.monochrome

/**
 * Pixel / Material 3 Expressive Mood & Genre category tile featuring soft tonal gradients,
 * expressive corner morphing on press, floating squircle cover art, and a subtle brand badge.
 */
@Composable
fun MoodCategoryCard(
    title: String,
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val badge = painterResource(Res.drawable.monochrome)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 24.dp,
        animationSpec = PixelMotion.SpringDpBouncy,
        label = "moodCardRadius",
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val baseColors = playlistTitleGradient(title)
    val pixelSurfaceTint = MaterialTheme.colorScheme.primary
    val cardGradient =
        remember(baseColors, pixelSurfaceTint) {
            baseColors.mapIndexed { idx, color ->
                val blended = if (idx == 0) lerp(color, pixelSurfaceTint, 0.14f) else color
                // Ensure sufficient contrast for white genre titles across wallpaper/light palettes.
                if (blended.luminance() > 0.36f) lerp(blended, Color(0xFF10131C), 0.38f) else blended
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(1.9f)
                .pixelTapScale(interactionSource, pressedScale = 0.94f, hoveredScale = 1.025f)
                .clip(cardShape)
                .angledGradientBackground(
                    colors = cardGradient,
                    degrees = 135f,
                ).border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = cardShape,
                ).drawBehind {
                    val radius = (size.height * 0.11f).coerceAtMost(14.dp.toPx())
                    val centerX = size.width - radius * 2.0f
                    val centerY = radius * 2.0f
                    val badgeSize = size.copy(width = radius * 2.8f, height = radius * 2.8f)
                    translate(
                        left = centerX - badgeSize.width / 2f,
                        top = centerY - badgeSize.height / 2f,
                    ) {
                        with(badge) {
                            draw(badgeSize, alpha = 0.24f)
                        }
                    }
                }.clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 6.dp, y = 10.dp)
                        .size(66.dp)
                        .rotate(-14f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = 14.dp,
                        top = 14.dp,
                        bottom = 12.dp,
                        end = if (artworkUrl != null) 52.dp else 32.dp,
                    ),
        ) {
            Text(
                text = title,
                style = PixelTypography.genreTitle(Color.White),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier =
                    Modifier
                        .width(18.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.6f)),
            )
        }
    }
}
