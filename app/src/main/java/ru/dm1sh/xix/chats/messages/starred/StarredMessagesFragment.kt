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

package ru.dm1sh.xix.chats.messages.starred

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.widget.RelativeLayout
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.chats.attachments.AttachmentsInflater
import ru.dm1sh.xix.chats.messages.base.BaseMessagesFragment
import ru.dm1sh.xix.chats.messages.base.MessagesAdapter
import ru.dm1sh.xix.dialogs.fragments.DialogsForwardFragment
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.PermissionHelper
import ru.dm1sh.xix.utils.contextpopup.ContextPopupItem
import ru.dm1sh.xix.utils.contextpopup.createContextPopup
import ru.dm1sh.xix.utils.copyToClip
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.hideInvis

class StarredMessagesFragment : BaseMessagesFragment<StarredMessagesViewModel>() {

    override fun getViewModelClass() = StarredMessagesViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (binding.rlInput.layoutParams as? RelativeLayout.LayoutParams)?.height = 0
        binding.multiSelect.ivReplyMulti.hideInvis()
        binding.multiSelect.ivDeleteMulti.hideInvis()
        binding.multiSelect.ivMarkMulti.hideInvis()

        binding.multiSelect.rlMultiAction.background?.paint(Munch.color.color20)
        with(binding.multiSelect) {
            listOf(ivCancelMulti, ivMarkMulti, ivDeleteMulti, ivForwardMulti, ivReplyMulti)
                    .forEach { it.paint(Munch.color.colorDark(50)) }
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        binding.xviiToolbar.title = getString(R.string.important)
        binding.rvChatList.applyBottomInsetPadding()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        menu.clear()
    }


    override fun getAdapterSettings() = MessagesAdapter.Settings(
            isImportant = true
    )

    override fun getAdapterCallback() = object : MessagesAdapter.Callback {

        override fun onClicked(message: Message) {
            createContextPopup(context ?: return, arrayListOf(
                    ContextPopupItem(R.drawable.ic_copy_popup, R.string.copy) {
                        copyToClip(message.text)
                    },
                    ContextPopupItem(R.drawable.ic_star_crossed, R.string.unmark) {
                        viewModel.unmarkMessage(message)
                    },
                    ContextPopupItem(R.drawable.ic_transfer_popup, R.string.forward) {
                        startFragment<DialogsForwardFragment>(
                                DialogsForwardFragment.createArgs(forwarded = message.id.toString())
                        )
                    }
            )).show()
        }

        override fun onUserClicked(userId: Int) {
            ChatOwnerFactory.launch(context, userId)
        }

    }

    override fun getAttachmentsCallback() = object
        : AttachmentsInflater.DefaultCallback(requireContext(), PermissionHelper(this)) {

        override fun onEncryptedDocClicked(doc: Doc) {
        }

        override fun onVideoClicked(video: Video) {
            viewModel.loadVideo(context ?: return, video, { playerUrl ->
                BrowsingUtils.openUrl(context, playerUrl, ignoreNative = true)
            }, { error ->
                showError(context, error)
            })
        }
    }

    companion object {
        fun newInstance() = StarredMessagesFragment()
    }
}
