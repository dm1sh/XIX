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

package ru.dm1sh.xix.background.longpoll.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ru.dm1sh.xix.background.longpoll.core.LongPollCore
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.utils.startNotificationService

/**
 * Created by msnthrp on 14/01/18.
 */

class RestarterBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action
        if ((action == RESTART_ACTION || action == Intent.ACTION_BOOT_COMPLETED)
                && context != null
                && !LongPollCore.isProbablyRunning()) {
            L.tag(TAG).log("starting service")
            startNotificationService(context)
        }
    }

    companion object {
        private const val TAG = "restarter"
        const val RESTART_ACTION = "restartAction"
    }
}