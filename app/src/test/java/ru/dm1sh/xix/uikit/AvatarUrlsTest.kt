package ru.dm1sh.xix.uikit

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dm1sh.xix.uikit.utils.AvatarUrls

class AvatarUrlsTest {

    private val base = "https://sun9-71.userapi.com/s/v1/ig1/abc.jpg?quality=96&crop=5,5,1044,1044" +
            "&as=32x32,48x48,72x72,108x108,160x160&ava=1"

    @Test fun offersOtherSizesOfAvatar() {
        assertEquals(
                listOf("$base&cs=200x200", "$base&cs=50x50"),
                AvatarUrls.getFallbacks("$base&cs=100x100")
        )
        assertEquals(
                listOf("$base&cs=100x100", "$base&cs=50x50"),
                AvatarUrls.getFallbacks("$base&cs=200x200")
        )
    }

    @Test fun keepsOtherParametersUntouched() {
        assertEquals(
                listOf("https://example.com/a.jpg?cs=200x200&ava=1", "https://example.com/a.jpg?cs=50x50&ava=1"),
                AvatarUrls.getFallbacks("https://example.com/a.jpg?cs=100x100&ava=1")
        )
    }

    @Test fun offersNothingForUrlsWithoutSize() {
        assertEquals(emptyList<String>(), AvatarUrls.getFallbacks(null))
        assertEquals(emptyList<String>(), AvatarUrls.getFallbacks(base))
        assertEquals(emptyList<String>(), AvatarUrls.getFallbacks("https://vk.com/images/camera_100.png"))
        assertEquals(emptyList<String>(), AvatarUrls.getFallbacks("$base&cs=640x480"))
    }
}
