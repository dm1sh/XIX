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

package ru.dm1sh.xix.friends.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.dm1sh.xix.background.longpoll.models.events.NewMessageEvent
import ru.dm1sh.xix.background.longpoll.models.events.OfflineEvent
import ru.dm1sh.xix.background.longpoll.models.events.OnlineEvent
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.model.WrappedLiveData
import ru.dm1sh.xix.model.WrappedMutableLiveData
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.utils.AsyncUtils
import ru.dm1sh.xix.utils.EventBus
import ru.dm1sh.xix.utils.ListsCache
import ru.dm1sh.xix.utils.matchesUserId
import ru.dm1sh.xix.utils.subscribeSmart
import javax.inject.Inject

class FriendsViewModel(
        private val api: ApiService,
        private val listsCache: ListsCache
) : ViewModel() {

    private val userId = SessionProvider.userId

    /**
     * true while the first page of friends is being loaded from network
     */
    var isRefreshing = false
        private set

    init {
        EventBus.subscribeLongPollEventReceived { event ->
            when (event) {
                is OnlineEvent -> changeStatus(true, event.userId, event.timeStamp, event.deviceCode)
                is OfflineEvent -> changeStatus(false, event.userId, event.timeStamp)
                is NewMessageEvent -> {
                    if (!event.isOut() && event.peerId.matchesUserId()) {
                        changeStatus(true, event.peerId, event.timeStamp)
                    }
                }
            }
        }
    }

    private val friendsLiveData = WrappedMutableLiveData<ArrayList<User>>()

    fun getFriends() = friendsLiveData as WrappedLiveData<ArrayList<User>>

    /**
     * the stored friends are shown at once, the loaded ones replace them when the request is done
     */
    fun loadFriends(offset: Int = 0) {
        if (offset > 0 && isRefreshing) return

        if (offset == 0) {
            isRefreshing = true
            loadCachedFriends()
        }
        api.getFriends(COUNT, offset)
                .map { resp ->
                    val friends = resp.response?.items
                    if (offset == 0 && friends != null) {
                        listsCache.write(userId, ListsCache.FRIENDS, friends)
                    }
                    resp
                }
                .subscribeSmart({ friends ->
                    if (offset == 0) isRefreshing = false
                    val existing = if (offset == 0) {
                        arrayListOf()
                    } else {
                        friendsLiveData.value?.data ?: arrayListOf()
                    }
                    existing.addAll(friends.items)
                    friendsLiveData.value = Wrapper(existing)
                }, { error ->
                    val shownFriends = friendsLiveData.value?.data
                    if (offset == 0) isRefreshing = false
                    friendsLiveData.value = Wrapper(error = error)
                    if (offset == 0 && shownFriends != null) {
                        // the error must not make the shown friends lost
                        friendsLiveData.value = Wrapper(shownFriends)
                    }
                })
    }

    /**
     * shows the friends stored by the previous loading if nothing is shown yet
     */
    fun loadCachedFriends() {
        if (friendsLiveData.value?.data != null) return

        AsyncUtils.onIoThreadNullable({
            listsCache.read(userId, ListsCache.FRIENDS, User::class.java)
        }) { friends ->
            // the actual friends might be already loaded
            if (!friends.isNullOrEmpty() && friendsLiveData.value?.data == null) {
                friendsLiveData.value = Wrapper(friends)
            }
        }
    }

    private fun changeStatus(isOnline: Boolean, userId: Int, timeStamp: Int, deviceCode: Int = 0) {
        val user = friendsLiveData.value?.data?.find { it.id == userId } ?: return
        user.isOnline = isOnline
        user.lastSeen?.time = timeStamp
        if (deviceCode != 0) {
            user.lastSeen?.platform = deviceCode
        }

        friendsLiveData.value = Wrapper(friendsLiveData.value?.data)
    }

    companion object {
        const val COUNT = 50
    }

    class Factory @Inject constructor(
            private val api: ApiService,
            private val listsCache: ListsCache
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>) = FriendsViewModel(api, listsCache) as T
    }
}