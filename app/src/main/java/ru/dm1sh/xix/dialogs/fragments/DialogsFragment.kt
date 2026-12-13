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

package ru.dm1sh.xix.dialogs.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.BuildConfig
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chats.messages.chat.secret.SecretChatActivity
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.FragmentDialogsBinding
import ru.dm1sh.xix.dialogs.adapters.DialogsAdapter
import ru.dm1sh.xix.dialogs.viewmodels.DialogsViewModel
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.utils.AppBarLifter
import ru.dm1sh.xix.utils.FakeData
import ru.dm1sh.xix.utils.LegalAlertDialog
import ru.dm1sh.xix.utils.ShortcutUtils
import ru.dm1sh.xix.utils.contextpopup.ContextPopupItem
import ru.dm1sh.xix.utils.contextpopup.createContextPopup
import ru.dm1sh.xix.utils.matchesUserId
import ru.dm1sh.xix.utils.notifications.NotificationUtils
import ru.dm1sh.xix.utils.showDeleteDialog
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.showToast
import ru.dm1sh.xix.views.TextInputAlertDialog
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.uikit.extensions.show
import javax.inject.Inject


open class DialogsFragment : BaseFragment<FragmentDialogsBinding>() {

    @Inject
    lateinit var viewModelFactory: DialogsViewModel.Factory
    private lateinit var viewModel: DialogsViewModel

    private val adapter by lazy {
        DialogsAdapter(requireContext(), ::loadMore, ::onClick, ::onLongClick)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentDialogsBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initRecycler()

        binding.apply {
            progressBar.show()
            swipeRefresh.setOnRefreshListener {
                viewModel.loadDialogs()
                adapter.reset()
                adapter.startLoading()
            }
            rvDialogs.applyBottomInsetPadding()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        App.appComponent?.inject(this)
        viewModel = ViewModelProviders.of(this, viewModelFactory)[DialogsViewModel::class.java]
        viewModel.getDialogs().observe(viewLifecycleOwner, Observer(::updateDialogs))
        viewModel.getTypingPeerIds().observe(viewLifecycleOwner) { adapter.typingPeerIds = it }
        if (Prefs.automaticNetwork) {
            viewModel.loadDialogs()
            adapter.startLoading()
        } else {
            viewModel.loadCachedDialogs()
        }

        LegalAlertDialog(requireContext()).showIfNotAccepted()
    }

    private fun initRecycler() {
        binding.apply {
            rvDialogs.layoutManager = LinearLayoutManager(context)
            rvDialogs.adapter = adapter
            rvDialogs.addOnScrollListener(AppBarLifter(xviiToolbar))
        }
    }

    private fun updateDialogs(data: Wrapper<ArrayList<Dialog>>) {
        binding.apply {
            swipeRefresh.isRefreshing = false
            progressBar.hide()
        }
        if (data.data != null) {
            if (FakeData.ENABLED_DIALOGS) {
                adapter.update(FakeData.dialogs)
            } else {
                adapter.update(data.data)
            }
            if (viewModel.isRefreshing) {
                // stored dialogs are shown, the actual ones are still being loaded
                adapter.reset()
                adapter.startLoading()
            }
        } else {
            showError(context, data.error ?: getString(R.string.error))
        }
    }

    private fun loadMore(offset: Int) {
        viewModel.loadDialogs(offset)
    }

    protected open fun onClick(dialog: Dialog) {
        ChatActivity.launch(context, dialog)
    }

    protected open fun onLongClick(dialog: Dialog) {
        val items = arrayListOf(
                ContextPopupItem(
                        if (dialog.isPinned) R.drawable.ic_pinned_crossed else R.drawable.ic_pinned,
                        if (dialog.isPinned) R.string.unpin else R.string.pin
                ) { viewModel.pinDialog(dialog) },
                ContextPopupItem(R.drawable.ic_eye, R.string.mark_as_read) {
                    viewModel.readDialog(dialog)
                },
                ContextPopupItem(R.drawable.ic_alias, R.string.alias) {
                    TextInputAlertDialog(
                            requireContext(),
                            dialog.title,
                            dialog.aliasOrTitle
                    ) { newAlias ->
                        viewModel.addAlias(dialog, newAlias)
                    }.show()
                },
                ContextPopupItem(R.drawable.ic_link, R.string.add_shortcut) {
                    context?.also { context ->
                        ShortcutUtils.createShortcut(context, dialog) {
                            showToast(context, "shortcut added")
                        }
                    }
                }
        )

        if (dialog.peerId.matchesUserId()) {
            items.add(ContextPopupItem(R.drawable.ic_start_secret_chat, R.string.encryption) {
                SecretChatActivity.launch(context, dialog)
            })
        }

        if (BuildConfig.DEBUG) {
            items.add(ContextPopupItem(R.drawable.ic_source_code, R.string.notifications) {
                NotificationUtils.showTestMessageNotification(requireContext(), dialog)
            })
        }

        items.add(ContextPopupItem(R.drawable.ic_delete_popup, R.string.delete) {
            showDeleteDialog(context, getString(R.string.this_dialog)) {
                viewModel.deleteDialog(dialog)
            }
        })

        createContextPopup(context ?: return, items).show()
    }

    companion object {
        fun newInstance() = DialogsFragment()
    }
}