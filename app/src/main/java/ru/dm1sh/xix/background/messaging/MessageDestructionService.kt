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

package ru.dm1sh.xix.background.messaging

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.background.longpoll.models.events.InstallFlagsEvent
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.network.response.getDeletedIds
import ru.dm1sh.xix.utils.EventBus
import ru.dm1sh.xix.utils.NotificationChannels
import ru.dm1sh.xix.utils.applySchedulers
import io.reactivex.Observable
import io.reactivex.disposables.Disposable
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class MessageDestructionService : Service() {

    @Inject
    lateinit var api: ApiService

    private var timerDisposable: Disposable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        App.appComponent?.inject(this)
        val timeToLive = intent?.extras?.getInt(ARG_TIME_TO_LIVE) ?: 0
        val messageId = intent?.extras?.getInt(ARG_MESSAGE_ID) ?: 0
        val peerId = intent?.extras?.getInt(ARG_PEER_ID) ?: 0

        timerDisposable = Observable.interval(1L, TimeUnit.SECONDS)
                .map { timeToLive - it }
                .map { it.toInt() }
                .subscribe { remain ->
                    updateNotification(messageId, remain.coerceAtLeast(0))
                    if (remain <= 0 && Prefs.automaticNetwork) {
                        doDestruction(peerId, messageId)
                    }
                }
        l("timer started for $timeToLive seconds")

        updateNotification(messageId, timeToLive)

        return START_STICKY
    }

    override fun onDestroy() {
        timerDisposable?.dispose()
        stopForeground(true)
        l("service destroyed!")
        super.onDestroy()
    }

    @SuppressLint("CheckResult")
    private fun doDestruction(peerId: Int, messageId: Int) {
        timerDisposable?.dispose()
        api.deleteMessages("$messageId", 1)
                .compose(applySchedulers())
                .subscribe { response ->
                    l("message $messageId has been deleted")
                    // the chat and dialogs must know it even if long poll is not running
                    if (response.response?.getDeletedIds(listOf(messageId)).orEmpty().isNotEmpty()) {
                        EventBus.publishLongPollEventReceived(
                                InstallFlagsEvent(messageId, InstallFlagsEvent.FLAG_DELETED, peerId))
                    }
                    stopSelf()
                }
    }

    private fun updateNotification(messageId: Int, remain: Int) {
        val title = if (remain == 0) {
            getString(R.string.destructor_process_title)
        } else {
            getString(R.string.destructor_title, remain)
        }
        val notification = NotificationCompat.Builder(this, NotificationChannels.messageDestructor.id)
                .setContentTitle(title)
                .setContentText(getString(R.string.destructor_hint))
                .setSmallIcon(R.drawable.ic_clock)
                .build()
        startForeground(messageId.hashCode(), notification)
    }

    private fun l(s: String) {
        L.tag(TAG).log(s)
    }

    companion object {

        private const val TAG = "message destructor"

        const val ARG_MESSAGE_ID = "messageId"
        const val ARG_PEER_ID = "peerId"
        const val ARG_TIME_TO_LIVE = "timeToLive"

        fun start(context: Context?, peerId: Int, messageId: Int, timeToLive: Int) {
            context?.startService(Intent(context, MessageDestructionService::class.java).apply {
                putExtra(ARG_PEER_ID, peerId)
                putExtra(ARG_MESSAGE_ID, messageId)
                putExtra(ARG_TIME_TO_LIVE, timeToLive)
            })
        }
    }
}