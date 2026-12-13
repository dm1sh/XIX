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

package ru.dm1sh.xix.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import ru.dm1sh.xix.R
import ru.dm1sh.xix.databinding.ActivityExceptionBinding
import ru.dm1sh.xix.utils.dispatchSystemBackToOnBackPressed
import ru.dm1sh.xix.utils.restartApp

class ExceptionActivity : AppCompatActivity() {

    companion object {
        const val ERROR = "error"
    }

    private val binding by lazy { ActivityExceptionBinding.inflate(layoutInflater) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dispatchSystemBackToOnBackPressed()
        setContentView(binding.root)
        binding.tvStack.text = intent.getStringExtra(ERROR).orEmpty()
        binding.btnRestart.setOnClickListener { onBackPressed() }
        window.statusBarColor = ContextCompat.getColor(this, R.color.background)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.background)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        restartApp(this)
    }
}
