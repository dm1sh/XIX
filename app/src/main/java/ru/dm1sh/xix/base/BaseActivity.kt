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

package ru.dm1sh.xix.base

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import android.view.View
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import ru.dm1sh.xix.R
import ru.dm1sh.xix.background.longpoll.core.LongPollCore
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.utils.ExceptionHandler
import ru.dm1sh.xix.utils.dispatchSystemBackToOnBackPressed
import ru.dm1sh.xix.utils.getTime
import ru.dm1sh.xix.utils.isAndroid10OrHigher
import ru.dm1sh.xix.utils.startNotificationService
import ru.dm1sh.xix.uikit.utils.DisplayUtils
import io.github.inflationx.viewpump.ViewPumpContextWrapper

/**
 * all its children will support theme applying
 */
abstract class BaseActivity : AppCompatActivity() {

    private val almostTransparent by lazy {
        ContextCompat.getColor(this, ru.dm1sh.xix.uikit.R.color.almost_transparent)
    }
    private val navBarColor by lazy {
        ContextCompat.getColor(this, R.color.navigation_bar)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dispatchSystemBackToOnBackPressed()
        Thread.setDefaultUncaughtExceptionHandler(ExceptionHandler(this))
        DisplayUtils.initIfNot(this)

        window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        if (Prefs.isLightTheme && shouldUpdateStatusBarTheme()) {
            window.decorView.systemUiVisibility =
                    window.decorView.systemUiVisibility or
                            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Prefs.isLightTheme && shouldUpdateNavBarTheme()) {
            window.decorView.systemUiVisibility =
                    window.decorView.systemUiVisibility or
                            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ViewPumpContextWrapper.wrap(newBase))
    }

    override fun setContentView(@LayoutRes layoutResID: Int) {
        updateConfig()
        super.setContentView(layoutResID)
    }

    override fun onNewIntent(intent: Intent?) {
        updateConfig()
        super.onNewIntent(intent)
    }

    override fun onResume() {
        updateConfig()
        super.onResume()
        runServiceIfDown()
        window.statusBarColor = getStatusBarColor()
        window.navigationBarColor = if (isAndroid10OrHigher()) {
            almostTransparent
        } else {
            getNavigationBarColor()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        android.R.id.home -> {
            onBackPressed()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    protected open fun getThemeId() = R.style.AppTheme

    protected open fun getStatusBarColor() = Color.TRANSPARENT

    protected open fun getNavigationBarColor() = navBarColor

    protected open fun shouldRunService() = true

    protected open fun shouldUpdateStatusBarTheme() = true
    protected open fun shouldUpdateNavBarTheme() = true

    private fun updateConfig() {
        AppCompatDelegate.setDefaultNightMode(when {
            Prefs.isLightTheme -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_YES
        })
    }

    private fun runServiceIfDown() {
        if (shouldRunService() && !LongPollCore.isProbablyRunning()) {
            L.tag("longpoll")
                    .log("inactive since ${getTime(LongPollCore.lastRun, withSeconds = true)}")
            Handler(Looper.getMainLooper())
                    .postDelayed({ startNotificationService(this) }, 500L)
        }
    }

}