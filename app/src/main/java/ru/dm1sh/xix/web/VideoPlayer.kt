package ru.dm1sh.xix.web

import android.content.Context
import ru.dm1sh.xix.utils.BrowsingUtils
import java.net.URLEncoder

object VideoPlayer {

    private const val VK_HOSTS = "(?:[\\w-]+\\.)*(?:vk\\.com|vk\\.ru|vkvideo\\.ru)"
    private const val VIDEO_HOST = "https://vkvideo.ru"

    private val vkUrlRegex = Regex("^https?://$VK_HOSTS(?::\\d+)?(?:[/?#].*)?$", RegexOption.IGNORE_CASE)
    private val vkPlayerRegex = Regex("^https?://$VK_HOSTS/video_ext\\.php\\?.+$", RegexOption.IGNORE_CASE)
    private val ownerIdRegex = Regex("[?&]oid=(-?\\d+)(?:&|#|$)")
    private val videoIdRegex = Regex("[?&]id=(\\d+)(?:&|#|$)")

    private const val PARAM_HASH = "hash"

    /**
     * params that api adds to the player url
     */
    private val apiParams = setOf("api_hash", "__ref")

    /**
     * vk's embedded player is played inside the app. other players are opened as before
     *
     * @param accessKey access key of the video, makes its page available
     */
    fun open(
            context: Context?,
            playerUrl: String?,
            ignoreNative: Boolean = false,
            accessKey: String? = null
    ) {
        context ?: return
        playerUrl ?: return

        val url = getFixedUrl(playerUrl)
        if (isVkPlayer(url)) {
            VideoPlayerActivity.launch(context, getPlayerUrl(url), getPageUrl(url, accessKey))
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
     * the player opened by the url from api says "video unavailable".
     * without api params it plays the video by its hash like the players on websites do
     *
     * @return url of the player that needs no authorization
     */
    internal fun getPlayerUrl(playerUrl: String): String {
        val params = playerUrl.substringBefore('#')
                .substringAfter('?', "")
                .split('&')
                .filter { it.isNotEmpty() }
        val hasHash = params.any { it.startsWith("$PARAM_HASH=") && it.length > PARAM_HASH.length + 1 }
        if (!isVkPlayer(playerUrl) || !hasHash) return playerUrl

        val query = params
                .filterNot { it.substringBefore('=') in apiParams }
                .joinToString("&")
        return "$VIDEO_HOST/video_ext.php?$query"
    }

    /**
     * @return page of the video. vk shows it as unavailable without [accessKey]
     */
    internal fun getPageUrl(playerUrl: String, accessKey: String? = null): String {
        val ownerId = ownerIdRegex.find(playerUrl)?.groupValues?.get(1)
        val videoId = videoIdRegex.find(playerUrl)?.groupValues?.get(1)
        if (ownerId == null || videoId == null) return playerUrl

        val pageUrl = "$VIDEO_HOST/video${ownerId}_$videoId"
        return when {
            accessKey.isNullOrBlank() -> pageUrl
            else -> "$pageUrl?list=${URLEncoder.encode(accessKey, "UTF-8")}"
        }
    }

    /**
     * @return short description of the url for logs: it has no ids and keys
     */
    internal fun describeUrl(url: String?): String {
        url ?: return "null"

        val host = url.substringAfter("://", "").substringBefore('/').substringBefore('?')
        val path = url.substringAfter("://", "").substringBefore('?').substringBefore('#')
                .substringAfter('/', "")
                .replace(Regex("\\d{3,}"), "N")
        val params = url.substringBefore('#')
                .substringAfter('?', "")
                .split('&')
                .filter { it.isNotEmpty() }
                .joinToString(",") { it.substringBefore('=') }
        return "$host/$path?$params"
    }
}
