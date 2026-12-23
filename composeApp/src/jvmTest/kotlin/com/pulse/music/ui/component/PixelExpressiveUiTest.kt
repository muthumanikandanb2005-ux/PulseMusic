package com.pulse.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.manikandan.domain.data.model.listentogether.ListenTogetherRoom
import com.manikandan.domain.data.model.listentogether.RoomConnection
import com.manikandan.domain.data.model.listentogether.RoomMember
import com.manikandan.domain.data.model.listentogether.RoomSuggestion
import com.manikandan.domain.data.model.listentogether.RoomTrack
import com.pulse.music.ui.screen.home.HomeMenuDrawerContent
import com.pulse.music.ui.screen.home.HomeTopAppBarContent
import com.pulse.music.ui.screen.home.ListenTogetherContent
import com.pulse.music.ui.screen.home.PixelHomeGreetingHero
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pulse.music.ui.icon.ArrowBackIosNew
import com.pulse.music.ui.icon.GraphicEq
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.Headphones
import com.pulse.music.ui.icon.LibraryMusic
import com.pulse.music.ui.icon.Lyrics
import com.pulse.music.ui.icon.Menu
import com.pulse.music.ui.icon.PeopleAlt
import com.pulse.music.ui.icon.PlayArrow
import com.pulse.music.ui.icon.PlayCircle
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.Search
import com.pulse.music.ui.icon.Settings
import com.pulse.music.ui.icon.Tune
import com.pulse.music.ui.theme.PixelTypography
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class PixelExpressiveUiTest {

    @Composable
    private fun PixelShowcaseHarness(isDark: Boolean) {
        val scheme =
            if (isDark) {
                darkColorScheme(
                    primary = Color(0xFFE08334),
                    onPrimary = Color(0xFF1A0D00),
                    primaryContainer = Color(0xFF713600),
                    onPrimaryContainer = Color(0xFFFFFFFF),
                    secondary = Color(0xFFC05800),
                    onSecondary = Color(0xFFFFFFFF),
                    secondaryContainer = Color(0xFF24160A),
                    onSecondaryContainer = Color(0xFFFDFBD4),
                    tertiaryContainer = Color(0xFF3B2008),
                    onTertiaryContainer = Color(0xFFFFFFFF),
                    background = Color(0xFF000000),
                    surface = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF0B0B0B),
                    surfaceContainerHigh = Color(0xFF1B1612),
                    surfaceContainerHighest = Color(0xFF251E17),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFCCBFA8),
                    outlineVariant = Color(0xFF2A231C),
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF713600),
                    onPrimary = Color(0xFFFFFFFF),
                    primaryContainer = Color(0xFFF7EBDD),
                    onPrimaryContainer = Color(0xFF38240D),
                    secondary = Color(0xFFC05800),
                    onSecondary = Color(0xFFFFFFFF),
                    secondaryContainer = Color(0xFFF4EDE4),
                    onSecondaryContainer = Color(0xFF38240D),
                    tertiaryContainer = Color(0xFFF7E5CE),
                    onTertiaryContainer = Color(0xFF38240D),
                    background = Color(0xFFFFFFFF),
                    surface = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFFAFAFA),
                    surfaceContainerHigh = Color(0xFFEEEEEE),
                    surfaceContainerHighest = Color(0xFFE5E5E5),
                    onSurface = Color(0xFF1A1108),
                    onSurfaceVariant = Color(0xFF5D4B38),
                    outlineVariant = Color(0xFFDCD8D2),
                )
            }

        MaterialTheme(colorScheme = scheme) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .pixelVerticalOverscroll()
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "PULSE • PIXEL DISCOVERY",
                        style = PixelTypography.eyebrow(),
                    )
                    Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                        PixelTonalIconButton(
                            icon = PulseIcons.Search,
                            contentDescription = "Search",
                            onClick = {},
                        )
                        PixelTonalIconButton(
                            icon = PulseIcons.Settings,
                            contentDescription = "Settings",
                            onClick = {},
                        )
                    }
                }

                Text(
                    text = "Welcome back, Listener ✨ Longer Headline Truncation Check Across Viewports",
                    style = PixelTypography.heroTitle(),
                    maxLines = 2,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    PixelQuickPillButton(
                        text = "Quick Picks",
                        icon = PulseIcons.PlayArrow,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {},
                    )
                    Chip(
                        isSelected = true,
                        text = "Songs & Hi-Res",
                        leadingIcon = PulseIcons.GraphicEq,
                        onClick = {},
                    )
                }

                PixelExpressiveSurfaceCard(cornerRadius = 28.dp) {
                    PixelSectionHeader(
                        eyebrow = "WHAT IS BEST TODAY",
                        title = "Chart & Top Artists",
                        subtitle = "Updated continuously across Tamil & Global charts",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        action = { PixelRankPill(rank = 1) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MoodCategoryCard(
                            title = "Late Night Acoustic & Indie Chill Mix",
                            artworkUrl = null,
                            modifier = Modifier.weight(1f),
                            onClick = {},
                        )
                        MoodCategoryCard(
                            title = "Tamil Kollywood Hits",
                            artworkUrl = null,
                            modifier = Modifier.weight(1f),
                            onClick = {},
                        )
                    }
                }
            }
        }
    }

    private fun renderViewport(
        width: Int,
        height: Int,
        isDark: Boolean,
        filename: String,
    ): Int {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
            coroutineContext = Dispatchers.Unconfined,
        ) {
            PixelShowcaseHarness(isDark = isDark)
        }
        try {
            scene.render(nanoTime = 0L)
            val skiaImage = scene.render(nanoTime = 200_000_000L)
            val pngData = skiaImage.encodeToData(EncodedImageFormat.PNG)
                ?: error("Failed to encode Pixel M3E screenshot: $filename")
            val bytes = pngData.bytes
            val reviewDir =
                if (File("../.planning").exists()) {
                    File("../.planning/ui-reviews").apply { mkdirs() }
                } else {
                    File("build/visual-verification").apply { mkdirs() }
                }
            File(reviewDir, filename).writeBytes(bytes)
            return bytes.size
        } finally {
            scene.close()
        }
    }

    @Test
    fun pixelM3ExpressiveRendersAcrossDarkLightMobileAndDesktopViewports() {
        val mobileDark = renderViewport(412, 915, isDark = true, filename = "pixel-m3e-mobile-dark.png")
        val mobileLight = renderViewport(412, 915, isDark = false, filename = "pixel-m3e-mobile-light.png")
        val desktopDark = renderViewport(1280, 800, isDark = true, filename = "pixel-m3e-desktop-dark.png")

        assertTrue(mobileDark > 5_000, "Mobile dark snapshot PNG too small: $mobileDark")
        assertTrue(mobileLight > 5_000, "Mobile light snapshot PNG too small: $mobileLight")
        assertTrue(desktopDark > 5_000, "Desktop dark snapshot PNG too small: $desktopDark")
    }

    private fun renderListenTogether(
        width: Int,
        height: Int,
        isDark: Boolean,
        room: ListenTogetherRoom,
        filename: String,
    ): Int {
        val scheme = testColorScheme(isDark)
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
            coroutineContext = Dispatchers.Unconfined,
        ) {
            MaterialTheme(colorScheme = scheme) {
                ListenTogetherContent(
                    state = room,
                    displayName = "Manikandan",
                    codeInput = "PLSE94",
                )
            }
        }
        try {
            scene.render(nanoTime = 0L)
            val skiaImage = scene.render(nanoTime = 200_000_000L)
            val pngData = skiaImage.encodeToData(EncodedImageFormat.PNG)
                ?: error("Failed to encode Listen Together screenshot: $filename")
            val bytes = pngData.bytes
            val reviewDir =
                if (File("../.planning").exists()) {
                    File("../.planning/ui-reviews").apply { mkdirs() }
                } else {
                    File("build/visual-verification").apply { mkdirs() }
                }
            File(reviewDir, filename).writeBytes(bytes)
            return bytes.size
        } finally {
            scene.close()
        }
    }

    @Test
    fun listenTogetherLoungeEntryAndLiveRoomRenderCleanly() {
        val entryRoom =
            ListenTogetherRoom(
                connection = RoomConnection.Connected("1.2"),
            )
        val activeTrack =
            RoomTrack(
                id = "trk_1",
                title = "Spatial Master Mix",
                artist = "Anirudh Ravichander",
                album = "Pixel Lounge",
                durationMs = 215_000L,
            )
        val liveRoom =
            ListenTogetherRoom(
                connection = RoomConnection.Connected("1.2"),
                roomCode = "PLSE9482",
                selfUserId = "u1",
                isHost = true,
                currentTrack = activeTrack,
                queue =
                    listOf(
                        RoomTrack(id = "q1", title = "Midnight Echoes", artist = "ARR", durationMs = 198_000L),
                        RoomTrack(id = "q2", title = "Lo-Fi Chennai", artist = "Santhosh Narayanan", durationMs = 172_000L),
                    ),
                isPlaying = true,
                position = 82_000L,
                members =
                    listOf(
                        RoomMember(userId = "u1", username = "Manikandan", isHost = true, isConnected = true),
                        RoomMember(userId = "u2", username = "Asha", isHost = false, isConnected = true),
                    ),
                suggestions =
                    listOf(
                        RoomSuggestion(
                            suggestionId = "s1",
                            fromUsername = "Asha",
                            track = RoomTrack(id = "s_trk", title = "Starlight Drive", artist = "M83", durationMs = 240_000L),
                        ),
                    ),
            )

        val entryMobile = renderListenTogether(412, 915, isDark = true, room = entryRoom, filename = "lt-entry-mobile-dark.png")
        val roomMobile = renderListenTogether(412, 915, isDark = false, room = liveRoom, filename = "lt-room-mobile-light.png")
        val roomDesktop = renderListenTogether(1280, 800, isDark = true, room = liveRoom, filename = "lt-room-desktop-dark.png")

        assertTrue(entryMobile > 5_000, "LT entry mobile PNG too small: $entryMobile")
        assertTrue(roomMobile > 5_000, "LT live room mobile PNG too small: $roomMobile")
        assertTrue(roomDesktop > 5_000, "LT live room desktop PNG too small: $roomDesktop")
    }

    private fun testColorScheme(isDark: Boolean): ColorScheme =
        if (isDark) {
            darkColorScheme(
                primary = Color(0xFFE08334),
                onPrimary = Color(0xFF1A0D00),
                primaryContainer = Color(0xFF713600),
                onPrimaryContainer = Color(0xFFFFFFFF),
                secondary = Color(0xFFC05800),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFF24160A),
                onSecondaryContainer = Color(0xFFFDFBD4),
                tertiaryContainer = Color(0xFF3B2008),
                onTertiaryContainer = Color(0xFFFFFFFF),
                errorContainer = Color(0xFF4F220E),
                onErrorContainer = Color(0xFFFFFFFF),
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF0B0B0B),
                surfaceContainerHigh = Color(0xFF1B1612),
                surfaceContainerHighest = Color(0xFF251E17),
                onSurface = Color(0xFFFFFFFF),
                onSurfaceVariant = Color(0xFFCCBFA8),
                outlineVariant = Color(0xFF2A231C),
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF713600),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFF7EBDD),
                onPrimaryContainer = Color(0xFF38240D),
                secondary = Color(0xFFC05800),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFF4EDE4),
                onSecondaryContainer = Color(0xFF38240D),
                tertiaryContainer = Color(0xFFF7E5CE),
                onTertiaryContainer = Color(0xFF38240D),
                errorContainer = Color(0xFFFCE8E2),
                onErrorContainer = Color(0xFF4A190B),
                background = Color(0xFFFFFFFF),
                surface = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainerHigh = Color(0xFFEEEEEE),
                surfaceContainerHighest = Color(0xFFE5E5E5),
                onSurface = Color(0xFF1A1108),
                onSurfaceVariant = Color(0xFF5D4B38),
                outlineVariant = Color(0xFFDCD8D2),
            )
        }

    private fun saveScenePng(
        width: Int,
        height: Int,
        filename: String,
        content: @Composable () -> Unit,
    ): Int {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
            coroutineContext = Dispatchers.Unconfined,
        ) {
            content()
        }
        try {
            scene.render(nanoTime = 0L)
            val skiaImage = scene.render(nanoTime = 200_000_000L)
            val pngData = skiaImage.encodeToData(EncodedImageFormat.PNG)
                ?: error("Failed to encode screenshot: $filename")
            val bytes = pngData.bytes
            val reviewDir =
                if (File("../.planning").exists()) {
                    File("../.planning/ui-reviews").apply { mkdirs() }
                } else {
                    File("build/visual-verification").apply { mkdirs() }
                }
            File(reviewDir, filename).writeBytes(bytes)
            return bytes.size
        } finally {
            scene.close()
        }
    }

    @Test
    fun homeTopBarBentoAndThreeLineDrawerRenderCleanly() {
        val mobileTopBentoDark =
            saveScenePng(412, 915, "home-top-bento-mobile-dark.png") {
                MaterialTheme(colorScheme = testColorScheme(isDark = true)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        HomeTopAppBarContent(
                            onOpenMenu = {},
                            onOpenNotifications = {},
                            onOpenListenTogether = {},
                            isListenTogetherLive = true,
                        )
                        PixelHomeGreetingHero(
                            userName = "Manikandan",
                            onOpenMenu = {},
                            onJumpToQuickPicks = {},
                            onOpenListenTogether = {},
                            onOpenHistory = {},
                            onOpenDownloads = {},
                        )
                        PixelExpressiveSurfaceCard(cornerRadius = 28.dp) {
                            PixelSectionHeader(
                                eyebrow = "MOODS & GENRES",
                                title = "Curated Stations",
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MoodCategoryCard(title = "Chill Acoustics", artworkUrl = null, modifier = Modifier.weight(1f), onClick = {})
                                MoodCategoryCard(title = "Workout Boost", artworkUrl = null, modifier = Modifier.weight(1f), onClick = {})
                            }
                        }
                    }
                }
            }

        val drawerMobileLight =
            saveScenePng(360, 915, "home-drawer-mobile-light.png") {
                MaterialTheme(colorScheme = testColorScheme(isDark = false)) {
                    HomeMenuDrawerContent(
                        userName = "Manikandan",
                        isYouTubeConnected = true,
                        isSpotifyConnected = true,
                        versionName = "4.2.10",
                        onOpenListenTogether = {},
                        onOpenListenTogetherSettings = {},
                        onOpenHistory = {},
                        onOpenAnalytics = {},
                        onOpenNotifications = {},
                        onOpenFavorites = {},
                        onOpenDownloads = {},
                        onOpenSettings = {},
                        onOpenCredits = {},
                        onClose = {},
                    )
                }
            }

        val desktopHeroDark =
            saveScenePng(1280, 800, "home-hero-bento-desktop-dark.png") {
                MaterialTheme(colorScheme = testColorScheme(isDark = true)) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface),
                    ) {
                        Box(modifier = Modifier.width(320.dp).fillMaxHeight()) {
                            HomeMenuDrawerContent(
                                userName = "Manikandan",
                                isYouTubeConnected = true,
                                isSpotifyConnected = true,
                                versionName = "4.2.10",
                                onOpenListenTogether = {},
                                onOpenListenTogetherSettings = {},
                                onOpenHistory = {},
                                onOpenAnalytics = {},
                                onOpenNotifications = {},
                                onOpenFavorites = {},
                                onOpenDownloads = {},
                                onOpenSettings = {},
                                onOpenCredits = {},
                                onClose = {},
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            HomeTopAppBarContent(
                                onOpenMenu = {},
                                onOpenNotifications = {},
                                onOpenListenTogether = {},
                                isListenTogetherLive = true,
                            )
                            PixelHomeGreetingHero(
                                userName = "Manikandan",
                                onOpenMenu = {},
                                onJumpToQuickPicks = {},
                                onOpenListenTogether = {},
                                onOpenHistory = {},
                                onOpenDownloads = {},
                            )
                        }
                    }
                }
            }

        assertTrue(mobileTopBentoDark > 5_000, "Home top+bento mobile PNG too small: $mobileTopBentoDark")
        assertTrue(drawerMobileLight > 5_000, "Home menu drawer PNG too small: $drawerMobileLight")
        assertTrue(desktopHeroDark > 5_000, "Home desktop hero PNG too small: $desktopHeroDark")
    }

    @Test
    fun settingsBoardUiRedesignRendersCleanlyAcrossViewports() {
        val sampleCategories = listOf("All", "Accounts", "Audio & EQ", "Playback", "Look & Lyrics", "Storage")

        val settingsMobileLight =
            saveScenePng(412, 915, "settings-boardui-mobile-light.png") {
                MaterialTheme(colorScheme = testColorScheme(isDark = false)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelTonalIconButton(
                                icon = PulseIcons.ArrowBackIosNew,
                                contentDescription = "Back",
                                onClick = {},
                            )
                            Text(
                                text = "Settings",
                                style = PixelTypography.heroTitle(),
                            )
                        }
                        PulseSettingsSearchBar(query = "", onQueryChange = {})
                        PulseSettingsCategoryStrip(
                            categories = sampleCategories,
                            selectedCategory = "All",
                            labelOf = { it },
                            iconOf = { label ->
                                when (label) {
                                    "Accounts" -> PulseIcons.PeopleAlt
                                    "Audio & EQ" -> PulseIcons.GraphicEq
                                    "Playback" -> PulseIcons.PlayCircle
                                    "Look & Lyrics" -> PulseIcons.Lyrics
                                    "Storage" -> PulseIcons.LibraryMusic
                                    else -> PulseIcons.Settings
                                }
                            },
                            onSelect = {},
                        )
                        PulseSettingsHeroSummary(
                            displayName = "Manikandan",
                            isYouTubeConnected = true,
                            isSpotifyConnected = true,
                            qualityLabel = "Lossless",
                            themeLabel = "Light",
                            cacheSummary = "184 MB",
                            onOpenListenTogether = {},
                            onOpenListenTogetherSettings = {},
                        )
                        PulseSettingsHeader(title = "AUDIO ENGINE & STREAMING")
                        PulseSettingsCard {
                            PulseSettingRow(
                                title = "Output precision",
                                subtitle = "AudioTrack · 48.0 kHz · 32-bit float",
                                leadingIcon = PulseIcons.GraphicEq,
                                bottomContent = {
                                    PulseSegmentedControl(
                                        options = listOf("16-bit PCM", "32-bit float"),
                                        selectedIndex = 1,
                                        onOptionSelected = {},
                                    )
                                },
                            )
                            PulseSettingDivider()
                            PulseSettingRow(
                                title = "Listen Healthy Monitor",
                                subtitle = "Actively monitoring continuous headphone exposure",
                                leadingIcon = PulseIcons.Headphones,
                                badgeText = "SAFE",
                                switchState = true to {},
                            )
                            PulseSettingDivider()
                            PulseSettingRow(
                                title = "Listen Together Settings",
                                subtitle = "Custom sync server URL, auto-approve joins & blocklist",
                                leadingIcon = PulseIcons.Tune,
                                showChevron = true,
                                onClick = {},
                            )
                        }
                    }
                }
            }

        val settingsMobileDark =
            saveScenePng(412, 915, "settings-boardui-mobile-dark.png") {
                MaterialTheme(colorScheme = testColorScheme(isDark = true)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelTonalIconButton(
                                icon = PulseIcons.ArrowBackIosNew,
                                contentDescription = "Back",
                                onClick = {},
                            )
                            Text(
                                text = "Settings",
                                style = PixelTypography.heroTitle(),
                            )
                        }
                        PulseSettingsSearchBar(query = "Audio", onQueryChange = {})
                        PulseSettingsHeroSummary(
                            displayName = "Manikandan",
                            isYouTubeConnected = true,
                            isSpotifyConnected = true,
                            qualityLabel = "Lossless",
                            themeLabel = "Dark (AMOLED)",
                            cacheSummary = "184 MB",
                            onOpenListenTogether = {},
                            onOpenListenTogetherSettings = {},
                        )
                        PulseSettingsHeader(title = "ACCOUNTS & SOCIAL ROOMS")
                        PulseSettingsCard {
                            PulseSettingRow(
                                title = "YouTube Account",
                                subtitle = "Connected to YouTube Music • Tap to switch account",
                                leadingIcon = PulseIcons.PlayArrow,
                                badgeText = "ACTIVE",
                                showChevron = true,
                                onClick = {},
                            )
                            PulseSettingDivider()
                            PulseSettingRow(
                                title = "Listen Together",
                                subtitle = "Share a room code and stream in real-time sync",
                                leadingIcon = PulseIcons.Groups,
                                badgeText = "LIVE",
                                showChevron = true,
                                onClick = {},
                            )
                            PulseSettingDivider()
                            PulseSettingRow(
                                title = "High performance mode",
                                subtitle = "On by default for silky 120fps scrolling",
                                leadingIcon = PulseIcons.GraphicEq,
                                switchState = true to {},
                            )
                        }
                        DiscoveryMixSlider(
                            ratio = 0.2f,
                            onRatioChange = {},
                        )
                    }
                }
            }

        assertTrue(settingsMobileLight > 5_000, "Settings BoardUI mobile light PNG too small: $settingsMobileLight")
        assertTrue(settingsMobileDark > 5_000, "Settings BoardUI mobile dark PNG too small: $settingsMobileDark")
    }

    @Test
    fun abLoopStateTracksConfiguredAndActiveBounds() {
        val empty = com.pulse.music.viewModel.SharedViewModel.AbLoopState()
        assertTrue(!empty.isConfigured && !empty.isActive)

        val startOnly = com.pulse.music.viewModel.SharedViewModel.AbLoopState(videoId = "abc", startMs = 15_000L, endMs = null)
        assertTrue(startOnly.isConfigured && !startOnly.isActive)

        val active = com.pulse.music.viewModel.SharedViewModel.AbLoopState(videoId = "abc", startMs = 15_000L, endMs = 45_000L)
        assertTrue(active.isConfigured && active.isActive)

        val invalid = com.pulse.music.viewModel.SharedViewModel.AbLoopState(videoId = "abc", startMs = 45_000L, endMs = 15_000L)
        assertTrue(invalid.isConfigured && !invalid.isActive)
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun otaUpdateAndExpressiveProgressRenderUnderMaterialExpressiveTheme() {
        val sampleUpdate = com.manikandan.domain.data.model.update.UpdateData(
            tagName = "v4.2.13",
            releaseTime = "2026-12-23T15:30:00Z",
            title = "Pulse Music v4.2.13 - Canvas Video & Material Expressive",
            body = "Canvas fixes & Material Expressive notifications",
            changelog = listOf(
                "Canvas Video Smoothness: Fixed Android & Desktop video stalls",
                "Material 3 Expressive: Wavy progress bars & morphing loaders",
                "Update Notifications: Full What's New details in notifications",
            ),
        )

        val lightPngSize =
            saveScenePng(420, 780, "ota-m3e-light.png") {
                MaterialExpressiveTheme(colorScheme = testColorScheme(isDark = false)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        com.pulse.music.ui.screen.home.HomeUpdateNotificationCard(
                            update = sampleUpdate,
                            downloadState =
                                com.pulse.music.viewModel.SharedViewModel.UpdateDownloadState.Downloading(
                                    progress = 0.64f,
                                    downloadedBytes = 18_800_000L,
                                    totalBytes = 29_400_000L,
                                ),
                            onDownload = {},
                            onDismiss = {},
                        )
                        ExpressiveWavyProgressBar(progress = { 0.45f })
                        ExpressiveIndeterminateWavyBar()
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ExpressiveLoadingSpinner(modifier = Modifier.size(36.dp), contained = true)
                            ExpressiveCircularWavySpinner(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }

        val darkPngSize =
            saveScenePng(420, 780, "ota-m3e-dark.png") {
                MaterialExpressiveTheme(colorScheme = testColorScheme(isDark = true)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        com.pulse.music.ui.screen.home.HomeUpdateNotificationCard(
                            update = sampleUpdate,
                            downloadState = com.pulse.music.viewModel.SharedViewModel.UpdateDownloadState.ReadyToInstall,
                            onDownload = {},
                            onDismiss = {},
                        )
                        com.pulse.music.ui.screen.home.AppUpdateHistoryNotificationItem(
                            notification = com.manikandan.domain.data.entities.NotificationEntity(
                                channelId = "pulse_app_update_4.2.13",
                                name = "Pulse Music v4.2.13 Update Available",
                                type = com.manikandan.domain.data.entities.NotificationEntity.TYPE_APP_UPDATE,
                                link = sampleUpdate.releaseUrl(),
                                description = sampleUpdate.formatNotificationSummary(maxLines = 4),
                            ),
                            onInstallUpdate = {},
                        )
                    }
                }
            }

        assertTrue(lightPngSize > 3_000, "OTA light MaterialExpressive PNG too small: $lightPngSize")
        assertTrue(darkPngSize > 3_000, "OTA dark MaterialExpressive PNG too small: $darkPngSize")
    }
}
