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

import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.fragment.app.Fragment
import ru.dm1sh.xix.base.ContentActivity
import ru.dm1sh.xix.base.FragmentPlacementActivity
import ru.dm1sh.xix.search.LargeIdMessageContextFragment
import ru.dm1sh.xix.chatowner.model.ChatOwner
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.data.dialogs.Dialog

class ChatActivity : ContentActivity() {

    override fun createFragment(intent: Intent?): Fragment {
        val args = intent?.extras
        val forwarded = args?.getString(FORWARDED)
        val shareText = args?.getString(SHARE_TEXT)
        val shareImages = args?.getStringArrayList(SHARE_IMAGE) ?: emptyList<String>()
        val dialog = args?.getParcelable(DIALOG) ?: Dialog(
            peerId = args?.getInt(PEER_ID) ?: 0,
            messageId = 0,
            title = args?.getString(TITLE) ?: "",
            photo = args?.getString(AVATAR),
            text = "",
            timeStamp = 0,
            isOut = false,
            isRead = true,
            unreadCount = 0,
            isOnline = false,
            isMute = false,
            isPinned = false,
            alias = null
        )
        return ChatMessagesFragment.newInstance(dialog, forwarded, shareText, shareImages, args?.getLong(TARGET_MESSAGE_ID, 0L) ?: 0L)
    }

    override fun getDraggableBottomMargin(): Int = 200

    override fun getNavigationBarColor() = Color.TRANSPARENT

    companion object {
        const val TARGET_MESSAGE_ID = "targetMessageId"
        const val DIALOG = "dialog"
        const val FORWARDED = "forwarded"
        const val SHARE_TEXT = "shareText"
        const val SHARE_IMAGE = "shareImage"
        const val PEER_ID = "peerId"
        const val TITLE = "title"
        const val AVATAR = "avatar"

        fun launch(context: Context?, chatOwner: ChatOwner) {
            launch(context, Dialog(
                peerId = chatOwner.getPeerId(),
                messageId = 0,
                title = chatOwner.getTitle(),
                photo = chatOwner.getAvatar(),
                text = "",
                timeStamp = 0,
                isOut = false,
                isRead = true,
                unreadCount = 0,
                isOnline = false,
                isMute = false,
                isPinned = false,
                alias = null
            ))
        }

        fun launch(context: Context?, userId: Int, title: String,
                   avatar: String? = null, forwarded: String = "") {
            launch(context, Dialog(
                peerId = userId,
                messageId = 0,
                title = title,
                photo = avatar,
                text = "",
                timeStamp = 0,
                isOut = false,
                isRead = true,
                unreadCount = 0,
                isOnline = false,
                isMute = false,
                isPinned = false,
                alias = null
            ), forwarded)
        }

        fun launch(context: Context?, dialog: Dialog,
                   forwarded: String? = null, shareText: String? = null,
                   shareImages: List<String> = emptyList(), targetMessageId: Long = 0L) {
            context ?: return

            context.startActivity(Intent(context, ChatActivity::class.java).apply {
                if (!forwarded.isNullOrEmpty()) {
                    putExtra(FORWARDED, forwarded)
                }
                if (!shareText.isNullOrEmpty()) {
                    putExtra(SHARE_TEXT, shareText)
                }
                if (shareImages.isNotEmpty()) {
                    putStringArrayListExtra(SHARE_IMAGE, ArrayList(shareImages))
                }
                putExtra(DIALOG, dialog)
                if (targetMessageId > 0L) putExtra(TARGET_MESSAGE_ID, targetMessageId)
                flags = flags or Intent.FLAG_ACTIVITY_CLEAR_TOP
            })
        }

        fun openAtMessage(context: Context?, peerId: Int, messageId: Long) {
            if (messageId <= 0L) return
            if (messageId > Int.MAX_VALUE) {
                FragmentPlacementActivity.launch(context, LargeIdMessageContextFragment::class.java,
                    LargeIdMessageContextFragment.createArgs(peerId.toLong(), messageId))
                return
            }
            val dialog = Dialog(peerId, 0, "id$peerId", null, "", 0, false, true, 0, false, false, false, null)
            launch(context, dialog, targetMessageId = messageId)
        }

        fun launch(context: Context?, user: User) {
            launch(context, Dialog(
                peerId = user.id,
                messageId = 0,
                title = user.fullName,
                photo = user.photo100,
                text = "",
                timeStamp = 0,
                isOut = false,
                isRead = true,
                unreadCount = 0,
                isOnline = false,
                isMute = false,
                isPinned = false,
                alias = null
            ))
        }
    }
}