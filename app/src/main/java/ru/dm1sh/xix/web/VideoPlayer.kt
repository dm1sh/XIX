package ru.dm1sh.xix.web

import android.content.Context
import ru.dm1sh.xix.utils.BrowsingUtils

object VideoPlayer {

    private const val VK_HOSTS = "(?:[\\w-]+\\.)*(?:vk\\.com|vk\\.ru|vkvideo\\.ru)"

    private val vkUrlRegex = Regex("^https?://$VK_HOSTS(?::\\d+)?(?:[/?#].*)?$", RegexOption.IGNORE_CASE)
    private val vkPlayerRegex = Regex("^https?://$VK_HOSTS/video_ext\\.php\\?.+$", RegexOption.IGNORE_CASE)
    private val ownerIdRegex = Regex("[?&]oid=(-?\\d+)(?:&|#|$)")
    private val videoIdRegex = Regex("[?&]id=(\\d+)(?:&|#|$)")

    /**
     * the same check vk uses to detect a mobile browser
     */
    private val mobileRegex = Regex("Mobile|mini|Fennec|Android|iP(ad|od|hone)")

    private const val DESKTOP_PLATFORM = "(X11; Linux x86_64)"
    private const val DESKTOP_USER_AGENT = "Mozilla/5.0 $DESKTOP_PLATFORM " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

    /**
     * vk refuses to play its embedded player in a mobile browser,
     * so it is played inside the app. other players are opened as before
     */
    fun open(context: Context?, playerUrl: String?, ignoreNative: Boolean = false) {
        context ?: return
        playerUrl ?: return

        val url = getFixedUrl(playerUrl)
        if (isVkPlayer(url)) {
            VideoPlayerActivity.launch(context, url)
        } else {
            BrowsingUtils.openUrl(context, playerUrl, ignoreNative)
        }
    }

    internal fun isVkPlayer(url: String) = vkPlayerRegex.matches(url)

    internal fun isVkUrl(url: String) = vkUrlRegex.matches(url)

    internal fun getFixedUrl(url: String) = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http://") || url.startsWith("https://") -> url
        else -> "https://$url"
    }

    /**
     * @return page of the video to be opened outside of the app
     */
    internal fun getPageUrl(playerUrl: String): String {
        val ownerId = ownerIdRegex.find(playerUrl)?.groupValues?.get(1)
        val videoId = videoIdRegex.find(playerUrl)?.groupValues?.get(1)
        return when {
            ownerId != null && videoId != null -> "https://vk.com/video${ownerId}_$videoId"
            else -> playerUrl
        }
    }

    /**
     * @param userAgent user agent of the system web view
     */
    internal fun getDesktopUserAgent(userAgent: String): String {
        val desktop = userAgent
                .replaceFirst(Regex("\\([^)]*\\)"), DESKTOP_PLATFORM)
                .replace(Regex("\\s+Version/\\S+"), "")
                .replace(Regex("\\s+Mobile\\b"), "")
        return when {
            "Chrome/" !in desktop || mobileRegex.containsMatchIn(desktop) -> DESKTOP_USER_AGENT
            else -> desktop
        }
    }
}
