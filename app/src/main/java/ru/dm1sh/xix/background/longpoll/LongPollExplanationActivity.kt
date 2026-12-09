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

package ru.dm1sh.xix.background.longpoll

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseActivity
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.ActivityExplanationBinding
import ru.dm1sh.xix.utils.NotificationChannels
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.applyTopInsetPadding

class LongPollExplanationActivity : BaseActivity() {

    private val binding by lazy { ActivityExplanationBinding.inflate(layoutInflater) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        binding.apply {
            btnOpen.setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        putExtra(
                            Settings.EXTRA_CHANNEL_ID,
                            NotificationChannels.backgroundService.id
                        )
                    })
                }
            }
            btnSupport.setOnClickListener {
                ChatActivity.launch(this@LongPollExplanationActivity, -App.GROUP, getString(R.string.app_name))
            }

            tvTitle.applyTopInsetPadding()
            svContent.applyBottomInsetPadding()
        }
    }

    override fun getStatusBarColor() = ContextCompat.getColor(this, R.color.status_bar)
}