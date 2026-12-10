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

data class SearchPeer(val id: Long = 0, val type: String? = null)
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
        val user = profiles.find { it.id == id }
        val group = if (id < 0 && id != Long.MIN_VALUE) groups.find { it.id == -id } else null
        when (item.peer?.type) {
            "chat" -> SearchResult(id, item.settings?.title.orEmpty(), item.settings?.photo?.photo)
            "user" -> user?.toResult() ?: SearchResult(id, "id$id", null)
            "group" -> group?.let { SearchResult(id, it.name.orEmpty(), it.photo) }
                ?: SearchResult(id, "id$id", null)
            else -> user?.toResult() ?: group?.let { SearchResult(id, it.name.orEmpty(), it.photo) }
                ?: item.settings?.let { SearchResult(id, it.title.orEmpty(), it.photo?.photo) }
                ?: SearchResult(id, "id$id", null)
        }
    }
}
