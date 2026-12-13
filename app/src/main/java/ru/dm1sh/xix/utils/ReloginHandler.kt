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

import android.annotation.SuppressLint
import android.os.Handler
import ru.dm1sh.xix.App
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.core.accounts.AccountsUseCase
import ru.dm1sh.xix.data.accounts.DbAccountsDataSource
import ru.dm1sh.xix.data.db.AppDb
import javax.inject.Inject

class ReloginHandler {

    private var handled = false

    @Inject
    lateinit var appDb: AppDb

    @Inject
    lateinit var listsCache: ListsCache

    @SuppressLint("CheckResult")
    fun onAuthFailed() {
        if (handled) return

        handled = true
        App.appComponent?.inject(this)
        val accountsUseCase = AccountsUseCase(DbAccountsDataSource(appDb.accountsDao()))
        L.tag(TAG).log("delete account")
        AsyncUtils.onIoThread({
            // nothing of it can be read after the session is cleared
            listsCache.clear()
            accountsUseCase.deleteCurrentAccount()
        }, ::onError, ::onSuccess)
    }

    private fun onError(throwable: Throwable) {
        L.tag(TAG).throwable(throwable)
        restart()
    }

    private fun onSuccess(stub: Unit) {
        L.tag(TAG).log("account deleted")
        restart()
    }

    private fun restart() {
        SessionProvider.clearAll()
        Handler().postDelayed({ restartApp(App.context) }, 400L)
    }

    companion object {
        private const val TAG = "relogin"
    }

}