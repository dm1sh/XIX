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

package ru.dm1sh.xix.chats.attachments.links

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.attachments.base.BaseAttachmentsFragment
import ru.dm1sh.xix.databinding.ItemAttachmentsLinkBinding
import ru.dm1sh.xix.model.attachments.Link
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.isChatInvite
import ru.dm1sh.xix.utils.showChatInviteActions
import ru.dm1sh.xix.utils.showConfirm

class LinkAttachmentsFragment : BaseAttachmentsFragment<Link, ItemAttachmentsLinkBinding>() {

    override val adapter by lazy {
        LinkAttachmentsAdapter(requireContext(), ::loadMore, ::onClick)
    }

    override fun getLayoutManager() = LinearLayoutManager(context)

    override fun getViewModelClass() = LinkAttachmentsViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    private fun onClick(link: Link) {
        val shortUrl = link.caption
        val fullUrl = link.url
        if (isChatInvite(fullUrl)) {
            showChatInviteActions(context, fullUrl) { BrowsingUtils.openUrl(context, fullUrl) }
            return
        }
        val message = context?.getString(R.string.attachment_open_link_prompt, shortUrl) ?: return
        showConfirm(context, message) { yes ->
            if (yes) {
                BrowsingUtils.openUrl(context, fullUrl)
            }
        }
    }

    companion object {
        fun newInstance(peerId: Int): LinkAttachmentsFragment {
            val fragment = LinkAttachmentsFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_PEER_ID, peerId)
            }
            return fragment
        }
    }
}
