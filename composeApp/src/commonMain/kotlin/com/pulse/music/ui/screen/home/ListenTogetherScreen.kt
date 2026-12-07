package com.pulse.music.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manikandan.domain.data.model.listentogether.ListenTogetherRoom
import com.manikandan.domain.data.model.listentogether.RoomConnection
import com.manikandan.domain.data.model.listentogether.RoomJoinRequest
import com.manikandan.domain.data.model.listentogether.RoomMember
import com.manikandan.domain.data.model.listentogether.RoomSuggestion
import com.manikandan.domain.data.model.listentogether.RoomTrack
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.pulse.music.expect.shareUrl
import com.pulse.music.extension.formatDuration
import com.pulse.music.ui.component.EndOfPage
import com.pulse.music.ui.component.PixelExpressiveSurfaceCard
import com.pulse.music.ui.component.PixelMotion
import com.pulse.music.ui.component.PixelSectionHeader
import com.pulse.music.ui.component.PixelTonalIconButton
import com.pulse.music.ui.component.pixelTapScale
import com.pulse.music.ui.component.pixelVerticalOverscroll
import com.pulse.music.ui.component.rememberHolderPainter
import com.pulse.music.ui.icon.ArrowBackIosNew
import com.pulse.music.ui.icon.Check
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.ContentCopy
import com.pulse.music.ui.icon.Edit
import com.pulse.music.ui.icon.GraphicEq
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.Headphones
import com.pulse.music.ui.icon.Info
import com.pulse.music.ui.icon.LibraryMusic
import com.pulse.music.ui.icon.Logout
import com.pulse.music.ui.icon.MoreVert
import com.pulse.music.ui.icon.Pause
import com.pulse.music.ui.icon.PersonAdd
import com.pulse.music.ui.icon.PlayArrow
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.QueueMusic
import com.pulse.music.ui.icon.Sensors
import com.pulse.music.ui.icon.Settings
import com.pulse.music.ui.icon.Share
import com.pulse.music.ui.navigation.destination.home.ListenTogetherSettingsDestination
import com.pulse.music.ui.theme.LocalHighPerformanceMode
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.ListenTogetherViewModel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.listen_together
import pulsemusic.composeapp.generated.resources.lt_background_warning
import pulsemusic.composeapp.generated.resources.lt_block
import pulsemusic.composeapp.generated.resources.lt_block_desc
import pulsemusic.composeapp.generated.resources.lt_cancel_join
import pulsemusic.composeapp.generated.resources.lt_connect
import pulsemusic.composeapp.generated.resources.lt_connected
import pulsemusic.composeapp.generated.resources.lt_connecting
import pulsemusic.composeapp.generated.resources.lt_create_room
import pulsemusic.composeapp.generated.resources.lt_credit_compatible
import pulsemusic.composeapp.generated.resources.lt_credit_protocol
import pulsemusic.composeapp.generated.resources.lt_disconnect
import pulsemusic.composeapp.generated.resources.lt_display_name
import pulsemusic.composeapp.generated.resources.lt_display_name_hint
import pulsemusic.composeapp.generated.resources.lt_host_badge
import pulsemusic.composeapp.generated.resources.lt_in_room
import pulsemusic.composeapp.generated.resources.lt_join_requests
import pulsemusic.composeapp.generated.resources.lt_join_room
import pulsemusic.composeapp.generated.resources.lt_just_asked
import pulsemusic.composeapp.generated.resources.lt_kick
import pulsemusic.composeapp.generated.resources.lt_kick_desc
import pulsemusic.composeapp.generated.resources.lt_leave_room
import pulsemusic.composeapp.generated.resources.lt_not_connected
import pulsemusic.composeapp.generated.resources.lt_room_code
import pulsemusic.composeapp.generated.resources.lt_suggestions
import pulsemusic.composeapp.generated.resources.lt_tagline
import pulsemusic.composeapp.generated.resources.lt_transfer_host
import pulsemusic.composeapp.generated.resources.lt_transfer_host_desc
import pulsemusic.composeapp.generated.resources.lt_waiting_approval
import pulsemusic.composeapp.generated.resources.lt_waiting_approval_desc
import pulsemusic.composeapp.generated.resources.lt_you
import pulsemusic.composeapp.generated.resources.settings

private const val TWO_COLUMN_MIN_DP = 900
private const val COPIED_FEEDBACK_MS = 1800L
private const val ROOM_CODE_LENGTH = ListenTogetherViewModel.ROOM_CODE_LENGTH
private const val SHARE_PREFIX = "Join my Pulse room with code "

private enum class LoungeEntryMode {
    HOST,
    JOIN,
}

private enum class InRoomTab {
    LISTENERS,
    QUEUE,
}

@Composable
private fun avatarColorsFor(id: String?): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val palette =
        listOf(
            scheme.primary to scheme.onPrimary,
            scheme.tertiary to scheme.onTertiary,
            scheme.secondary to scheme.onSecondary,
            scheme.primaryContainer to scheme.onPrimaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
        )
    val safeId = id.orEmpty()
    val index = safeId.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) } % palette.size
    return palette[index]
}

private fun initialOf(name: String?): String = name?.trim()?.firstOrNull()?.uppercase() ?: "?"

private fun formatSplitRoomCode(code: String?): String =
    code?.takeIf { it.isNotBlank() }?.chunked(4)?.joinToString(" · ").orEmpty()

@Composable
fun ListenTogetherScreen(
    navController: NavController,
    innerPadding: PaddingValues,
    viewModel: ListenTogetherViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val displayName by viewModel.displayName.collectAsStateWithLifecycle()
    val codeInput by viewModel.roomCodeInput.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val shareTitle = stringResource(Res.string.listen_together)

    LaunchedEffect(Unit) {
        if (!state.isConnected) {
            viewModel.connect()
        }
    }

    ListenTogetherContent(
        state = state,
        displayName = displayName,
        codeInput = codeInput,
        innerPadding = innerPadding,
        onBack = { navController.navigateUp() },
        onSettings = { navController.navigate(ListenTogetherSettingsDestination) },
        onConnect = { viewModel.connect() },
        onDisconnect = viewModel::disconnect,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onRoomCodeChange = viewModel::onRoomCodeChange,
        onCreateRoom = viewModel::createRoom,
        onJoinRoom = viewModel::joinRoom,
        onLeaveRoom = viewModel::leaveRoom,
        onCancelJoin = viewModel::cancelJoin,
        onCopyCode = { state.roomCode?.let { clipboard.setText(AnnotatedString(it)) } },
        onShareCode = {
            state.roomCode?.let { shareUrl(title = shareTitle, url = SHARE_PREFIX + it) }
        },
        onPasteClipboard = { clipboard.getText()?.text },
        onApproveJoin = viewModel::approveJoin,
        onRejectJoin = viewModel::rejectJoin,
        onApproveSuggestion = viewModel::approveSuggestion,
        onRejectSuggestion = viewModel::rejectSuggestion,
        onTransferHost = viewModel::transferHost,
        onKickUser = viewModel::kickUser,
        onBlockAndKick = viewModel::blockAndKick,
        onClearError = viewModel::clearError,
    )
}

@Composable
fun ListenTogetherContent(
    state: ListenTogetherRoom,
    displayName: String,
    codeInput: String,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    onBack: () -> Unit = {},
    onSettings: () -> Unit = {},
    onConnect: () -> Unit = {},
    onDisconnect: () -> Unit = {},
    onDisplayNameChange: (String) -> Unit = {},
    onRoomCodeChange: (String) -> Unit = {},
    onCreateRoom: () -> Unit = {},
    onJoinRoom: () -> Unit = {},
    onLeaveRoom: () -> Unit = {},
    onCancelJoin: () -> Unit = {},
    onCopyCode: () -> Unit = {},
    onShareCode: () -> Unit = {},
    onPasteClipboard: () -> String? = { null },
    onApproveJoin: (String) -> Unit = {},
    onRejectJoin: (String) -> Unit = {},
    onApproveSuggestion: (String) -> Unit = {},
    onRejectSuggestion: (String) -> Unit = {},
    onTransferHost: (String) -> Unit = {},
    onKickUser: (String) -> Unit = {},
    onBlockAndKick: (String, String) -> Unit = { _, _ -> },
    onClearError: () -> Unit = {},
) {
    var managing by remember { mutableStateOf<RoomMember?>(null) }

    val bg = MaterialTheme.colorScheme.surface
    val isLight = bg.luminance() > 0.5f
    val meshPrimary =
        if (isLight) {
            lerp(MaterialTheme.colorScheme.primaryContainer, bg, 0.35f)
        } else {
            lerp(MaterialTheme.colorScheme.primaryContainer, bg, 0.58f)
        }
    val meshTertiary =
        if (isLight) {
            lerp(MaterialTheme.colorScheme.tertiaryContainer, bg, 0.50f)
        } else {
            lerp(MaterialTheme.colorScheme.tertiaryContainer, bg, 0.72f)
        }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(bg),
    ) {
        val wide = maxWidth >= TWO_COLUMN_MIN_DP.dp

        // Lightweight atmospheric studio wash (no per-frame Haze blur).
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(meshPrimary, meshTertiary, bg),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            ListenTogetherTopBar(
                connection = state.connection,
                topInset = innerPadding.calculateTopPadding(),
                onBack = onBack,
                onConnect = onConnect,
                onDisconnect = onDisconnect,
                onSettings = onSettings,
            )

            var lastError by remember { mutableStateOf("") }
            LaunchedEffect(state.error) { state.error?.let { lastError = it } }

            if (wide) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .weight(0.43f)
                                .fillMaxHeight()
                                .pixelVerticalOverscroll()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AnimatedVisibility(visible = state.error != null) {
                            ErrorBannerCard(message = lastError, onDismiss = onClearError)
                        }
                        when {
                            state.inRoom -> {
                                PasskeyDeckCard(
                                    state = state,
                                    onCopyCode = onCopyCode,
                                    onShareCode = onShareCode,
                                )
                                LiveStageCard(state = state)
                            }
                            state.pendingJoinCode != null -> {
                                LoungeHeroIntro()
                            }
                            else -> {
                                LoungeHeroIntro()
                                ProfileIdentityCard(
                                    displayName = displayName,
                                    onDisplayNameChange = onDisplayNameChange,
                                )
                            }
                        }
                    }

                    Column(
                        modifier =
                            Modifier
                                .weight(0.57f)
                                .fillMaxHeight()
                                .pixelVerticalOverscroll()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 8.dp, bottom = 24.dp)
                                .animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when {
                            state.inRoom -> {
                                RoomActivitySection(
                                    state = state,
                                    onApproveJoin = onApproveJoin,
                                    onRejectJoin = onRejectJoin,
                                    onApproveSuggestion = onApproveSuggestion,
                                    onRejectSuggestion = onRejectSuggestion,
                                    onManageMember = { managing = it },
                                    onLeaveRoom = onLeaveRoom,
                                )
                            }
                            state.pendingJoinCode != null -> {
                                PendingApprovalDeck(
                                    code = state.pendingJoinCode.orEmpty(),
                                    onCancel = onCancelJoin,
                                )
                            }
                            else -> {
                                LoungeSessionSwitcher(
                                    state = state,
                                    codeInput = codeInput,
                                    onRoomCodeChange = onRoomCodeChange,
                                    onCreateRoom = onCreateRoom,
                                    onJoinRoom = onJoinRoom,
                                    onPasteClipboard = onPasteClipboard,
                                )
                                BackgroundNoticeBanner()
                            }
                        }
                        ProtocolCreditFooter()
                        EndOfPage(withoutCredit = true)
                    }
                }
            } else {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .pixelVerticalOverscroll()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AnimatedVisibility(visible = state.error != null) {
                        ErrorBannerCard(message = lastError, onDismiss = onClearError)
                    }
                    when {
                        state.inRoom -> {
                            LiveStageCard(state = state)
                            PasskeyDeckCard(
                                state = state,
                                onCopyCode = onCopyCode,
                                onShareCode = onShareCode,
                            )
                            RoomActivitySection(
                                state = state,
                                onApproveJoin = onApproveJoin,
                                onRejectJoin = onRejectJoin,
                                onApproveSuggestion = onApproveSuggestion,
                                onRejectSuggestion = onRejectSuggestion,
                                onManageMember = { managing = it },
                                onLeaveRoom = onLeaveRoom,
                            )
                        }
                        state.pendingJoinCode != null -> {
                            PendingApprovalDeck(
                                code = state.pendingJoinCode.orEmpty(),
                                onCancel = onCancelJoin,
                            )
                        }
                        else -> {
                            LoungeHeroIntro()
                            ProfileIdentityCard(
                                displayName = displayName,
                                onDisplayNameChange = onDisplayNameChange,
                            )
                            LoungeSessionSwitcher(
                                state = state,
                                codeInput = codeInput,
                                onRoomCodeChange = onRoomCodeChange,
                                onCreateRoom = onCreateRoom,
                                onJoinRoom = onJoinRoom,
                                onPasteClipboard = onPasteClipboard,
                            )
                            BackgroundNoticeBanner()
                        }
                    }
                    ProtocolCreditFooter()
                    EndOfPage(withoutCredit = true)
                }
            }
        }
    }

    managing?.let { member ->
        MemberActionDialog(
            member = member,
            onTransferHost = {
                onTransferHost(member.userId)
                managing = null
            },
            onKick = {
                onKickUser(member.userId)
                managing = null
            },
            onBlock = {
                onBlockAndKick(member.userId, member.username)
                managing = null
            },
            onDismiss = { managing = null },
        )
    }
}

@Composable
private fun ListenTogetherTopBar(
    connection: RoomConnection,
    topInset: Dp,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSettings: () -> Unit,
) {
    val connected = connection is RoomConnection.Connected
    val connecting = connection is RoomConnection.Connecting
    val highPerf = LocalHighPerformanceMode.current
    val pulseAlpha =
        if (connecting && !highPerf) {
            val transition = rememberInfiniteTransition(label = "ltStatusPulse")
            transition.animateFloat(
                initialValue = 1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                label = "ltStatusAlpha",
            ).value
        } else {
            1f
        }

    val statusDotColor =
        when (connection) {
            is RoomConnection.Connected -> MaterialTheme.colorScheme.primary
            is RoomConnection.Connecting -> MaterialTheme.colorScheme.tertiary
            is RoomConnection.Failed -> MaterialTheme.colorScheme.error
            RoomConnection.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val statusText =
        when (connection) {
            is RoomConnection.Connected -> stringResource(Res.string.lt_connected)
            is RoomConnection.Connecting -> stringResource(Res.string.lt_connecting)
            is RoomConnection.Failed -> connection.reason
            RoomConnection.Disconnected -> stringResource(Res.string.lt_not_connected)
        }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = topInset.coerceAtLeast(8.dp), bottom = 8.dp, start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelTonalIconButton(
            icon = PulseIcons.ArrowBackIosNew,
            contentDescription = "Navigate back",
            onClick = onBack,
        )

        Surface(
            onClick = { if (connected) onDisconnect() else onConnect() },
            interactionSource = interactionSource,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier =
                Modifier
                    .weight(1f)
                    .pixelTapScale(interactionSource, pressedScale = 0.96f, hoveredScale = 1.01f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(statusDotColor.copy(alpha = pulseAlpha)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText,
                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurface).copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "The Meowery · PL",
                        style = PixelTypography.cardSubtitle(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(
                                if (connected) {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                            ).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text =
                            if (connected) {
                                stringResource(Res.string.lt_disconnect)
                            } else {
                                stringResource(Res.string.lt_connect)
                            },
                        style =
                            PixelTypography.eyebrow(
                                if (connected) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                            ),
                        maxLines = 1,
                    )
                }
            }
        }

        PixelTonalIconButton(
            icon = PulseIcons.Settings,
            contentDescription = stringResource(Res.string.settings),
            onClick = onSettings,
        )
    }
}

@Composable
private fun LoungeHeroIntro() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "SPATIAL AUDIO LOUNGE",
                style = PixelTypography.eyebrow(),
                maxLines = 1,
            )
        }
        Text(
            text = stringResource(Res.string.listen_together),
            style = PixelTypography.heroTitle(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(Res.string.lt_tagline),
            style = PixelTypography.sectionSubtitle(),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileIdentityCard(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val resolvedName = displayName.ifBlank { "Pulse User" }

    PixelExpressiveSurfaceCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        AnimatedContent(
            targetState = editing,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "ltProfileEdit",
        ) { isEditing ->
            if (!isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LoungeAvatar(
                        letter = initialOf(resolvedName),
                        colors = avatarColorsFor(resolvedName),
                        size = 44.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.lt_display_name),
                            style = PixelTypography.cardSubtitle(),
                            maxLines = 1,
                        )
                        Text(
                            text = resolvedName,
                            style = PixelTypography.cardTitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        onClick = { editing = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = PulseIcons.Edit,
                                contentDescription = "Edit display name",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Rename",
                                style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurface),
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.lt_display_name),
                            style = PixelTypography.chipLabel(MaterialTheme.colorScheme.primary),
                        )
                        TextButton(
                            onClick = { editing = false },
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = PulseIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Done",
                                style = PixelTypography.chipLabel(),
                            )
                        }
                    }
                    BasicTextField(
                        value = displayName,
                        onValueChange = onDisplayNameChange,
                        singleLine = true,
                        textStyle = PixelTypography.cardTitle().copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                inner()
                            }
                        },
                    )
                    Text(
                        text = stringResource(Res.string.lt_display_name_hint),
                        style = PixelTypography.cardSubtitle(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LoungeSessionSwitcher(
    state: ListenTogetherRoom,
    codeInput: String,
    onRoomCodeChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onPasteClipboard: () -> String?,
) {
    var mode by rememberSaveable { mutableStateOf(LoungeEntryMode.HOST) }
    val isConnecting = state.connection is RoomConnection.Connecting

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Segmented M3 Expressive Pill Selector
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeSegmentPill(
                    selected = mode == LoungeEntryMode.HOST,
                    icon = PulseIcons.Sensors,
                    label = stringResource(Res.string.lt_create_room),
                    modifier = Modifier.weight(1f),
                    onClick = { mode = LoungeEntryMode.HOST },
                )
                ModeSegmentPill(
                    selected = mode == LoungeEntryMode.JOIN,
                    icon = PulseIcons.PersonAdd,
                    label = stringResource(Res.string.lt_join_room),
                    modifier = Modifier.weight(1f),
                    onClick = { mode = LoungeEntryMode.JOIN },
                )
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { PixelMotion.fadeThroughContentTransform() },
            label = "loungeModePanel",
        ) { currentMode ->
            when (currentMode) {
                LoungeEntryMode.HOST -> {
                    HostRoomDeck(
                        isConnecting = isConnecting,
                        onCreateRoom = onCreateRoom,
                    )
                }
                LoungeEntryMode.JOIN -> {
                    JoinRoomDeck(
                        code = codeInput,
                        isConnecting = isConnecting,
                        onCodeChange = onRoomCodeChange,
                        onJoin = onJoinRoom,
                        onPasteClipboard = onPasteClipboard,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentPill(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(220, easing = PixelMotion.EmphasizedDecelerate),
        label = "segmentBg",
    )
    val fg =
        if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = bg,
        modifier = modifier.pixelTapScale(interaction, pressedScale = 0.96f, hoveredScale = 1.01f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = PixelTypography.chipLabel(fg).copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HostRoomDeck(
    isConnecting: Boolean,
    onCreateRoom: () -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PulseIcons.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "START A LIVE STUDIO",
                    style = PixelTypography.eyebrow(),
                )
                Text(
                    text = "Broadcast playback & queue",
                    style = PixelTypography.sectionTitle(),
                    maxLines = 2,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LoungeFeatureTag(icon = PulseIcons.GraphicEq, label = "Synced Playhead")
            LoungeFeatureTag(icon = PulseIcons.Groups, label = "Shared Passkey")
            LoungeFeatureTag(icon = PulseIcons.QueueMusic, label = "Host Queue Approval")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onCreateRoom,
            enabled = !isConnecting,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
        ) {
            Icon(
                imageVector = PulseIcons.Sensors,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnecting) "Connecting..." else stringResource(Res.string.lt_create_room),
                style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onPrimary),
            )
        }
    }
}

@Composable
private fun JoinRoomDeck(
    code: String,
    isConnecting: Boolean,
    onCodeChange: (String) -> Unit,
    onJoin: () -> Unit,
    onPasteClipboard: () -> String?,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val fieldValue = TextFieldValue(text = code, selection = TextRange(code.length))

    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ROOM PASSKEY",
                    style = PixelTypography.eyebrow(),
                )
                Text(
                    text = "Enter host code",
                    style = PixelTypography.sectionTitle(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (code.isNotEmpty()) {
                    Surface(
                        onClick = { onCodeChange("") },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "Clear",
                            style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurfaceVariant),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Surface(
                    onClick = { onPasteClipboard()?.let(onCodeChange) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "Paste",
                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    },
        ) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { onCodeChange(it.text) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = Color.Transparent),
                cursorBrush = SolidColor(Color.Transparent),
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions =
                    KeyboardActions(
                        onDone = {
                            if (code.length >= 4 && !isConnecting) {
                                keyboardController?.hide()
                                onJoin()
                            }
                        },
                    ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    Box(Modifier.size(1.dp).alpha(0f)) { innerTextField() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(ROOM_CODE_LENGTH) { index ->
                            if (index == 4) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(8.dp)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                                )
                            }
                            val filled = index < code.length
                            val isCaret = index == code.length
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (filled) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                        ).then(
                                            if (isCaret) {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(14.dp),
                                                )
                                            } else {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                    RoundedCornerShape(14.dp),
                                                )
                                            },
                                        ).clickable {
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (filled) code[index].toString() else "•",
                                    style =
                                        typo().titleSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    color =
                                        if (filled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        },
                                )
                            }
                        }
                    }
                },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val canJoin = code.length >= 4 && !isConnecting
        Button(
            onClick = onJoin,
            enabled = canJoin,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
        ) {
            Icon(
                imageVector = PulseIcons.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnecting) "Connecting..." else stringResource(Res.string.lt_join_room),
                style = PixelTypography.cardTitle(if (canJoin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
    }
}

@Composable
private fun LoungeFeatureTag(
    icon: ImageVector,
    label: String,
) {
    Row(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
        )
    }
}

@Composable
private fun PendingApprovalDeck(
    code: String,
    onCancel: () -> Unit,
) {
    var elapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(code) {
        elapsedSeconds = 0
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val highPerf = LocalHighPerformanceMode.current
    val ringScale =
        if (!highPerf) {
            val transition = rememberInfiniteTransition(label = "ltLobbyRadar")
            transition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
                label = "ltRadarScale",
            ).value
        } else {
            0.85f
        }

    val ringColor = MaterialTheme.colorScheme.tertiary

    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(72.dp)
                        .drawBehind {
                            drawCircle(
                                color = ringColor.copy(alpha = 0.22f),
                                radius = (size.minDimension / 2f) * ringScale,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PulseIcons.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = stringResource(Res.string.lt_waiting_approval),
                style = PixelTypography.sectionTitle(),
                textAlign = TextAlign.Center,
            )

            Box(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = formatSplitRoomCode(code),
                    style =
                        typo().titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Text(
                text =
                    if (elapsedSeconds >= 10) {
                        "Still connecting (${elapsedSeconds}s)... Make sure the host has the room open and auto-approve or accept enabled."
                    } else {
                        "${stringResource(Res.string.lt_waiting_approval_desc)} · ${elapsedSeconds}s"
                    },
                style = PixelTypography.sectionSubtitle(),
                textAlign = TextAlign.Center,
            )

            FilledTonalButton(
                onClick = onCancel,
                shape = CircleShape,
            ) {
                Icon(
                    imageVector = PulseIcons.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.lt_cancel_join),
                    style = PixelTypography.chipLabel(),
                )
            }
        }
    }
}

@Composable
private fun LiveStageCard(state: ListenTogetherRoom) {
    val track = state.currentTrack
    val roleLabel =
        if (state.isHost) {
            "BROADCASTING LIVE"
        } else {
            val hostName = state.members.firstOrNull { it.isHost }?.username?.ifBlank { "Host" } ?: "Host"
            "SYNCED TO ${hostName.uppercase()}"
        }

    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(4.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (state.isPlaying) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ),
                )
                Text(
                    text = roleLabel,
                    style = PixelTypography.eyebrow(),
                    maxLines = 1,
                )
            }

            Box(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(
                            if (state.isPlaying) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ).padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) PulseIcons.PlayArrow else PulseIcons.Pause,
                        contentDescription = null,
                        tint =
                            if (state.isPlaying) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (state.isPlaying) "Playing" else "Paused",
                        style =
                            PixelTypography.eyebrow(
                                if (state.isPlaying) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (track == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PulseIcons.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Stage ready",
                        style = PixelTypography.sectionTitle(),
                    )
                    Text(
                        text =
                            if (state.isHost) {
                                "Play any song in Pulse to start synchronized listening with your room."
                            } else {
                                "Waiting for the host to start playback."
                            },
                        style = PixelTypography.sectionSubtitle(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TrackThumb(
                    url = track.thumbnail,
                    contentDescription = track.title,
                    size = 72.dp,
                    cornerRadius = 18.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = track.title.ifBlank { "Untitled Track" },
                        style = PixelTypography.sectionTitle().copy(fontSize = 18.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Pulse Audio" },
                        style = PixelTypography.sectionSubtitle(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (track.durationMs > 0L) {
                Spacer(modifier = Modifier.height(14.dp))
                val fraction = (state.position.toFloat() / track.durationMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(state.position.coerceAtLeast(0L)),
                        style = PixelTypography.cardSubtitle().copy(fontFamily = FontFamily.Monospace),
                    )
                    Text(
                        text = formatDuration(track.durationMs),
                        style = PixelTypography.cardSubtitle().copy(fontFamily = FontFamily.Monospace),
                    )
                }
            }
        }
    }
}

@Composable
private fun PasskeyDeckCard(
    state: ListenTogetherRoom,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FEEDBACK_MS)
            copied = false
        }
    }

    PixelExpressiveSurfaceCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text =
                        if (state.isHost) {
                            stringResource(Res.string.lt_room_code).uppercase()
                        } else {
                            stringResource(Res.string.lt_in_room).uppercase()
                        },
                    style = PixelTypography.eyebrow(MaterialTheme.colorScheme.primary),
                )
                Text(
                    text = formatSplitRoomCode(state.roomCode),
                    style =
                        PixelTypography.heroTitle(MaterialTheme.colorScheme.onSurface).copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                        ),
                    maxLines = 1,
                )
                Text(
                    text = "${state.members.size} listening together",
                    style = PixelTypography.cardSubtitle(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Crossfade(targetState = copied, label = "ltCopiedPill") { done ->
                    Surface(
                        onClick = {
                            onCopyCode()
                            copied = true
                        },
                        shape = CircleShape,
                        color =
                            if (done) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (done) PulseIcons.Check else PulseIcons.ContentCopy,
                                contentDescription = "Copy room code",
                                tint =
                                    if (done) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (done) "Copied" else "Copy",
                                style =
                                    PixelTypography.chipLabel(
                                        if (done) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    ),
                            )
                        }
                    }
                }

                if (state.isHost) {
                    PixelTonalIconButton(
                        icon = PulseIcons.Share,
                        contentDescription = "Share room code",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onShareCode,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomActivitySection(
    state: ListenTogetherRoom,
    onApproveJoin: (String) -> Unit,
    onRejectJoin: (String) -> Unit,
    onApproveSuggestion: (String) -> Unit,
    onRejectSuggestion: (String) -> Unit,
    onManageMember: (RoomMember) -> Unit,
    onLeaveRoom: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(InRoomTab.LISTENERS) }

    AnimatedVisibility(visible = state.waitingFor.isNotEmpty()) {
        BufferBannerCard(state.waitingForNames)
    }

    AnimatedVisibility(visible = state.isHost && state.joinRequests.isNotEmpty()) {
        JoinRequestsDeck(
            requests = state.joinRequests,
            onApprove = onApproveJoin,
            onReject = onRejectJoin,
        )
    }

    AnimatedVisibility(visible = state.isHost && state.suggestions.isNotEmpty()) {
        SuggestionsDeck(
            suggestions = state.suggestions,
            onApprove = onApproveSuggestion,
            onReject = onRejectSuggestion,
        )
    }

    // Segmented Listeners vs Synced Up-Next Queue Switcher
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeSegmentPill(
                selected = selectedTab == InRoomTab.LISTENERS,
                icon = PulseIcons.Groups,
                label = "${stringResource(Res.string.lt_in_room)} (${state.members.size})",
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = InRoomTab.LISTENERS },
            )
            ModeSegmentPill(
                selected = selectedTab == InRoomTab.QUEUE,
                icon = PulseIcons.QueueMusic,
                label = "Up Next (${state.queue.size})",
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = InRoomTab.QUEUE },
            )
        }
    }

    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = { PixelMotion.fadeThroughContentTransform() },
        label = "roomActivityTab",
    ) { tab ->
        when (tab) {
            InRoomTab.LISTENERS -> {
                ListenersRosterCard(
                    members = state.members,
                    selfId = state.selfUserId,
                    canManage = state.isHost,
                    onManage = onManageMember,
                )
            }
            InRoomTab.QUEUE -> {
                SyncedQueueCard(queue = state.queue)
            }
        }
    }

    FilledTonalButton(
        onClick = onLeaveRoom,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
    ) {
        Icon(
            imageVector = PulseIcons.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.lt_leave_room),
            style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onErrorContainer),
        )
    }
}

@Composable
private fun BufferBannerCard(names: List<String>) {
    PixelExpressiveSurfaceCard(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = PulseIcons.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (names.isEmpty()) "Waiting for everyone" else "Waiting for ${names.joinToString(", ")}",
                    style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onTertiaryContainer),
                )
                Text(
                    text = "Playback resumes automatically once everyone is ready",
                    style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)),
                )
            }
        }
    }
}

@Composable
private fun ErrorBannerCard(
    message: String,
    onDismiss: () -> Unit,
) {
    PixelExpressiveSurfaceCard(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = message,
                style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onErrorContainer),
                modifier = Modifier.weight(1f),
            )
            PixelTonalIconButton(
                icon = PulseIcons.Close,
                contentDescription = "Dismiss error",
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                size = 36.dp,
                iconSize = 18.dp,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun JoinRequestsDeck(
    requests: List<RoomJoinRequest>,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        PixelSectionHeader(
            eyebrow = "APPROVAL QUEUE",
            title = "${stringResource(Res.string.lt_join_requests)} (${requests.size})",
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            requests.forEach { request ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LoungeAvatar(
                        letter = initialOf(request.username),
                        colors = avatarColorsFor(request.userId),
                        size = 40.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.username,
                            style = PixelTypography.cardTitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(Res.string.lt_just_asked),
                            style = PixelTypography.cardSubtitle(),
                        )
                    }
                    PixelTonalIconButton(
                        icon = PulseIcons.Check,
                        contentDescription = "Approve join",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = { onApprove(request.userId) },
                    )
                    PixelTonalIconButton(
                        icon = PulseIcons.Close,
                        contentDescription = "Decline join",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = { onReject(request.userId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionsDeck(
    suggestions: List<RoomSuggestion>,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        PixelSectionHeader(
            eyebrow = "INCOMING TRACKS",
            title = "${stringResource(Res.string.lt_suggestions)} (${suggestions.size})",
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { suggestion ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TrackThumb(
                        url = suggestion.track.thumbnail,
                        contentDescription = suggestion.track.title,
                        size = 46.dp,
                        cornerRadius = 12.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = suggestion.track.title,
                            style = PixelTypography.cardTitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${suggestion.track.artist} · from ${suggestion.fromUsername}",
                            style = PixelTypography.cardSubtitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PixelTonalIconButton(
                        icon = PulseIcons.Check,
                        contentDescription = "Accept track",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = { onApprove(suggestion.suggestionId) },
                    )
                    PixelTonalIconButton(
                        icon = PulseIcons.Close,
                        contentDescription = "Reject track",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = { onReject(suggestion.suggestionId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenersRosterCard(
    members: List<RoomMember>,
    selfId: String?,
    canManage: Boolean,
    onManage: (RoomMember) -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        if (members.isEmpty()) {
            Text(
                text = "Waiting for listeners to join...",
                style = PixelTypography.sectionSubtitle(),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                members.forEach { member ->
                    val memberUserId = member.userId
                    val manageable = canManage && memberUserId.isNotBlank() && memberUserId != (selfId ?: "")
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                                .then(if (manageable) Modifier.clickable { onManage(member) } else Modifier)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LoungeAvatar(
                            letter = initialOf(member.username),
                            colors = avatarColorsFor(member.userId),
                            size = 42.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = member.username,
                                    style = PixelTypography.cardTitle(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (member.isHost) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.lt_host_badge),
                                            style = PixelTypography.eyebrow(MaterialTheme.colorScheme.onPrimaryContainer),
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(10.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                when {
                                                    member.isBuffering -> MaterialTheme.colorScheme.tertiary
                                                    member.isConnected -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            ),
                                )
                                Text(
                                    text =
                                        when {
                                            member.userId == selfId -> stringResource(Res.string.lt_you)
                                            member.isBuffering -> "Buffering…"
                                            member.isConnected -> "In sync"
                                            else -> "Disconnected"
                                        },
                                    style = PixelTypography.cardSubtitle(),
                                )
                            }
                        }
                        if (manageable) {
                            Icon(
                                imageVector = PulseIcons.MoreVert,
                                contentDescription = "Manage listener",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedQueueCard(queue: List<RoomTrack>) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        if (queue.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = PulseIcons.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = "Room queue is empty",
                    style = PixelTypography.cardTitle(),
                )
                Text(
                    text = "Add tracks or playlists as the host to build the shared queue.",
                    style = PixelTypography.cardSubtitle(),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                queue.forEachIndexed { index, track ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = PixelTypography.eyebrow(MaterialTheme.colorScheme.onSurfaceVariant).copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center,
                        )
                        TrackThumb(
                            url = track.thumbnail,
                            contentDescription = track.title,
                            size = 42.dp,
                            cornerRadius = 10.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = PixelTypography.cardTitle(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist.ifBlank { "Pulse Track" },
                                style = PixelTypography.cardSubtitle(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (track.durationMs > 0L) {
                            Text(
                                text = formatDuration(track.durationMs),
                                style = PixelTypography.cardSubtitle().copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundNoticeBanner() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = PulseIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(Res.string.lt_background_warning),
            style = PixelTypography.cardSubtitle(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ProtocolCreditFooter() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(Res.string.lt_credit_protocol),
            style = PixelTypography.cardSubtitle(),
        )
        Text(
            text = stringResource(Res.string.lt_credit_compatible),
            style = PixelTypography.cardSubtitle(),
        )
    }
}

@Composable
private fun TrackThumb(
    url: String,
    contentDescription: String?,
    size: Dp,
    cornerRadius: Dp,
) {
    val cleanUrl = upgradeArtworkUrl(url.takeIf { it.isNotBlank() })
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (!cleanUrl.isNullOrBlank()) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(cleanUrl)
                        .crossfade(false)
                        .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = PulseIcons.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.45f),
            )
        }
    }
}

@Composable
private fun LoungeAvatar(
    letter: String,
    colors: Pair<Color, Color>,
    size: Dp,
) {
    val (bgColor, fgColor) = colors
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            style = PixelTypography.cardTitle(fgColor),
        )
    }
}

@Composable
private fun MemberActionDialog(
    member: RoomMember,
    onTransferHost: () -> Unit,
    onKick: () -> Unit,
    onBlock: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(320.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LoungeAvatar(initialOf(member.username), avatarColorsFor(member.userId), 42.dp)
                    Text(
                        text = member.username,
                        style = PixelTypography.sectionTitle(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogActionTile(
                        title = stringResource(Res.string.lt_transfer_host),
                        subtitle = stringResource(Res.string.lt_transfer_host_desc),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = onTransferHost,
                    )
                    DialogActionTile(
                        title = stringResource(Res.string.lt_kick),
                        subtitle = stringResource(Res.string.lt_kick_desc),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onKick,
                    )
                    DialogActionTile(
                        title = stringResource(Res.string.lt_block),
                        subtitle = stringResource(Res.string.lt_block_desc),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onBlock,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogActionTile(
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(title, style = PixelTypography.cardTitle(tint))
        Text(subtitle, style = PixelTypography.cardSubtitle())
    }
}
