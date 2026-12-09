/*
 * xviii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 * Copyright (C) 2026  RedFox3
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

package ru.dm1sh.xix.journal.online

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.dm1sh.xix.R
import ru.dm1sh.xix.databinding.ItemOfflineEventBinding
import ru.dm1sh.xix.databinding.ItemOnlineEventBinding
import ru.dm1sh.xix.journal.online.model.OnlineEvent
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.getTime
import ru.dm1sh.xix.uikit.base.adapters.BaseAdapter
import ru.dm1sh.xix.uikit.extensions.setVisible

class OnlineEventAdapter(context: Context) : BaseAdapter<OnlineEvent, OnlineEventAdapter.OnlineEventViewHolder>(context) {

    override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
    ) = OnlineEventViewHolder(inflater.inflate(
            when (viewType) {
                TYPE_OFFLINE -> R.layout.item_offline_event
                else -> R.layout.item_online_event
            }, parent, false))

    override fun onBindViewHolder(holder: OnlineEventViewHolder, position: Int) {
        val current = items[position]
        val prev = items.getOrNull(position - 1)
        when {
            current.isOnline -> holder.bindOnline(current, prev)
            else -> holder.bindOffline(current)
        }
    }

    override fun getItemViewType(position: Int): Int = when {
        items[position].isOnline -> TYPE_ONLINE
        else -> TYPE_OFFLINE
    }

    companion object {
        private const val TYPE_ONLINE = 1312
        private const val TYPE_OFFLINE = 1313
    }

    inner class OnlineEventViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        fun bindOnline(event: OnlineEvent, prevEvent: OnlineEvent?) {
            val binding = ItemOnlineEventBinding.bind(itemView)
            with(binding) {
                val time = getTime(event.time, withSeconds = Prefs.showSeconds)
                val deviceName = ru.dm1sh.xix.background.longpoll.models.events
                        .OnlineEvent.getDeviceName(root.context.resources, event.deviceCode)
                        .takeIf(String::isNotBlank)
                        ?.takeIf { event.isOnline }
                        ?.let { "\n$it" }
                        ?: ""
                tvTime.text = "$time$deviceName"

                vPastLine.paint(Munch.color.color)
                ivDot.paint(Munch.color.color)
                vFutureLine.paint(Munch.color.color)

                vPastLine.setVisible(!event.isOnline || event.isOnline && prevEvent?.isOnline == true)
                vFutureLine.setVisible(event.isOnline)
            }
        }

        fun bindOffline(event: OnlineEvent) {
            val binding = ItemOfflineEventBinding.bind(itemView)
            with(binding) {
                val time = getTime(event.lastSeen, withSeconds = Prefs.showSeconds)
                val timeOffline = getTime(event.time, withSeconds = Prefs.showSeconds)
                tvTimeLastAction.text = time
                tvTimeOffline.text = timeOffline

                vPastLineLastAction.paint(Munch.color.color)
                ivDotLastAction.paint(Munch.color.color)

                vPastLineOffline.paint(Munch.color.color50)
                ivDotOffline.paint(Munch.color.color50)
                vFutureLineLastAction.paint(Munch.color.color50)
            }
        }
    }
}
