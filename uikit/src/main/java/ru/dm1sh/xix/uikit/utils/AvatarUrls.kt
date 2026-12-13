package ru.dm1sh.xix.uikit.utils

object AvatarUrls {

    private val SIZE = Regex("([?&]cs=)(\\d+)x(\\d+)")

    private val FALLBACK_SIZES = listOf(200, 100, 50)

    /**
     * vk may have no picture of the size it returned itself while other sizes of it are fine.
     * returns urls of these sizes to try when [url] can't be loaded
     */
    fun getFallbacks(url: String?): List<String> {
        url ?: return emptyList()
        val match = SIZE.find(url) ?: return emptyList()
        val (prefix, width, height) = match.destructured
        if (width != height) return emptyList()

        return FALLBACK_SIZES
                .filter { it.toString() != width }
                .map { url.replaceRange(match.range, "$prefix${it}x$it") }
    }
}
