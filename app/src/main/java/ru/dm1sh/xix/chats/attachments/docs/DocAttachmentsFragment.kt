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

package ru.dm1sh.xix.chats.attachments.docs

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chats.attachments.base.BaseAttachmentsFragment
import ru.dm1sh.xix.databinding.ItemAttachmentsDocBinding
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.web.GifViewerFragment

class DocAttachmentsFragment : BaseAttachmentsFragment<Doc, ItemAttachmentsDocBinding>() {

    override val adapter by lazy {
        DocAttachmentsAdapter(requireContext(), ::loadMore, ::onClick)
    }

    override fun getLayoutManager() = LinearLayoutManager(context)

    override fun inject() {
        App.appComponent?.inject(this)
    }

    private fun onClick(doc: Doc) {
        if (doc.isGif) {
            startFragment<GifViewerFragment>(GifViewerFragment.createArgs(doc))
        } else {
            BrowsingUtils.openUrl(context, doc.url)
        }
    }

    override fun getViewModelClass() = DocAttachmentsViewModel::class.java

    companion object {
        fun newInstance(peerId: Int): DocAttachmentsFragment {
            val fragment = DocAttachmentsFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_PEER_ID, peerId)
            }
            return fragment
        }
    }
}