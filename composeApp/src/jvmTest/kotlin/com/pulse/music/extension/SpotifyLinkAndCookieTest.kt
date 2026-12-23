package com.pulse.music.extension

import com.pulse.music.expect.ui.hasSpotifyAuthTokens
import com.pulse.music.expect.ui.sanitizeSpotifyCookie
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpotifyLinkAndCookieTest {
    @Test
    fun `toAppDeepLinkOrNull maps spotify web, intl, and URI links`() {
        assertEquals(
            "pulsemusic://playlist?list=spotify:37i9dQZF1DXcBWIGoYBM5M",
            "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc".toAppDeepLinkOrNull()?.toString(),
        )
        assertEquals(
            "pulsemusic://playlist?list=spotify:37i9dQZF1DXcBWIGoYBM5M",
            "https://open.spotify.com/intl-en/playlist/37i9dQZF1DXcBWIGoYBM5M".toAppDeepLinkOrNull()?.toString(),
        )
        assertEquals(
            "pulsemusic://playlist?list=spotify:37i9dQZF1DXcBWIGoYBM5M",
            "spotify:playlist:37i9dQZF1DXcBWIGoYBM5M".toAppDeepLinkOrNull()?.toString(),
        )
        assertEquals(
            "pulsemusic://album?id=spotify:album:4aawyAB9vmqN3uQ7FjRGTy",
            "https://open.spotify.com/album/4aawyAB9vmqN3uQ7FjRGTy".toAppDeepLinkOrNull()?.toString(),
        )
        assertEquals(
            "pulsemusic://watch?v=sp_track:4uLU6hMCjMI75M1A2tKUQC",
            "spotify:track:4uLU6hMCjMI75M1A2tKUQC".toAppDeepLinkOrNull()?.toString(),
        )
    }

    @Test
    fun `sanitizeSpotifyCookie unescapes windows cmd curl quotes and removes duplicate prefix`() {
        val token = "AQB_cmd_escaped_spotify_token_999"
        val cmdCurl =
            """curl ^"https://open.spotify.com/^" -H ^"cookie: sp_t=abc; sp_dc=$token^" --compressed"""
        val sanitized = sanitizeSpotifyCookie(cmdCurl)
        assertEquals("sp_dc=$token", sanitized)
        assertTrue(hasSpotifyAuthTokens(sanitized))
    }
}
