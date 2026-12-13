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

package ru.dm1sh.xix.main

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomnavigation.BottomNavigationView
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseActivity
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.ActivityMainBinding
import ru.dm1sh.xix.dialogs.fragments.DialogsForwardFragment
import ru.dm1sh.xix.dialogs.fragments.DialogsFragment
import ru.dm1sh.xix.features.FeaturesFragment
import ru.dm1sh.xix.friends.fragments.FriendsFragment
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.search.SearchHubFragment
import ru.dm1sh.xix.search.SearchFragment
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.ApiUtils
import ru.dm1sh.xix.utils.AsyncUtils
import ru.dm1sh.xix.utils.CacheFileUtils
import ru.dm1sh.xix.utils.DefaultPeerResolver
import ru.dm1sh.xix.utils.StatTool
import ru.dm1sh.xix.utils.deeplink.DeepLinkParser
import ru.dm1sh.xix.utils.goHome
import ru.dm1sh.xix.utils.launchActivity
import ru.dm1sh.xix.utils.startNotificationAlarm
import ru.dm1sh.xix.data.utils.FileUtils
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.isVisible
import ru.dm1sh.xix.uikit.extensions.setVisible
import javax.inject.Inject

class MainActivity : BaseActivity() {

    @Inject
    lateinit var apiUtils: ApiUtils

    private val bottomNavViewHeight by lazy {
        resources.getDimensionPixelSize(R.dimen.bottom_navigation_height)
    }
    private val deepLinkHandler by lazy { DeepLinkHandler() }

    private val binding by lazy { ActivityMainBinding.inflate(layoutInflater) }

    private val handler = Handler(Looper.getMainLooper())
    private val secondaryFragmentsInitializer = Runnable { initSecondaryFragments() }
    private var secondaryFragmentsAdded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        App.appComponent?.inject(this)
        initFragments(savedInstanceState != null)
        binding.apply {
            bottomNavView.setOnNavigationItemSelectedListener(BottomViewListener())
            bottomNavView.selectedItemId = R.id.menu_dialogs

            startNotificationAlarm(this@MainActivity)
            if (Prefs.automaticNetwork) apiUtils.trackVisitor()
            bottomNavView.paint(Munch.color.color)
            StatTool.get()?.incLaunch()

            ivSearch.setOnClickListener {
                if (bottomNavView.selectedItemId == R.id.menu_friends) startFragment<SearchFragment>()
                else startFragment<SearchHubFragment>()
            }
            ivSearch.paint(Munch.color.color)
            ivSearch.applyTopInsetMargin()

            ViewCompat.setOnApplyWindowInsetsListener(bottomNavView) { view, insets ->
                view.updatePadding(bottom = insets.systemWindowInsetBottom)
                view.layoutParams.apply {
                    height = bottomNavViewHeight + insets.systemWindowInsetBottom
                    view.layoutParams = this
                }
                insets
            }
        }
    }

    override fun onResume() {
        super.onResume()
        deepLinkHandler.handle()
        // TODO remove after 2-3 releases
        Thread {
            CacheFileUtils.deleteFilesCompat(this, listOf(Prefs.chatBack))
        }.start()
    }

    override fun onDestroy() {
        handler.removeCallbacks(secondaryFragmentsInitializer)
        super.onDestroy()
    }

    /**
     * dialogs are what user sees first, so the other tabs are created
     * a bit later to not slow the first frame down
     */
    private fun initFragments(isRestored: Boolean) {
        if (isRestored) {
            secondaryFragmentsAdded = true
            supportFragmentManager.beginTransaction()
                    .replace(R.id.flFriends, FriendsFragment.newInstance())
                    .replace(R.id.flDialogs, DialogsFragment.newInstance())
                    .replace(R.id.flFeatures, FeaturesFragment.newInstance())
                    .commit()
        } else {
            supportFragmentManager.beginTransaction()
                    .replace(R.id.flDialogs, DialogsFragment.newInstance())
                    .commit()
            handler.postDelayed(secondaryFragmentsInitializer, SECONDARY_FRAGMENTS_DELAY_MS)
        }
    }

    private fun initSecondaryFragments() {
        if (secondaryFragmentsAdded || isFinishing || isDestroyed) return

        secondaryFragmentsAdded = true
        handler.removeCallbacks(secondaryFragmentsInitializer)
        supportFragmentManager.beginTransaction()
                .replace(R.id.flFriends, FriendsFragment.newInstance())
                .replace(R.id.flFeatures, FeaturesFragment.newInstance())
                .commitAllowingStateLoss()
    }

    private fun showFragment(menuId: Int) = with(binding) {
        if (menuId != R.id.menu_dialogs) {
            initSecondaryFragments()
        }
        flFriends.setVisible(menuId == R.id.menu_friends)
        flDialogs.setVisible(menuId == R.id.menu_dialogs)
        flFeatures.setVisible(menuId == R.id.menu_features)
        ivSearch.setVisible(menuId != R.id.menu_features)
    }

    override fun getStatusBarColor() = ContextCompat.getColor(this, R.color.status_bar)

    override fun getNavigationBarColor() = Color.TRANSPARENT

    override fun getThemeId() = R.style.AppTheme_Main

    override fun onBackPressed() {
        if (binding.flDialogs.isVisible()) {
            try {
                goHome(this)
            } catch (e: Exception) {
                L.def().throwable(e).log("unable to go home")
                super.onBackPressed()
            }
        } else {
            binding.bottomNavView.selectedItemId = R.id.menu_dialogs
        }
    }

    companion object {

        private const val SECONDARY_FRAGMENTS_DELAY_MS = 400L

        fun launch(context: Context?) {
            launchActivity(context, MainActivity::class.java)
        }
    }

    private inner class BottomViewListener : BottomNavigationView.OnNavigationItemSelectedListener {
        override fun onNavigationItemSelected(item: MenuItem): Boolean {
            showFragment(item.itemId)
            return true
        }

    }

    private inner class DeepLinkHandler {

        private val parser by lazy { DeepLinkParser() }

        fun handle() {
            when (val result = parser.parse(intent)) {
                is DeepLinkParser.Result.ChatOwner -> {
                    ChatOwnerFactory.launch(this@MainActivity, result.peerId)
                }
                is DeepLinkParser.Result.Chat -> {
                    openChatByPeer(result.peerId)
                }
                is DeepLinkParser.Result.Share -> {
                    copyFilesAsync(result.shareMediaUris) { sharedMediaPaths ->
                        val args = DialogsForwardFragment.createArgs(
                                shareText = result.shareText,
                                shareImage = sharedMediaPaths
                        )
                        startFragment<DialogsForwardFragment>(args)
                    }
                }
                DeepLinkParser.Result.Unknown -> Unit
            }
        }

        private fun openChatByPeer(peerId: Int) {
            val resolveCallable = {
                DefaultPeerResolver().resolvePeers(listOf(peerId))[peerId]
            }
            AsyncUtils.onIoThreadNullable(resolveCallable) { resolvedPeer ->
                resolvedPeer?.also {
                    ChatActivity.launch(this@MainActivity, it.peerId, it.peerName, it.peerPhoto)
                }
            }
        }

        private fun copyFilesAsync(uris: List<Uri>, onCopied: (List<String>) -> Unit) {
            if (uris.isEmpty()) {
                onCopied(emptyList())
                return
            }

            val copyCallable = {
                val filePaths = mutableListOf<String>()
                uris.forEach { uri ->
                    val tempFile = FileUtils.writeToTempFileFromContentUri(this@MainActivity, uri)
                    when {
                        tempFile != null -> tempFile.absolutePath
                        else -> uri.path
                    }?.let(filePaths::add)
                }
                L.tag("share").log(filePaths.joinToString { it.split('.').lastOrNull() ?: "null" })

                filePaths
            }
            val errorCallable = { throwable: Throwable ->
                L.tag("share").throwable(throwable).log("unable to copy shared media")
                onCopied(emptyList())
            }

            AsyncUtils.onIoThread(copyCallable, errorCallable, onCopied)
        }
    }
}