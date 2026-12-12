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

package ru.dm1sh.xix.chats.attachments.attachments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.viewpager.widget.ViewPager
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.search.AttachmentSearchFragment
import android.view.View
import android.view.ViewGroup
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chats.attachments.audios.AudioAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.docs.DocAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.links.LinkAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.photos.PhotoAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.videos.VideoAttachmentsFragment
import ru.dm1sh.xix.databinding.FragmentAttachmentsHistoryBinding
import ru.dm1sh.xix.uikit.base.adapters.BasePagerAdapter
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint

class AttachmentsFragment : BaseFragment<FragmentAttachmentsHistoryBinding>() {

    private val adapter by lazy {
        BasePagerAdapter(childFragmentManager)
    }

    private val peerId by lazy { arguments?.getInt(ARG_PEER_ID) ?: 0 }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentAttachmentsHistoryBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initAdapter()
    }

    private fun initAdapter() {
        with(adapter) {
            add(PhotoAttachmentsFragment.newInstance(peerId), getString(R.string.photos))
            add(AudioAttachmentsFragment.newInstance(peerId), getString(R.string.audios))
            add(VideoAttachmentsFragment.newInstance(peerId), getString(R.string.videos))
            add(LinkAttachmentsFragment.newInstance(peerId), getString(R.string.links))
            add(DocAttachmentsFragment.newInstance(peerId), getString(R.string.docs))
        }
        binding.apply {
            viewPager.adapter = adapter
            xviiToolbar.setupWith(viewPager)
            viewPager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) { activity?.invalidateOptionsMenu() }
            })
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        menu.clear()
        inflater.inflate(R.menu.menu_attachment_search, menu)
        menu.paint(Munch.color.color)
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        super.onPrepareOptionsMenu(menu)
        menu.findItem(R.id.menu_attachment_search)?.isVisible = binding.viewPager.currentItem in 1..4
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_attachment_search) {
            val kind = when (binding.viewPager.currentItem) { 1 -> "audio"; 2 -> "video"; 3 -> "link"; 4 -> "doc"; else -> return false }
            startFragment<AttachmentSearchFragment>(AttachmentSearchFragment.createArgs(peerId, kind))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        private const val ARG_PEER_ID = "peerId"

        fun createArgs(peerId: Int) = Bundle().apply {
            putInt(ARG_PEER_ID, peerId)
        }
    }

}