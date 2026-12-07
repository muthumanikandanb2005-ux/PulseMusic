package com.pulse.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manikandan.domain.repository.ListenTogetherRepository
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.PulseIcons
import org.koin.compose.koinInject

/**
 * The Listen Together entry in a top app bar, carrying a dot while a room is running.
 *
 * Shared by Home and Library rather than duplicated: the badge is the only thing that says a room
 * is still live once you have navigated away from it, so the two bars must not drift apart.
 *
 * Reads the repository rather than a ViewModel — a ViewModel here would be constructed on every
 * screen that shows the icon, and the only thing needed is one boolean off a StateFlow.
 */
@Composable
fun ListenTogetherIconButton(
    useTonalContainer: Boolean = false,
    onClick: () -> Unit,
) {
    val repository = koinInject<ListenTogetherRepository>()
    val room by repository.room.collectAsStateWithLifecycle()

    ListenTogetherBadgeButton(
        inRoom = room.inRoom,
        useTonalContainer = useTonalContainer,
        onClick = onClick,
    )
}

@Composable
fun ListenTogetherBadgeButton(
    inRoom: Boolean,
    useTonalContainer: Boolean = false,
    onClick: () -> Unit,
) {
    if (useTonalContainer) {
        PixelTonalIconButton(
            icon = PulseIcons.Groups,
            contentDescription = "Listen Together",
            containerColor =
                if (inRoom) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                },
            contentColor =
                if (inRoom) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            onClick = onClick,
        )
    } else {
        RippleIconButton(
            imageVector = PulseIcons.Groups,
            tint = if (inRoom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            onClick = onClick,
        )
    }
}
