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

package ru.dm1sh.xix.pin.fake.alarm

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.dm1sh.xix.base.BaseActivity
import ru.dm1sh.xix.databinding.ActivityAlarmsBinding
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.main.MainActivity
import ru.dm1sh.xix.utils.AppBarLifter
import ru.dm1sh.xix.utils.goHome
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding

class AlarmActivity : BaseActivity() {

    private val alarms = createDefaultAlarms()

    private val adapter by lazy {
        AlarmAdapter(this) {
            MainActivity.launch(this)
            finish()
        }
    }

    private val binding by lazy { ActivityAlarmsBinding.inflate(layoutInflater) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.apply {
            rvAlarms.layoutManager = LinearLayoutManager(this@AlarmActivity)
            rvAlarms.adapter = adapter
            rvAlarms.addOnScrollListener(AppBarLifter(xviiToolbar))
            adapter.update(createDefaultAlarms())
            rvAlarms.addOnScrollListener(FabVisibilityWatcher())

            fabAdd.setOnClickListener {
                TimePickerDialog(this@AlarmActivity, { _, hour, minute ->
                    alarms.add(Alarm(hour * 60 + minute, true))
                    alarms.sortBy { it.time }
                    adapter.update(alarms)
                }, 9, 17, true).show()
            }

            rvAlarms.applyBottomInsetPadding()
            fabAdd.applyBottomInsetMargin()
        }
    }

    override fun onBackPressed() {
        try {
            goHome(this)
        } catch (e: Exception) {
            L.tag("alarm")
                    .throwable(e)
                    .log("unable to go home")
        }
    }

    override fun shouldRunService(): Boolean = false

    private fun createDefaultAlarms() = arrayListOf(
            Alarm(450, false, enabled = false),
            Alarm(480, true, enabled = false),
            Alarm(490, true, enabled = false),
            Alarm(500, false, enabled = true),
            Alarm(510, false, enabled = true),
            Alarm(525, true, enabled = true),
            Alarm(540, false, enabled = true),
            Alarm(600, false, enabled = false),
            Alarm(660, false, enabled = false),
            Alarm(800, true, enabled = false)
    )

    companion object {

        fun launch(context: Context?) {
            context?.startActivity(Intent(context, AlarmActivity::class.java))
        }
    }

    private inner class FabVisibilityWatcher : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            super.onScrolled(recyclerView, dx, dy)
            if (dy < 0) {
                binding.fabAdd.show()
            } else {
                binding.fabAdd.hide()
            }
        }
    }
}