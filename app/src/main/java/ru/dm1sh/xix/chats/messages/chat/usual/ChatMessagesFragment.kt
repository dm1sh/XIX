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

package ru.dm1sh.xix.chats.messages.chat.usual

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import ru.dm1sh.xix.App
import ru.dm1sh.xix.BuildConfig
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chats.attachments.attachments.AttachmentsFragment
import ru.dm1sh.xix.chats.messages.chat.base.BaseChatMessagesFragment
import ru.dm1sh.xix.chats.messages.chat.secret.SecretChatActivity
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.lg.TextEventTransformer
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.utils.ReportTool
import ru.dm1sh.xix.utils.getTime
import ru.dm1sh.xix.utils.matchesUserId
import ru.dm1sh.xix.utils.time
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.uikit.extensions.asText
import java.io.File

class ChatMessagesFragment : BaseChatMessagesFragment<ChatMessagesViewModel>() {

    override fun getViewModelClass() = ChatMessagesViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.getMessageText()?.also { binding.inputPanel.etInput.setText(it) }
    }

    override fun onPause() {
        super.onPause()
        viewModel.invalidateMessageText(binding.inputPanel.etInput.asText())
    }

    override fun onEncryptedDocClicked(doc: Doc) {

    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        menu.clear()
        inflater.inflate(R.menu.menu_chat, menu)
        menu.findItem(R.id.menu_secret_chat)?.isVisible = peerId.matchesUserId()
        menu.findItem(R.id.menu_attach_logs)?.isVisible = peerId == -App.GROUP
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_search_messages -> {
                startFragment<ru.dm1sh.xix.search.MessageSearchFragment>(ru.dm1sh.xix.search.MessageSearchFragment.createArgs(peerId, title, photo))
                true
            }
            R.id.menu_attachments -> {
                startFragment<AttachmentsFragment>(AttachmentsFragment.createArgs(peerId))
                true
            }
            R.id.menu_secret_chat -> {
                SecretChatActivity.launch(context, peerId, title, photo)
                true
            }
            R.id.menu_attach_logs -> {
                val file = File(context?.cacheDir, "log_${BuildConfig.VERSION_NAME}_${getTime(time())}.txt")
                ReportTool()
                        .addDeviceInfo()
                        .addLogs(L.events(TextEventTransformer()))
                        .addPrefs(Prefs.getSettings())
                        .toFile(file) {
                            onDocSelected(file.absolutePath)
                        }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {

        fun newInstance(dialog: Dialog, forwarded: String? = null,
                        shareText: String? = null, shareImages: List<String> = emptyList(),
                        targetMessageId: Long = 0L): ChatMessagesFragment {
            val fragment = ChatMessagesFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_PEER_ID, dialog.peerId)
                if (targetMessageId > 0L) putLong(ARG_TARGET_MESSAGE_ID, targetMessageId)
                putString(ARG_TITLE, dialog.aliasOrTitle)
                putString(ARG_PHOTO, dialog.photo)
                if (!forwarded.isNullOrEmpty()) {
                    putString(ARG_FORWARDED, forwarded)
                }
                if (!shareText.isNullOrEmpty()) {
                    putString(ARG_SHARE_TEXT, shareText)
                }
                if (shareImages.isNotEmpty()) {
                    putStringArrayList(ARG_SHARE_IMAGE, ArrayList(shareImages))
                }
            }
            return fragment
        }
    }
}
