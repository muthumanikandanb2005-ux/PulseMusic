package com.pulse.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.manikandan.domain.data.player.GenericMediaItem
import com.pulse.music.expect.ui.PlatformBackdrop
import com.pulse.music.ui.navigation.destination.home.AnalyticsDestination
import com.pulse.music.ui.navigation.destination.home.HomeDestination
import com.pulse.music.ui.navigation.destination.library.LibraryDestination
import com.pulse.music.ui.navigation.destination.library.MixForYouDestination
import com.pulse.music.ui.navigation.destination.search.SearchDestination
import com.pulse.music.ui.screen.MiniPlayer
import com.pulse.music.ui.theme.LocalIsDarkTheme
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.SharedViewModel
import org.jetbrains.compose.resources.stringResource
import kotlin.reflect.KClass

private val CapsuleShape = RoundedCornerShape(18.dp)
private val IndicatorShape = RoundedCornerShape(14.dp)

@Composable
actual fun LiquidGlassAppBottomNavigationBar(
    startDestination: Any,
    navController: NavController,
    backdrop: PlatformBackdrop,
    viewModel: SharedViewModel,
    isScrolledToTop: Boolean,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    onOpenNowPlaying: () -> Unit,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val toolbarInteraction = rememberGlassInteraction()
    val searchFabInteraction = rememberGlassInteraction()
    val isDark = LocalIsDarkTheme.current
    val luminanceAnimation = remember { Animatable(if (isDark) 0.35f else 0.75f) }
    LaunchedEffect(isDark) {
        luminanceAnimation.animateTo(if (isDark) 0.35f else 0.75f, tween(300))
    }

    val haptic = LocalHapticFeedback.current
    val nowPlayingData by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val isShowMiniPlayer by remember {
        derivedStateOf {
            val item = nowPlayingData?.mediaItem
            item != null && item != GenericMediaItem.EMPTY
        }
    }

    val barTabs =
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
        )
    val allTabs = barTabs + BottomNavScreen.Search

    var selectedIndex by rememberSaveable {
        mutableIntStateOf(
            when (startDestination) {
                is HomeDestination -> BottomNavScreen.Home.ordinal
                is SearchDestination -> BottomNavScreen.Search.ordinal
                is LibraryDestination -> BottomNavScreen.Library.ordinal
                is AnalyticsDestination -> BottomNavScreen.Analytics.ordinal
                is MixForYouDestination -> BottomNavScreen.MixForYou.ordinal
                else -> BottomNavScreen.Home.ordinal
            },
        )
    }

    LaunchedEffect(showAnalyticsTab, showMixForYouTab) {
        if ((!showAnalyticsTab && selectedIndex == BottomNavScreen.Analytics.ordinal) ||
            (!showMixForYouTab && selectedIndex == BottomNavScreen.MixForYou.ordinal)
        ) {
            selectedIndex = BottomNavScreen.Home.ordinal
        }
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(currentBackStackEntry) {
        val currentDestination = currentBackStackEntry?.destination ?: return@LaunchedEffect
        val matched =
            allTabs.firstOrNull { screen ->
                currentDestination.hierarchy.any { it.hasRoute(screen.destination::class) }
            }
        if (matched != null) {
            selectedIndex = matched.ordinal
        }
    }

    fun selectTab(targetOrdinal: Int) {
        val screen = allTabs.firstOrNull { it.ordinal == targetOrdinal } ?: return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (navController.currentBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(screen.destination::class)
            } == true
        ) {
            reloadDestinationIfNeeded(screen.destination::class)
        } else {
            selectedIndex = targetOrdinal
            navController.navigate(screen.destination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val activeBarPos = barTabs.indexOfFirst { it.ordinal == selectedIndex }
    val animatedIndicatorIndex by animateFloatAsState(
        targetValue = if (activeBarPos >= 0) activeBarPos.toFloat() else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
    )

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isShowMiniPlayer,
            enter = slideInVertically { it / 2 } + fadeIn(tween(180)),
            exit = slideOutVertically { it / 2 } + fadeOut(tween(150)),
        ) {
            MiniPlayer(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                backdrop = backdrop,
                onClick = onOpenNowPlaying,
                onClose = {
                    viewModel.stopPlayer()
                    viewModel.isServiceRunning = false
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(62.dp)
                        .drawInteractiveGlass(
                            isDark = isDark,
                            backdrop = backdrop,
                            layer = layer,
                            luminanceAnimation = luminanceAnimation.value,
                            shape = CapsuleShape,
                            interaction = toolbarInteraction,
                        )
                        .padding(4.dp),
            ) {
                val count = barTabs.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                if (activeBarPos >= 0) {
                    Box(
                        modifier =
                            Modifier
                                .offset(x = slotWidth * animatedIndicatorIndex)
                                .width(slotWidth)
                                .fillMaxHeight()
                                .clip(IndicatorShape)
                                .background(
                                    if (isDark) {
                                        Color.White.copy(alpha = 0.14f)
                                    } else {
                                        Color.Black.copy(alpha = 0.08f)
                                    },
                                ),
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    barTabs.forEach { screen ->
                        val selected = selectedIndex == screen.ordinal
                        val tintColor =
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                if (isDark) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.8f)
                            }
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(IndicatorShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        selectTab(screen.ordinal)
                                    },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CompositionLocalProvider(LocalContentColor provides tintColor) {
                                screen.icon()
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(screen.title),
                                    style =
                                        typo().labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            val searchSelected = selectedIndex == BottomNavScreen.Search.ordinal
            val searchTint =
                if (searchSelected) {
                    MaterialTheme.colorScheme.primary
                } else if (isDark) {
                    Color.White.copy(alpha = 0.9f)
                } else {
                    Color.Black.copy(alpha = 0.85f)
                }
            Box(
                modifier =
                    Modifier
                        .size(58.dp)
                        .drawInteractiveGlass(
                            isDark = isDark,
                            backdrop = backdrop,
                            layer = layer,
                            luminanceAnimation = luminanceAnimation.value,
                            shape = CircleShape,
                            interaction = searchFabInteraction,
                        )
                        .clip(CircleShape)
                        .clickable { selectTab(BottomNavScreen.Search.ordinal) },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides searchTint) {
                    BottomNavScreen.Search.icon()
                }
            }
        }
    }
}
