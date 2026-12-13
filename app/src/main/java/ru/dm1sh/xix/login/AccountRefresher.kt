package ru.dm1sh.xix.login

import io.reactivex.schedulers.Schedulers
import ru.dm1sh.xix.App
import ru.dm1sh.xix.core.accounts.AccountsUseCase
import ru.dm1sh.xix.core.accounts.model.Account
import ru.dm1sh.xix.data.accounts.DbAccountsDataSource
import ru.dm1sh.xix.data.db.AppDb
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.utils.isOnline
import ru.dm1sh.xix.utils.subscribeSmart
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * keeps the current account up to date without holding the launch:
 * the app is started right away and the profile is refreshed in background.
 * an invalid token is handled the same way as for any other request
 */
class AccountRefresher {

    @Inject
    lateinit var api: ApiService

    @Inject
    lateinit var appDb: AppDb

    private val accountsUseCase by lazy {
        AccountsUseCase(DbAccountsDataSource(appDb.accountsDao()))
    }

    /**
     * marks the account of the session as the running one.
     * should be called from background
     */
    private fun activateFromSession(token: String) {
        val userId = SessionProvider.userId
        val name = SessionProvider.fullName
        if (userId == 0 || name.isNullOrBlank()) return

        accountsUseCase.updateAccount(Account(
                userId = userId,
                token = token,
                name = name,
                photo = SessionProvider.photo,
                isActive = true
        ))
    }

    private fun refreshFromNetwork(token: String) {
        api.checkUser(SessionProvider.userId.toString(), token)
                .subscribeSmart({ response ->
                    val user = response.getOrNull(0)
                    // the account might have been switched while the request was running
                    if (user != null && SessionProvider.token == token) {
                        saveAsync(user, token)
                    }
                }, { error ->
                    L.tag(TAG).warn().log("refresh account error: $error")
                })
    }

    private fun saveAsync(user: User, token: String) {
        SessionProvider.userId = user.id
        SessionProvider.fullName = user.fullName
        SessionProvider.photo = user.photoMax
        val account = Account(
                userId = user.id,
                token = token,
                name = user.fullName,
                photo = user.photoMax,
                isActive = true
        )
        Schedulers.io().scheduleDirect {
            try {
                accountsUseCase.updateAccount(account)
                L.tag(TAG).log("account updated")
            } catch (e: Exception) {
                L.tag(TAG).throwable(e).log("updating account error")
            }
        }
    }

    companion object {

        private const val TAG = "login"

        /**
         * let the first screen load its data first
         */
        private const val REFRESH_DELAY_MS = 3000L

        fun refreshAsync() {
            Schedulers.io().scheduleDirect {
                try {
                    val token = SessionProvider.token?.takeIf { it.isNotBlank() }
                    val component = App.appComponent
                    if (token != null && component != null) {
                        val refresher = AccountRefresher()
                        component.inject(refresher)
                        refresher.activateFromSession(token)
                        if (isOnline()) {
                            Schedulers.io().scheduleDirect({
                                refresher.refreshFromNetwork(token)
                            }, REFRESH_DELAY_MS, TimeUnit.MILLISECONDS)
                        }
                    }
                } catch (e: Exception) {
                    L.tag(TAG).throwable(e).log("refresh account error")
                }
            }
        }
    }
}
