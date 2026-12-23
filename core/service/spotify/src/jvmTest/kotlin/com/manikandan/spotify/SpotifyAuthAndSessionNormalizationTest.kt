package com.manikandan.spotify

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SpotifyAuthAndSessionNormalizationTest {
    @Test
    fun `cleanSpdcValue strips repeated prefixes quotes and cookie attributes`() {
        val rawToken = "AQB_example_session_token_987654321"
        assertEquals(rawToken, SpotifyClient.cleanSpdcValue(rawToken))
        assertEquals(rawToken, SpotifyClient.cleanSpdcValue("sp_dc=$rawToken"))
        assertEquals(rawToken, SpotifyClient.cleanSpdcValue("sp_dc=sp_dc=\"$rawToken\"; Path=/; HttpOnly"))
        assertEquals(rawToken, SpotifyClient.cleanSpdcValue("  'sp_dc=$rawToken'  "))
    }

    @Test
    fun `extractEmbeddedSessionTokenInfo preserves isAnonymous flag from session JSON`() {
        val anonHtml =
            """
            <html><script id="session" type="application/json">{"accessToken":"BQAnonymousTokenLongEnough123456","isAnonymous":true}</script></html>
            """.trimIndent()
        val anonParsed = SpotApiBundleSession(SpotifyClient()).extractEmbeddedSessionTokenInfo(anonHtml)
        assertNotNull(anonParsed)
        assertEquals("BQAnonymousTokenLongEnough123456", anonParsed.first)
        assertTrue(anonParsed.second)

        val authHtml =
            """
            <html><script id="session" type="application/json">{"accessToken":"BQAuthTokenLongEnough123456789","isAnonymous":false}</script></html>
            """.trimIndent()
        val authParsed = SpotApiBundleSession(SpotifyClient()).extractEmbeddedSessionTokenInfo(authHtml)
        assertNotNull(authParsed)
        assertEquals("BQAuthTokenLongEnough123456789", authParsed.first)
        assertFalse(authParsed.second)
    }
}
