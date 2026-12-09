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

package ru.dm1sh.xix.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.model.WrappedLiveData
import ru.dm1sh.xix.model.WrappedMutableLiveData
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.network.response.BaseResponse
import ru.dm1sh.xix.network.response.ListResponse
import ru.dm1sh.xix.utils.subscribeSmart
import io.reactivex.disposables.Disposable
import io.reactivex.Flowable
import io.reactivex.functions.Function3
import javax.inject.Inject

class SearchViewModel(private val api: ApiService) : ViewModel() {

    private var request: Disposable? = null
    private var currentQuery = ""

    fun onQueryChanged(query: String) {
        currentQuery = query
        request?.dispose()
    }

    override fun onCleared() {
        request?.dispose()
        super.onCleared()
    }

    private val resultLiveData = WrappedMutableLiveData<ArrayList<SearchResult>>()

    fun getResult() = resultLiveData as WrappedLiveData<ArrayList<SearchResult>>

    fun search(q: String) {
        if (q != currentQuery) return
        request?.dispose()
        if (q.isEmpty()) {
            if (Prefs.suggestPeople && Prefs.automaticNetwork) {
                request = api.searchUsers(q, User.FIELDS, COUNT, 0)
                        .subscribeSmart({ response ->
                            if (q == currentQuery) resultLiveData.value = Wrapper(ArrayList(response.items.map { it.toResult() }))
                        }, { error ->
                            if (q == currentQuery) resultLiveData.value = Wrapper(error = error)
                        })
            } else {
                resultLiveData.value = Wrapper(arrayListOf())
            }
        } else {
            request = Flowable.zip(
                    api.searchFriends(q, User.FIELDS, COUNT, 0),
                    api.searchUsers(q, User.FIELDS, COUNT, 0),
                    api.searchConversations(q, COUNT),
                    ResponseCombinerFunction()
            )
                    .subscribeSmart({ response ->
                        if (q == currentQuery) resultLiveData.value = Wrapper(ArrayList(response.distinctBy { it.peerId }))
                    }, { error ->
                        if (q == currentQuery) resultLiveData.value = Wrapper(error = error)
                    })
        }
    }

    companion object {

        const val COUNT = 50
    }

    private inner class ResponseCombinerFunction :
            Function3<BaseResponse<ListResponse<SearchUser>>,
                    BaseResponse<ListResponse<SearchUser>>,
                    BaseResponse<SearchConversations>,
                    BaseResponse<ArrayList<SearchResult>>> {

        override fun apply(
                friends: BaseResponse<ListResponse<SearchUser>>,
                users: BaseResponse<ListResponse<SearchUser>>,
                conversations: BaseResponse<SearchConversations>
        ): BaseResponse<ArrayList<SearchResult>> {
            val dialogs = arrayListOf<SearchResult>()
            friends.response?.items?.forEach { dialogs.add(it.toResult()) }
            conversations.response?.toResults()?.let(dialogs::addAll)
            users.response?.items?.forEach { dialogs.add(it.toResult()) }

            return BaseResponse(dialogs)
        }
    }

    class Factory @Inject constructor(private val api: ApiService) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == SearchViewModel::class.java) {
                return SearchViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel $modelClass")
        }
    }
}