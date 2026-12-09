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

package ru.dm1sh.xix.chats.messages.chat.secret

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.messages.chat.base.BaseChatMessagesFragment
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.photoviewer.ImageViewerActivity
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.utils.*
import ru.dm1sh.xix.utils.contextpopup.ContextPopupItem
import ru.dm1sh.xix.utils.contextpopup.createContextPopup
import ru.dm1sh.xix.views.FingerPrintAlertDialog
import ru.dm1sh.xix.views.LoadingDialog
import ru.dm1sh.xix.views.TextInputAlertDialog
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.uikit.extensions.setVisible
import ru.dm1sh.xix.uikit.extensions.show
import ru.dm1sh.xix.uikit.utils.ExtensionUtils

class SecretChatMessagesFragment : BaseChatMessagesFragment<SecretChatViewModel>() {

    override fun getViewModelClass() = SecretChatViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    override fun onEncryptedDocClicked(doc: Doc) {
        val dialogLoading = LoadingDialog(
                context ?: return,
                getString(R.string.decrypting_image)
        )
        dialogLoading.show()
        viewModel.decryptDoc(doc) { verified, path ->
            dialogLoading.dismiss()
            when {
                !verified || path.isNullOrBlank() -> {
                    showError(context, R.string.invalid_file)
                }
                ExtensionUtils.isImage(path) -> {
                    ImageViewerActivity.viewImage(context, "file://$path")
                }
                else -> {
                    BrowsingUtils.openFile(context, path)
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.inputPanel.rlNoKeys.setVisible(viewModel.isKeyRequired())
        if (viewModel.isKeyRequired()) {
            showKeysDialog()
        }
        binding.inputPanel.rlNoKeys.setOnClickListener {
            showKeysDialog()
        }
        binding.ivKeyPattern.show()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getKeysSet().observe(viewLifecycleOwner) {
            binding.inputPanel.rlNoKeys.setVisible(!it)
            viewModel.loadMessages()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.menu_secret_chat, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        R.id.menu_fingerprint -> {
            if (viewModel.isKeyRequired()) {
                showKeysDialog()
            } else {
                val fingerprint = viewModel.getFingerprint()
                context?.let {
                    FingerPrintAlertDialog(it, fingerprint).show()
                }
            }
            true
        }
        R.id.menu_keys -> {
            showKeysDialog()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun showKeysDialog() {
        val canMakeExchange = peerId.matchesUserId() && !SessionProvider.isUserIdTheSame(peerId)
        if (canMakeExchange) {
            createContextPopup(context ?: return, arrayListOf(
                    ContextPopupItem(R.drawable.ic_edit_popup, R.string.user_key) {
                        showKeyInputDialog()
                    },
                    ContextPopupItem(R.drawable.ic_key_exchange, R.string.random_key) {
                        showAlert(context, getString(R.string.generation_dh_hint)) {
                            viewModel.startExchange()
                        }
                    })).show()
        } else {
            showKeyInputDialog()
        }
    }

    private fun showKeyInputDialog() {
        TextInputAlertDialog(
                context ?: return,
                getString(R.string.user_key), "") { userKey ->
            if (userKey.isEmpty()) {
                showError(context, R.string.empty_user_key)
            } else {
                viewModel.setKey(userKey)
                showToast(activity, getString(R.string.key_set))
                binding.inputPanel.rlNoKeys.hide()
                viewModel.loadMessages()
            }
        }.show()
    }

    companion object {

        fun newInstance(dialog: Dialog): SecretChatMessagesFragment {
            val fragment = SecretChatMessagesFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_PEER_ID, dialog.peerId)
                putString(ARG_TITLE, dialog.aliasOrTitle)
                putString(ARG_PHOTO, dialog.photo)
            }
            return fragment
        }
    }
}
