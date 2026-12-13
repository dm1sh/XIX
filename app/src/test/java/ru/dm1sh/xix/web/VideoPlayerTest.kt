package ru.dm1sh.xix.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlayerTest {

    @Test fun vkPlayersAreDetected() {
        assertTrue(VideoPlayer.isVkPlayer("https://vk.com/video_ext.php?oid=-1&id=2&hash=abc&__ref=vk.api&api_hash=def"))
        assertTrue(VideoPlayer.isVkPlayer("https://vkvideo.ru/video_ext.php?oid=1&id=2&hash=abc"))
        assertTrue(VideoPlayer.isVkPlayer("https://m.vk.ru/video_ext.php?oid=1&id=2"))

        assertFalse(VideoPlayer.isVkPlayer("https://www.youtube.com/embed/abc?__ref=vk.api"))
        assertFalse(VideoPlayer.isVkPlayer("https://vk.com/video1_2"))
        assertFalse(VideoPlayer.isVkPlayer("https://notvk.com/video_ext.php?oid=1&id=2"))
        assertFalse(VideoPlayer.isVkPlayer("https://vk.com.evil.org/video_ext.php?oid=1&id=2"))
    }

    @Test fun vkUrlsAreDetected() {
        assertTrue(VideoPlayer.isVkUrl("https://vk.com"))
        assertTrue(VideoPlayer.isVkUrl("https://login.vk.com/?act=check"))
        assertTrue(VideoPlayer.isVkUrl("https://vkvideo.ru/video1_2"))

        assertFalse(VideoPlayer.isVkUrl("https://example.com/?to=https://vk.com/"))
        assertFalse(VideoPlayer.isVkUrl("https://vk.com.evil.org/"))
        assertFalse(VideoPlayer.isVkUrl("intent://vk.com/video1_2"))
    }

    @Test fun urlsAreFixed() {
        assertEquals("https://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("//vk.com/video_ext.php?oid=1"))
        assertEquals("https://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("vk.com/video_ext.php?oid=1"))
        assertEquals("http://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("http://vk.com/video_ext.php?oid=1"))
    }

    @Test fun pageUrlIsBuiltFromPlayer() {
        assertEquals("https://vk.com/video-1_2",
                VideoPlayer.getPageUrl("https://vk.com/video_ext.php?oid=-1&id=2&hash=abc&api_hash=def"))
        assertEquals("https://vk.com/video3_4",
                VideoPlayer.getPageUrl("https://vkvideo.ru/video_ext.php?id=4&hash=abc&oid=3"))
        assertEquals("https://vkvideo.ru/video_ext.php?hash=abc",
                VideoPlayer.getPageUrl("https://vkvideo.ru/video_ext.php?hash=abc"))
    }

    @Test fun userAgentBecomesDesktop() {
        assertEquals("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/120.0.6099.230 Safari/537.36",
                VideoPlayer.getDesktopUserAgent("Mozilla/5.0 (Linux; Android 14; Pixel 7 Build/UQ1A.240205.002; wv) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.6099.230 Mobile Safari/537.36"))

        val mobileRegex = Regex("Mobile|mini|Fennec|Android|iP(ad|od|hone)")
        assertFalse(mobileRegex.containsMatchIn(VideoPlayer.getDesktopUserAgent("")))
        assertFalse(mobileRegex.containsMatchIn(VideoPlayer.getDesktopUserAgent("Dalvik/2.1.0 (Linux; U; Android 14)")))
        assertFalse(mobileRegex.containsMatchIn(VideoPlayer.getDesktopUserAgent(
                "Mozilla/5.0 (Linux; Android 9; SM-G960F) AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Version/4.0 Chrome/74.0.3729.157 Mobile Safari/537.36 Opera mini")))
    }
}
