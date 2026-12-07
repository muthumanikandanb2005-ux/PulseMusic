package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
actual fun WindowsTitleBarTrustSeal(
    isDark: Boolean,
    tint: Color,
    modifier: Modifier,
) {
}

@Composable
actual fun WindowsTrustSealSettingsRow(
    isDark: Boolean,
    titleColor: Color,
    subtitleColor: Color,
    cardBackground: Color,
    divider: @Composable () -> Unit,
) {
}

@Composable
actual fun WindowsCreditTrustBadge() {
}
