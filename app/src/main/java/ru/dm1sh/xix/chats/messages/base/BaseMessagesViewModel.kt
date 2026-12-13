/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package ru.dm1sh.xix.chats.messages.base

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.messages.Interaction
import ru.dm1sh.xix.chats.messages.chat.secret.SecretChatViewModel
import ru.dm1sh.xix.chats.messages.chat.usual.ChatMessagesViewModel
import ru.dm1sh.xix.chats.messages.deepforwarded.DeepForwardedViewModel
import ru.dm1sh.xix.chats.messages.starred.StarredMessagesViewModel
import ru.dm1sh.xix.chats.tools.ChatStorage
import ru.dm1sh.xix.model.WrappedLiveData
import ru.dm1sh.xix.model.WrappedMutableLiveData
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.model.messages.WrappedMessage
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.utils.ListsCache
import ru.dm1sh.xix.utils.subscribeSmart
import javax.inject.Inject

abstract class BaseMessagesViewModel(protected val api: ApiService) : ViewModel() {

    /**
     * stored in natural ui order: eldest first
     */
    protected val messages = arrayListOf<WrappedMessage>()

    protected val interactionsLiveData = WrappedMutableLiveData<Interaction>()

    fun getInteraction() = interactionsLiveData as WrappedLiveData<Interaction>

    /**
     * true while the first page of messages is being loaded
     */
    open val isRefreshing: Boolean
        get() = false

    abstract fun loadMessages(offset: Int = 0)

    /**
     * shows the messages stored before without touching the network
     */
    open fun loadCachedMessages() {}

    fun getStoredMessages() = ArrayList(messages)

    fun loadVideo(
            context: Context,
            video: Video,
            onLoaded: (String) -> Unit,
            onError: (String) -> Unit
    ) {
        api.getVideos(
                video.videoId,
                video.accessKey ?: "",
                1, 0
        )
                .subscribeSmart({ response ->
                    if (response.items.isNotEmpty() && response.items[0].player != null) {
                        onLoaded(response.items[0].player ?: "")
                    } else {
                        onError(context.getString(R.string.not_playable_video))
                    }
                }, onError)
    }

    protected fun onMessagesLoaded(items: ArrayList<Message>, offset: Int = 0) {
        val newMessages = items.reversed().map(::WrappedMessage)
        if (offset == 0) {
            messages.clear()
            interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.CLEAR))
        }
        messages.addAll(0, newMessages)
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.ADD, 0, newMessages))

    }

    protected fun onErrorOccurred(error: String) {
        interactionsLiveData.value = Wrapper(error = error)
    }

    class Factory @Inject constructor(
            private val api: ApiService,
            private val context: Context,
            private val chatStorage: ChatStorage,
            private val listsCache: ListsCache
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>) = when (modelClass) {
            StarredMessagesViewModel::class.java -> StarredMessagesViewModel(api) as T
            DeepForwardedViewModel::class.java -> DeepForwardedViewModel(api) as T
            ChatMessagesViewModel::class.java -> ChatMessagesViewModel(api, chatStorage, listsCache) as T
            SecretChatViewModel::class.java -> SecretChatViewModel(api, context) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class $modelClass")
        }
    }
}