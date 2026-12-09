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

package ru.dm1sh.xix.chats.attachments.attach

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chats.attachments.docs.DocAttachFragment
import ru.dm1sh.xix.chats.attachments.gallery.GalleryFragment
import ru.dm1sh.xix.chats.attachments.gallery.model.DeviceItem
import ru.dm1sh.xix.chats.attachments.photos.PhotoAttachFragment
import ru.dm1sh.xix.chats.attachments.videos.VideoAttachFragment
import ru.dm1sh.xix.databinding.FragmentAttachBinding
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.uikit.base.adapters.BasePagerAdapter

class AttachFragment : BaseFragment<FragmentAttachBinding>() {

    private val adapter by lazy {
        BasePagerAdapter(childFragmentManager)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentAttachBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        with(adapter) {
            add(GalleryFragment.newInstance(onSelected = ::onSelectedFromGallery), getString(R.string.device_photos))
            add(PhotoAttachFragment.newInstance(::onAttachmentsSelected), getString(R.string.photos))
            add(VideoAttachFragment.newInstance(::onAttachmentsSelected), getString(R.string.videos))
            add(DocAttachFragment.newInstance(::onAttachmentsSelected), getString(R.string.docs))
            binding.vpAttach.adapter = this
        }
        binding.xviiToolbar.setupWith(binding.vpAttach)
    }

    private fun onSelectedFromGallery(paths: List<DeviceItem>) {
        val intent = Intent().apply {
            putParcelableArrayListExtra(ARG_PATHS, ArrayList(paths))
        }
        activity?.setResult(Activity.RESULT_OK, intent)
        activity?.finish()
    }

    private fun onAttachmentsSelected(attachments: List<Attachment>) {
        val intent = Intent().apply {
            putParcelableArrayListExtra(ARG_ATTACHMENTS, ArrayList(attachments))
        }
        activity?.setResult(Activity.RESULT_OK, intent)
        activity?.finish()
    }

    companion object {
        const val ARG_ATTACHMENTS = "attachments"
        const val ARG_PATHS = "paths"

        fun newInstance() = AttachFragment()
    }
}