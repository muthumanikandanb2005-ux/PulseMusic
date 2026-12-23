package com.pulse.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.Update
import com.pulse.music.viewModel.SharedViewModel

@Composable
fun AppUpdateDialog(viewModel: SharedViewModel) {
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()

    val update = availableUpdate
    if (update != null && showUpdateDialog) {
        val isDownloading = updateDownloadState is SharedViewModel.UpdateDownloadState.Downloading
        val isReady = updateDownloadState is SharedViewModel.UpdateDownloadState.ReadyToInstall
        val colors = MaterialTheme.colorScheme
        val typography = MaterialTheme.typography
        val shapes = MaterialTheme.shapes
        val highlights = remember(update.tagName, update.changelog, update.body) { update.summaryLines(maxLines = 5) }

        AlertDialog(
            onDismissRequest = {
                if (!isDownloading && !isReady) {
                    viewModel.dismissUpdate()
                }
            },
            shape = shapes.extraLarge,
            containerColor = colors.surfaceContainerHigh,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            icon = {
                Surface(
                    shape = shapes.large,
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = PulseIcons.Update,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            },
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = update.displayTitle(),
                        style = typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                    ) {
                        Text(
                            text = update.tagName,
                            style = typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = shapes.large,
                        color = colors.surfaceContainer,
                        contentColor = colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "What's new in this update",
                                style = typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                            if (highlights.isNotEmpty()) {
                                highlights.forEach { line ->
                                    Text(
                                        text = "• $line",
                                        style = typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            } else {
                                Text(
                                    text = "• Playback stability, Material 3 Expressive UI, synced lyrics & canvas video fixes.",
                                    style = typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    when (val state = updateDownloadState) {
                        is SharedViewModel.UpdateDownloadState.Downloading -> {
                            val percent = (state.progress * 100).toInt().coerceIn(0, 100)
                            val mbDown = ((state.downloadedBytes * 10L) / (1024L * 1024L)).toFloat() / 10f
                            val mbTot = ((state.totalBytes * 10L) / (1024L * 1024L)).toFloat() / 10f

                            Surface(
                                shape = shapes.large,
                                color = colors.surfaceContainer,
                                contentColor = colors.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (state.totalBytes > 0L || state.progress > 0f) {
                                        ExpressiveWavyProgressBar(
                                            progress = { state.progress },
                                            modifier = Modifier.fillMaxWidth().height(10.dp),
                                            color = colors.primary,
                                            trackColor = colors.surfaceContainerHighest,
                                        )
                                    } else {
                                        ExpressiveIndeterminateWavyBar(
                                            modifier = Modifier.fillMaxWidth().height(10.dp),
                                            color = colors.primary,
                                            trackColor = colors.surfaceContainerHighest,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (state.totalBytes > 0L) {
                                                "$mbDown MB / $mbTot MB"
                                            } else {
                                                "Downloading $mbDown MB..."
                                            },
                                            style = typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primaryContainer,
                                            contentColor = colors.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = "$percent%",
                                                style = typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is SharedViewModel.UpdateDownloadState.ReadyToInstall -> {
                            Surface(
                                shape = shapes.large,
                                color = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ExpressiveLoadingSpinner(
                                        modifier = Modifier.size(30.dp),
                                        contained = false,
                                        indicatorColor = colors.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Update downloaded! Installing and restarting Pulse Music...",
                                        style = typography.labelLarge,
                                        color = colors.onPrimaryContainer,
                                    )
                                }
                            }
                        }

                        is SharedViewModel.UpdateDownloadState.Error -> {
                            Surface(
                                shape = shapes.large,
                                color = colors.errorContainer,
                                contentColor = colors.onErrorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Update error: ${state.message}",
                                    style = typography.bodySmall,
                                    color = colors.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        is SharedViewModel.UpdateDownloadState.Idle -> {
                            Text(
                                text = "Tap Update Now to download and install automatically.",
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (!isDownloading && !isReady) {
                    Button(
                        onClick = { viewModel.downloadAndInstallUpdate(update) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (updateDownloadState is SharedViewModel.UpdateDownloadState.Error) {
                                "Retry Update"
                            } else {
                                "Update Now"
                            },
                            style = typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            dismissButton = {
                if (!isDownloading && !isReady) {
                    TextButton(
                        onClick = { viewModel.dismissUpdate() },
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "Later",
                            style = typography.labelLarge,
                            color = colors.primary,
                        )
                    }
                }
            },
        )
    }
}
