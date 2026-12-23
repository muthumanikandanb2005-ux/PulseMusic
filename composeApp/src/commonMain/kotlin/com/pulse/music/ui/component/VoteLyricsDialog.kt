package com.pulse.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.ThumbDown
import com.pulse.music.ui.icon.ThumbUp
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.VoteData
import com.pulse.music.viewModel.VoteState
import org.jetbrains.compose.resources.stringResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.cancel
import pulsemusic.composeapp.generated.resources.downvote
import pulsemusic.composeapp.generated.resources.rate_lyrics
import pulsemusic.composeapp.generated.resources.rate_translated_lyrics
import pulsemusic.composeapp.generated.resources.upvote
import pulsemusic.composeapp.generated.resources.vote_for_lyrics

@Composable
fun VoteLyricsDialog(
    canVoteLyrics: Boolean,
    canVoteTranslatedLyrics: Boolean,
    lyricsVoteState: VoteData?,
    translatedLyricsVoteState: VoteData?,
    onVoteLyrics: (upvote: Boolean) -> Unit,
    onVoteTranslatedLyrics: (upvote: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        containerColor = rememberSurfaceDarkColors().container,
        titleContentColor = rememberSurfaceDarkColors().content,
        textContentColor = rememberSurfaceDarkColors().content,
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(Res.string.cancel),
                    style = typo().bodySmall,
                )
            }
        },
        title = {
            Text(
                stringResource(Res.string.vote_for_lyrics),
                style = typo().labelSmall,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Vote for original lyrics
                if (canVoteLyrics && lyricsVoteState != null) {
                    VoteRow(
                        label = stringResource(Res.string.rate_lyrics),
                        voteState = lyricsVoteState,
                        onUpvote = { onVoteLyrics(true) },
                        onDownvote = { onVoteLyrics(false) },
                    )
                }

                // Vote for translated lyrics
                if (canVoteTranslatedLyrics && translatedLyricsVoteState != null) {
                    VoteRow(
                        label = stringResource(Res.string.rate_translated_lyrics),
                        voteState = translatedLyricsVoteState,
                        onUpvote = { onVoteTranslatedLyrics(true) },
                        onDownvote = { onVoteTranslatedLyrics(false) },
                    )
                }
            }
        },
    )
}

@Composable
private fun VoteRow(
    label: String,
    voteState: VoteData,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = label,
                style = typo().bodySmall,
            )
            Text(
                text = "ID: ${voteState.id}",
                style = typo().bodySmall,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Vote: ${voteState.vote}",
                style = typo().bodySmall,
            )
            when (voteState.state) {
                is VoteState.Loading -> {
                    ExpressiveLoadingSpinner(
                        modifier = Modifier.size(26.dp),
                        contained = false,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                    )
                }

                is VoteState.Success -> {
                    Icon(
                        imageVector = if (voteState.state.upvote) PulseIcons.ThumbUp else PulseIcons.ThumbDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }

                is VoteState.Error -> {
                    Text(
                        text = voteState.state.message,
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                is VoteState.Idle -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onUpvote,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = PulseIcons.ThumbUp,
                                contentDescription = stringResource(Res.string.upvote),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDownvote,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = PulseIcons.ThumbDown,
                                contentDescription = stringResource(Res.string.downvote),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}