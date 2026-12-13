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

package ru.dm1sh.xix.chats.attachments.videos

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.attachments.base.BaseAttachmentsFragment
import ru.dm1sh.xix.databinding.ItemAttachmentsVideoBinding
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.web.VideoPlayer

class VideoAttachmentsFragment : BaseAttachmentsFragment<Video, ItemAttachmentsVideoBinding>() {

    override val adapter by lazy {
        VideoAttachmentsAdapter(requireContext(), ::loadMore, ::onClick)
    }

    override fun getLayoutManager() = LinearLayoutManager(context)

    override fun getViewModelClass() = VideoAttachmentsViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    private fun onClick(video: Video) {
        (viewModel as? VideoAttachmentsViewModel)?.loadVideoPlayer(video, { player ->
            VideoPlayer.open(context, player, ignoreNative = true, accessKey = video.accessKey)
        }) { error ->
            showError(context, error ?: getString(R.string.error))
        }
    }

    companion object {
        fun newInstance(peerId: Int): VideoAttachmentsFragment {
            val fragment = VideoAttachmentsFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_PEER_ID, peerId)
            }
            return fragment
        }
    }
}