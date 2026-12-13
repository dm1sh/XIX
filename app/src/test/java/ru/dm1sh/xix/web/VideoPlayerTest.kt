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
        assertTrue(VideoPlayer.isVkUrl("https://id.vk.ru/auth?app_id=1"))
        assertTrue(VideoPlayer.isVkUrl("https://m.vkvideo.ru/video1_2"))

        assertFalse(VideoPlayer.isVkUrl("https://example.com/?to=https://vk.com/"))
        assertFalse(VideoPlayer.isVkUrl("https://vk.com.evil.org/"))
        assertFalse(VideoPlayer.isVkUrl("intent://vk.com/video1_2"))
    }

    @Test fun urlsAreFixed() {
        assertEquals("https://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("//vk.com/video_ext.php?oid=1"))
        assertEquals("https://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("vk.com/video_ext.php?oid=1"))
        assertEquals("http://vk.com/video_ext.php?oid=1", VideoPlayer.getFixedUrl("http://vk.com/video_ext.php?oid=1"))
    }

    @Test fun playerLosesApiParams() {
        assertEquals("https://vkvideo.ru/video_ext.php?oid=-1&id=2&hash=abc",
                VideoPlayer.getPlayerUrl("https://vk.com/video_ext.php?oid=-1&id=2&hash=abc&__ref=vk.api&api_hash=def"))
        assertEquals("https://vkvideo.ru/video_ext.php?oid=1&id=2&hash=abc&hd=2",
                VideoPlayer.getPlayerUrl("https://vk.ru/video_ext.php?api_hash=def&oid=1&id=2&hash=abc&hd=2#top"))
        assertEquals("https://vkvideo.ru/video_ext.php?oid=1&id=2&hash=abc",
                VideoPlayer.getPlayerUrl("https://vkvideo.ru/video_ext.php?oid=1&id=2&hash=abc"))
    }

    @Test fun playerWithoutHashIsNotChanged() {
        val noHash = "https://vk.com/video_ext.php?oid=-1&id=2&__ref=vk.api&api_hash=def"
        assertEquals(noHash, VideoPlayer.getPlayerUrl(noHash))
        val emptyHash = "https://vk.com/video_ext.php?oid=-1&id=2&hash=&api_hash=def"
        assertEquals(emptyHash, VideoPlayer.getPlayerUrl(emptyHash))
        val other = "https://www.youtube.com/embed/abc?hash=abc&api_hash=def"
        assertEquals(other, VideoPlayer.getPlayerUrl(other))
    }

    @Test fun pageUrlIsBuiltFromPlayer() {
        assertEquals("https://vkvideo.ru/video-1_2",
                VideoPlayer.getPageUrl("https://vk.com/video_ext.php?oid=-1&id=2&hash=abc&api_hash=def"))
        assertEquals("https://vkvideo.ru/video3_4",
                VideoPlayer.getPageUrl("https://vkvideo.ru/video_ext.php?id=4&hash=abc&oid=3", " "))
        assertEquals("https://vkvideo.ru/video_ext.php?hash=abc",
                VideoPlayer.getPageUrl("https://vkvideo.ru/video_ext.php?hash=abc", "key"))
    }

    @Test fun pageUrlHasAccessKey() {
        assertEquals("https://vkvideo.ru/video-1_2?list=ln-AbC123",
                VideoPlayer.getPageUrl("https://vk.com/video_ext.php?oid=-1&id=2&hash=abc", "ln-AbC123"))
        assertEquals("https://vkvideo.ru/video3_4?list=a%26b",
                VideoPlayer.getPageUrl("https://vk.com/video_ext.php?oid=3&id=4&hash=abc", "a&b"))
    }

    @Test fun describedUrlHasNoSecrets() {
        assertEquals("vkvideo.ru/video_ext.php?oid,id,hash",
                VideoPlayer.describeUrl("https://vkvideo.ru/video_ext.php?oid=-123&id=456&hash=abc#t"))
        assertEquals("m.vkvideo.ru/video-N_N?list",
                VideoPlayer.describeUrl("https://m.vkvideo.ru/video-17791956_456240206?list=ln-key"))
        assertEquals("id.vk.ru/auth?", VideoPlayer.describeUrl("https://id.vk.ru/auth"))
        assertEquals("vk.com/?", VideoPlayer.describeUrl("https://vk.com"))
        assertEquals("null", VideoPlayer.describeUrl(null))
    }
}
