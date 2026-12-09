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

package ru.dm1sh.xix.chatowner

import android.content.Context
import android.os.Bundle
import ru.dm1sh.xix.base.FragmentPlacementActivity
import ru.dm1sh.xix.chatowner.fragments.BaseChatOwnerFragment
import ru.dm1sh.xix.chatowner.fragments.ConversationChatOwnerFragment
import ru.dm1sh.xix.chatowner.fragments.GroupChatOwnerFragment
import ru.dm1sh.xix.chatowner.fragments.UserChatOwnerFragment
import ru.dm1sh.xix.utils.matchesChatId
import ru.dm1sh.xix.utils.matchesGroupId


object ChatOwnerFactory {

    fun launch(context: Context?, peerId: Int) {
        val args = Bundle().apply {
            putInt(BaseChatOwnerFragment.ARG_PEER_ID, peerId)
        }
        val fragmentClass = when {
            peerId.matchesChatId() -> ConversationChatOwnerFragment::class.java
            peerId.matchesGroupId() -> GroupChatOwnerFragment::class.java
            else -> UserChatOwnerFragment::class.java
        }
        FragmentPlacementActivity.launch(context, fragmentClass, args)
    }
}