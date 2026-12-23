package com.pulse.music.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Determinate Material 3 Expressive wavy progress bar themed from [MaterialTheme.colorScheme].
 *
 * When [waveAmplitude] is > 0f, active progress animates with the Material Expressive wave while
 * 0% and 100% endpoints settle cleanly flat.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier.fillMaxWidth().height(10.dp),
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    waveAmplitude: Float = 1f,
) {
    LinearWavyProgressIndicator(
        progress = { progress().coerceIn(0f, 1f) },
        color = color,
        trackColor = trackColor,
        amplitude = { p -> if (waveAmplitude > 0f && p > 0f && p < 1f) waveAmplitude else 0f },
        modifier = modifier,
    )
}

/**
 * Indeterminate Material 3 Expressive wavy progress bar themed from [MaterialTheme.colorScheme].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveIndeterminateWavyBar(
    modifier: Modifier = Modifier.fillMaxWidth().height(10.dp),
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    LinearWavyProgressIndicator(
        color = color,
        trackColor = trackColor,
        modifier = modifier,
    )
}

/**
 * Indeterminate Material 3 Expressive circular wavy spinner for compact inline slots (buttons,
 * compact dialogs, status rows).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCircularWavySpinner(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    CircularWavyProgressIndicator(
        color = color,
        trackColor = trackColor,
        modifier = modifier,
    )
}

/**
 * Material 3 Expressive morphing polygon loading indicator themed from [MaterialTheme.colorScheme].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingSpinner(
    modifier: Modifier = Modifier,
    contained: Boolean = false,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    if (contained) {
        ContainedLoadingIndicator(
            modifier = modifier,
            polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons,
            containerColor = containerColor,
            indicatorColor = indicatorColor,
        )
    } else {
        LoadingIndicator(
            modifier = modifier,
            polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons,
            color = indicatorColor,
        )
    }
}
