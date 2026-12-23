package com.pulse.music.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.loading

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoadingDialog(
    loading: Boolean,
    message: String,
) {
    if (loading) {
        val colors = MaterialTheme.colorScheme
        val typography = MaterialTheme.typography
        Box(modifier = Modifier.fillMaxSize()) {
            BasicAlertDialog(
                onDismissRequest = { },
                modifier = Modifier.wrapContentSize(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurface,
                    tonalElevation = AlertDialogDefaults.TonalElevation,
                    shadowElevation = 2.dp,
                ) {
                    Column(
                        Modifier.padding(
                            horizontal = 24.dp,
                            vertical = 22.dp,
                        ),
                    ) {
                        Text(
                            text = stringResource(Res.string.loading),
                            style = typography.headlineSmall,
                            color = colors.onSurface,
                        )
                        Row(
                            modifier = Modifier.padding(top = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveLoadingSpinner(
                                modifier = Modifier.size(44.dp),
                                contained = true,
                            )
                            Spacer(Modifier.size(16.dp))
                            Text(
                                text = message,
                                style = typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
