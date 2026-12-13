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

package ru.dm1sh.xix.utils

import android.annotation.TargetApi
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import androidx.annotation.StringRes
import ru.dm1sh.xix.R
import ru.dm1sh.xix.managers.Prefs

@TargetApi(26)
object NotificationChannels {

    private val RING_URI = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    private val VIBRATE_PATTERN = longArrayOf(0L, 200L)

    val privateMessages = Channel(
            id = "xix.private_messages",
            name = R.string.channel_private_messages,
            description = 0,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            sound = Prefs.sound,
            vibrate = Prefs.vibrate,
            isNewMessages = true
    )

    val otherMessages = Channel(
            id = "xix.other_messages",
            name = R.string.channel_other_messages,
            description = 0,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            sound = Prefs.soundChats,
            vibrate = Prefs.vibrateChats,
            isNewMessages = true
    )

    val backgroundService = Channel(
            id = "xix.background_service",
            name = R.string.channel_background_service,
            description = 0,
            importance = NotificationManager.IMPORTANCE_LOW,
            sound = false,
            vibrate = false
    )

    val musicPlayer = Channel(
            id = "xix.player",
            name = R.string.channel_player,
            description = 0,
            importance = NotificationManager.IMPORTANCE_LOW,
            sound = false,
            vibrate = false
    )

    val messageDestructor = Channel(
            id = "xix.self_destructing_messages",
            name = R.string.channel_message_destructor,
            description = 0,
            importance = NotificationManager.IMPORTANCE_LOW,
            sound = false,
            vibrate = false
    )

    val scheduledMessages = Channel(
            id = "xix.postponed_messages",
            name = R.string.channel_scheduled_messages,
            description = 0,
            importance = NotificationManager.IMPORTANCE_LOW,
            sound = false,
            vibrate = false
    )

    val downloads = Channel(
            id = "xix.downloads",
            name = R.string.channel_downloads,
            description = 0,
            importance = NotificationManager.IMPORTANCE_LOW,
            sound = false,
            vibrate = false
    )

    val keyExchanges = Channel(
            id = "xix.key_exchanges",
            name = R.string.channel_key_exchanges,
            description = 0,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            sound = false,
            vibrate = true
    )

    val mentions = Channel(
            id = "xix.mentions",
            name = R.string.channel_mentions,
            description = 0,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            sound = false,
            vibrate = true,
            isNewMessages = true
    )

    private val newMessages = Group(
            id = "xix.group.new_messages",
            name = R.string.channel_new_messages
    )

    private val other = Group(
            id = "xix.group.other",
            name = R.string.channel_other
    )

    private val channels = listOf(
            privateMessages,
            otherMessages,
            mentions,

            backgroundService,
            musicPlayer,
            messageDestructor,
            scheduledMessages,
            downloads,
            keyExchanges
    )

    private val groups = listOf(newMessages, other)

    private val oldNotificationChannels = listOf(
            "xix.messages",
            "xix.notifications",
            "xix.service",
            "xix.message_destructor",
            "xix.scheduled_messages",
            "xix.music"
    )

    fun initChannels(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

        oldNotificationChannels.forEach { channelId ->
            notificationManager.deleteNotificationChannel(channelId)
        }

        groups.forEach { group ->
            val name = context.getString(group.name)
            NotificationChannelGroup(group.id, name).apply {
                notificationManager.createNotificationChannelGroup(this)
            }
        }

        channels.forEach { channel ->
            val name = context.getString(channel.name)
            NotificationChannel(channel.id, name, channel.importance).apply {
                vibrationPattern = when {
                    channel.vibrate -> VIBRATE_PATTERN
                    else -> null
                }
                enableVibration(channel.vibrate)
                setSound(when {
                    channel.sound -> RING_URI
                    else -> null
                }, null)
                group = when {
                    channel.isNewMessages -> newMessages.id
                    else -> other.id
                }
                notificationManager.createNotificationChannel(this)
            }
        }
    }

    data class Group(
            val id: String,

            @StringRes
            val name: Int
    )

    data class Channel(
            val id: String,

            @StringRes
            val name: Int,

            @StringRes
            val description: Int,

            val importance: Int,

            val sound: Boolean,

            val vibrate: Boolean,

            val isNewMessages: Boolean = false
    )
}