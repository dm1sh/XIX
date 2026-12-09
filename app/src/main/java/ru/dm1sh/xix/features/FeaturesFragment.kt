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

package ru.dm1sh.xix.features

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.ViewModelProviders
import ru.dm1sh.xix.App
import ru.dm1sh.xix.BuildConfig
import ru.dm1sh.xix.R
import ru.dm1sh.xix.accounts.fragments.AccountsFragment
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.chats.messages.starred.StarredMessagesFragment
import ru.dm1sh.xix.databinding.FragmentFeaturesBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.features.appearance.AppearanceActivity
import ru.dm1sh.xix.features.general.GeneralFragment
import ru.dm1sh.xix.features.notifications.NotificationsFragment
import ru.dm1sh.xix.journal.JournalFragment
import ru.dm1sh.xix.lg.LgAlertDialog
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.pin.SecurityFragment
import ru.dm1sh.xix.scheduled.ui.ScheduledMessagesFragment
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.LastSeenUtils
import ru.dm1sh.xix.utils.LegalLinksUtils
import ru.dm1sh.xix.utils.rate
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.showToast
import ru.dm1sh.xix.utils.stylize
import ru.dm1sh.xix.utils.time
import ru.dm1sh.xix.core.accounts.model.Account
import ru.dm1sh.xix.uikit.extensions.applyHorizontalInsetPadding
import ru.dm1sh.xix.uikit.extensions.fadeIn
import ru.dm1sh.xix.uikit.extensions.fadeOut
import ru.dm1sh.xix.uikit.extensions.lowerIf
import javax.inject.Inject

class FeaturesFragment : BaseFragment<FragmentFeaturesBinding>() {

    @Inject
    lateinit var viewModelFactory: FeaturesViewModel.Factory
    private lateinit var viewModel: FeaturesViewModel

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentFeaturesBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setHasOptionsMenu(true)
        App.appComponent?.inject(this)
        viewModel = ViewModelProviders.of(this, viewModelFactory)[FeaturesViewModel::class.java]

        binding.apply {
            xiAnalyze.setOnClickListener { showToast(context, R.string.in_future_versions) }
            xiStarred.setOnClickListener { startFragment<StarredMessagesFragment>() }
            xiScheduledMessages.setOnClickListener { startFragment<ScheduledMessagesFragment>() }
            xiJournal.setOnClickListener { startFragment<JournalFragment>() }

            ivProfileEdit.paint(Munch.color.color50)
            ivProfileEdit.setOnClickListener { BrowsingUtils.openUrl(context, EDIT_PROFILE_URL) }
            rlAccounts.setOnClickListener {
                ChatOwnerFactory.launch(
                    context,
                    SessionProvider.userId
                )
            }
            xiAccounts.setOnClickListener { startFragment<AccountsFragment>() }
            xiGeneral.setOnClickListener {
                startFragment<GeneralFragment>()
//                suggestJoin() // TODO: don't need until release
            }
            xiNotifications.setOnClickListener {
                startFragment<NotificationsFragment>()
//                suggestJoin() // TODO: don't need until release
            }
            xiAppearance.setOnClickListener {
                AppearanceActivity.launch(context)
//                suggestJoin() // TODO: don't need until release
            }
            xiSecurity.setOnClickListener { startFragment<SecurityFragment>() }

            xiSupport.setOnClickListener {
                ChatActivity.launch(
                    context,
                    -App.GROUP,
                    getString(R.string.app_name)
                )
            }
            xiRate.setOnClickListener { context?.also { rate(it) } }
            xiShare.setOnClickListener { share() }
            xiPrivacy.setOnClickListener {
                BrowsingUtils.openUrl(
                    context,
                    LegalLinksUtils.getPrivacyPolicyUrl()
                )
            }
            xiToS.setOnClickListener {
                BrowsingUtils.openUrl(
                    context,
                    LegalLinksUtils.getTermsOfServiceUrl()
                )
            }
            xiSourceCode.setOnClickListener { BrowsingUtils.openUrl(context, GITHUB_URL) }

            tvAbout.text =
                getString(R.string.aboutbig, BuildConfig.VERSION_NAME, BuildConfig.BUILD_TIME)
            tvAbout.setOnClickListener { showLogDialog() }

//        rlRoot.stylizeAll()
            svContent.setOnScrollChangeListener(ContentScrollListener())
            svContent.applyHorizontalInsetPadding()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getAccount().observe(viewLifecycleOwner, ::updateAccount)
        viewModel.lastSeen.observe(viewLifecycleOwner) { (isOnline, timeStamp, deviceCode) ->
            binding.tvLastSeen.text = LastSeenUtils.getFull(context, isOnline, timeStamp, deviceCode)
        }
        viewModel.loadAccount()
    }

    override fun onResume() {
        super.onResume()
        viewModel.setOfflineIfNeededAndUpdateLastSeen()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        menu.clear()
    }

    private fun updateAccount(account: Account) {
        binding.apply {
            civPhoto.load(account.photo)
            account.name.lowerIf(Prefs.lowerTexts).also { userName ->
                tvName.text = userName
                xviiToolbar.title = userName
            }
        }
    }

    private fun showLogDialog() {
        LgAlertDialog(context ?: return).show()
    }

    private fun share() {
        viewModel.shareXvii({
            showToast(context, R.string.shared)
        }, { showError(context, it) })
    }

    private fun suggestJoin() {
        if (time() - Prefs.joinShownLast <= SHOW_JOIN_DELAY) return // one week

        Prefs.joinShownLast = time()
        if (!SessionProvider.isDevUserId()) {
            viewModel.checkMembership { inGroup ->
                if (!inGroup) {
                    val dialog = AlertDialog.Builder(context ?: return@checkMembership)
                            .setMessage(R.string.join_us)
                            .setPositiveButton(R.string.join) { _, _ -> viewModel.joinGroup() }
                            .setNegativeButton(R.string.cancel, null)
                            .create()
                    dialog.show()
                    dialog.stylize()
                }
            }
        }
    }

    companion object {


        const val GITHUB_URL = "https://github.com/dm1sh/XIX"

        const val EDIT_PROFILE_URL = "https://m.vk.com/edit"

        const val SHOW_JOIN_DELAY = 3600 * 24 * 7 // one week

        fun newInstance() = FeaturesFragment()
    }

    private inner class ContentScrollListener : NestedScrollView.OnScrollChangeListener {

        private val toolbarHeight by lazy {
            binding.xviiToolbar.height
        }
        private val accountsHolderHeight by lazy {
            binding.rlAccounts.height
        }
        private val threshold by lazy { accountsHolderHeight - toolbarHeight }

        private var lastHandledY = 0

        override fun onScrollChange(v: NestedScrollView, scrollX: Int, scrollY: Int, oldScrollX: Int, oldScrollY: Int) {
            val shouldShowToolbar = threshold in (lastHandledY + 1) until scrollY
            val shouldHideToolbar = threshold in (scrollY + 1) until lastHandledY

            when {
                shouldShowToolbar -> binding.xviiToolbar.fadeIn(200L)
                shouldHideToolbar -> binding.xviiToolbar.fadeOut(200L)
            }
            lastHandledY = scrollY
        }
    }
}