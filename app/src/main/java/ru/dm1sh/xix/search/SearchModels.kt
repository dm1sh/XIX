package ru.dm1sh.xix.search

import com.google.gson.annotations.SerializedName

/** Search IDs use Long; no narrowing is performed while decoding VK JSON. */
data class SearchResult(val peerId: Long, val title: String, val photo: String?, val isOnline: Boolean = false)

data class SearchUser(
    val id: Long = 0,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("photo_100") val photo: String? = null,
    val online: Int = 0
) {
    fun toResult() = SearchResult(id, listOfNotNull(firstName, lastName).joinToString(" "), photo, online == 1)
}

data class SearchPeer(val id: Long = 0)
data class SearchChatPhoto(@SerializedName("photo_100") val photo: String? = null)
data class SearchChatSettings(val title: String? = null, val photo: SearchChatPhoto? = null)
data class SearchConversation(val peer: SearchPeer? = null, @SerializedName("chat_settings") val settings: SearchChatSettings? = null)
data class SearchGroup(val id: Long = 0, val name: String? = null, @SerializedName("photo_100") val photo: String? = null)
data class SearchConversations(
    val items: List<SearchConversation> = emptyList(),
    val profiles: List<SearchUser> = emptyList(),
    val groups: List<SearchGroup> = emptyList()
) {
    fun toResults(): List<SearchResult> = items.mapNotNull { item ->
        val id = item.peer?.id ?: return@mapNotNull null
        when {
            id >= 2000000000L -> SearchResult(id, item.settings?.title.orEmpty(), item.settings?.photo?.photo)
            id < 0 -> groups.find { it.id == -id }?.let { SearchResult(id, it.name.orEmpty(), it.photo) }
                ?: SearchResult(id, "id$id", null)
            else -> profiles.find { it.id == id }?.toResult() ?: SearchResult(id, "id$id", null)
        }
    }
}
