package com.pulse.music.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.manikandan.domain.repository.ImportProgress
import org.jetbrains.compose.resources.stringResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.import_data
import pulsemusic.composeapp.generated.resources.import_failed
import pulsemusic.composeapp.generated.resources.import_progress_songs
import pulsemusic.composeapp.generated.resources.import_reading_file
import pulsemusic.composeapp.generated.resources.import_result
import pulsemusic.composeapp.generated.resources.import_result_skipped
import pulsemusic.composeapp.generated.resources.ok

@Composable
fun ImportProgressDialog(
    progress: ImportProgress,
    onDismiss: () -> Unit,
) {
    val finished = progress is ImportProgress.Success || progress is ImportProgress.Error
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    AlertDialog(
        onDismissRequest = { if (finished) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surfaceContainerHigh,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        properties =
            DialogProperties(
                dismissOnBackPress = finished,
                dismissOnClickOutside = finished,
            ),
        title = {
            Text(
                text =
                    stringResource(
                        if (progress is ImportProgress.Error) Res.string.import_failed else Res.string.import_data,
                    ),
                style = typography.headlineSmall,
                color = colors.onSurface,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                when (progress) {
                    is ImportProgress.Preparing -> {
                        Text(
                            text = stringResource(Res.string.import_reading_file),
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        ExpressiveIndeterminateWavyBar(
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                        )
                    }

                    is ImportProgress.Importing -> {
                        Text(
                            text = stringResource(Res.string.import_progress_songs, progress.processed, progress.total),
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        ExpressiveWavyProgressBar(
                            progress = {
                                if (progress.total > 0) progress.processed.toFloat() / progress.total else 0f
                            },
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                        )
                    }

                    is ImportProgress.Success -> {
                        Text(
                            text =
                                stringResource(
                                    Res.string.import_result,
                                    progress.result.playlistsCreated,
                                    progress.result.songsImported,
                                ),
                            style = typography.bodyMedium,
                            color = colors.onSurface,
                        )
                        if (progress.result.skippedEntries > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(Res.string.import_result_skipped, progress.result.skippedEntries),
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }

                    is ImportProgress.Error -> {
                        Text(
                            text = progress.message,
                            style = typography.bodyMedium,
                            color = colors.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (finished) {
                TextButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(Res.string.ok),
                        style = typography.labelLarge,
                        color = colors.primary,
                    )
                }
            }
        },
    )
}
