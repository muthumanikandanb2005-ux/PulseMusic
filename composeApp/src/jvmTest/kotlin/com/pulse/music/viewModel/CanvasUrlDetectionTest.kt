package com.pulse.music.viewModel

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CanvasUrlDetectionTest {
    @Test
    fun detectsAllSupportedCanvasVideoFormatsAndRejectsImages() {
        assertTrue("https://canvaz.scdn.co/upload/artist/abc/video/123.mp4".isCanvasVideoUrl())
        assertTrue("https://mvod.itunes.apple.com/itunes-assets/HLSVideo/v1/master.m3u8".isCanvasVideoUrl())
        assertTrue("https://rr4---sn-a5mlrn7z.googlevideo.com/videoplayback?expire=1700000&mime=video%2Fmp4&itag=136".isCanvasVideoUrl())
        assertTrue("https://cdn.example.com/stream?mime=video/mp4".isCanvasVideoUrl())
        assertFalse("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg".isCanvasVideoUrl())
        assertFalse("https://is1-ssl.mzstatic.com/image/thumb/Music/cover.webp".isCanvasVideoUrl())
    }
}
