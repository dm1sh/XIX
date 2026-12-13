package ru.dm1sh.xix.chats.messages.reactions

import ru.dm1sh.xix.network.response.ReactionsAssetsResponse

/**
 * images of reactions. vk doesn't have fixed urls for them,
 * so they are fetched once and kept while the app is alive
 */
object ReactionAssets {

    private var urls = mapOf<Int, String>()

    /**
     * reactions that can be sent, in the order to show
     */
    var sendableIds = listOf<Int>()
        private set

    val isLoaded: Boolean
        get() = urls.isNotEmpty()

    fun getUrl(reactionId: Int): String? = urls[reactionId]

    fun update(response: ReactionsAssetsResponse) {
        val urls = linkedMapOf<Int, String>()
        response.assets?.forEach { asset ->
            val url = asset.links?.staticUrl
            if (asset.reactionId != 0 && !url.isNullOrBlank()) {
                urls[asset.reactionId] = url
            }
        }
        if (urls.isEmpty()) return

        this.urls = urls
        sendableIds = response.reactionIds
                ?.filter { it in urls }
                ?.takeIf { it.isNotEmpty() }
                ?: urls.keys.toList()
    }
}
