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

package ru.dm1sh.xix.journal

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import ru.dm1sh.xix.App
import ru.dm1sh.xix.base.BaseViewModel
import ru.dm1sh.xix.journal.message.model.MessageEvent
import ru.dm1sh.xix.journal.message.model.MessageInfo
import ru.dm1sh.xix.journal.online.model.OnlineEvent
import ru.dm1sh.xix.journal.online.model.OnlineInfo
import ru.dm1sh.xix.utils.DefaultPeerResolver
import ru.dm1sh.xix.core.journal.JournalUseCase
import ru.dm1sh.xix.core.journal.model.JournalEvent
import ru.dm1sh.xix.core.journal.model.JournalEventWithPeer
import ru.dm1sh.xix.core.journal.model.JournalFilter
import ru.dm1sh.xix.data.db.AppDb
import ru.dm1sh.xix.data.journal.DbJournalDataSource
import javax.inject.Inject

class JournalViewModel : BaseViewModel() {

    @Inject
    lateinit var appDb: AppDb

    private val journalDataSource by lazy {
        App.appComponent?.inject(this)
        DbJournalDataSource(appDb.journalDao())
    }

    private val journalUseCase by lazy {
        JournalUseCase(journalDataSource, DefaultPeerResolver())
    }

    private val eventsLiveData = MutableLiveData<List<JournalEventWithPeer>>()
    private val onlineEventsLiveData = MutableLiveData<OnlineInfo>()
    private val messageEventsLiveData = MutableLiveData<MessageInfo>()

    val events: LiveData<List<JournalEventWithPeer>>
        get() = eventsLiveData

    val onlineEvents: LiveData<OnlineInfo>
        get() = onlineEventsLiveData

    val messageEvents: LiveData<MessageInfo>
        get() = messageEventsLiveData

    fun loadEvents(filter: JournalFilter = JournalFilter.ALL) {
        val task = { journalUseCase.getEvents(filter) }
        onIoThread(task) { events ->
            eventsLiveData.value = events
        }
    }

    fun loadOnlineEvents(event: JournalEventWithPeer) {
        val statusEvent = event.journalEvent as? JournalEvent.StatusJE ?: return

        onIoThread({ journalUseCase.getOnlineEvents(statusEvent.peerId) }) { events ->
            onlineEventsLiveData.value = OnlineInfo(
                    userId = statusEvent.peerId,
                    userName = event.peerName,
                    events = events.map(OnlineEvent::fromJournalEvent)
            )
        }
    }

    fun loadMessageEvents(event: JournalEventWithPeer) {
        val messageEvent = event.journalEvent as? JournalEvent.MessageJE ?: return

        onIoThread({ journalUseCase.getMessageEventsWithDiffs(messageEvent.messageId) }) { events ->
            messageEventsLiveData.value = MessageInfo(
                    messageId = messageEvent.messageId,
                    peerId = messageEvent.peerId,
                    peerName = event.peerName,
                    events = events.map(MessageEvent::fromJournalEvent),
                    fromName = event.fromName
            )
        }
    }

}