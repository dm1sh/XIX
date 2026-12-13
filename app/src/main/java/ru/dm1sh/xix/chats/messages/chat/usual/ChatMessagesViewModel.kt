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

package ru.dm1sh.xix.chats.messages.chat.usual

import ru.dm1sh.xix.chats.messages.chat.base.BaseChatMessagesViewModel
import ru.dm1sh.xix.chats.tools.ChatStorage
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.utils.ListsCache
import ru.dm1sh.xix.utils.applySchedulers
import ru.dm1sh.xix.utils.subscribeSmart
import java.io.File

class ChatMessagesViewModel(
        api: ApiService,
        private val chatStorage: ChatStorage,
        override val messagesCache: ListsCache
) : BaseChatMessagesViewModel(api) {

    override fun attachPhoto(
            path: String,
            onAttached: (String, Attachment) -> Unit,
            onFailed: (String) -> Unit
    ) {
        upload<Attachment>(path, { onAttached(path, it) }, onFailed) { onSuccess, onError ->
            api.getPhotoUploadServer()
                    .subscribeSmart({ uploadServer ->
                        val uploadUrl = uploadServer.uploadUrl
                        if (uploadUrl.isNullOrEmpty()) {
                            onError("no upload server")
                            return@subscribeSmart
                        }
                        api.uploadPhoto(uploadUrl, createUploadBody("photo", File(path)))
                                .compose(applySchedulers())
                                .subscribe({ uploaded ->
                                    if (!uploaded.hasPhoto()) {
                                        onError("photo is not accepted: ${uploaded.getErrorDescription()}")
                                        return@subscribe
                                    }
                                    api.saveMessagePhoto(
                                            uploaded.photo ?: "",
                                            uploaded.hash ?: "",
                                            uploaded.server
                                    )
                                            .subscribeSmart({ photos ->
                                                val photo = photos.firstOrNull()
                                                if (photo != null) {
                                                    onSuccess(Attachment(photo))
                                                } else {
                                                    onError("photo is not saved")
                                                }
                                            }, onError)
                                }, { error ->
                                    onError(error.message ?: "null")
                                })
                    }, onError)
        }
    }

    override fun prepareTextOut(text: String?) = text ?: ""

    override fun prepareTextIn(text: String) = text

    fun getMessageText() = chatStorage.getMessageText(peerId)

    fun invalidateMessageText(text: String) {
        chatStorage.setMessageText(peerId, text)
    }
}