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

package ru.dm1sh.xix.chats.messages.deepforwarded

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.chats.attachments.AttachmentsInflater
import ru.dm1sh.xix.chats.messages.Interaction
import ru.dm1sh.xix.chats.messages.base.BaseMessagesViewModel
import ru.dm1sh.xix.chats.messages.base.MessagesAdapter
import ru.dm1sh.xix.databinding.FragmentDeepForwardedBinding
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.utils.AppBarLifter
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.PermissionHelper
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.hide
import javax.inject.Inject

class DeepForwardedFragment : BaseFragment<FragmentDeepForwardedBinding>() {

    @Inject
    lateinit var viewModelFactory: BaseMessagesViewModel.Factory
    private lateinit var viewModel: DeepForwardedViewModel

    private val messageId by lazy { arguments?.getInt(ARG_MESSAGE_ID) }
    private val adapter by lazy {
        MessagesAdapter(
                requireContext(),
                ::loadMore,
                ForwardedMessageCallback(),
                ForwardedAttachmentsCallback(requireContext()),
                getSettings()
        )
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentDeepForwardedBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        viewModel = ViewModelProviders.of(this, viewModelFactory)[DeepForwardedViewModel::class.java]

        binding.apply {
            rvForwarded.layoutManager = LinearLayoutManager(context)
            rvForwarded.adapter = adapter
            rvForwarded.addOnScrollListener(AppBarLifter(xviiToolbar))
            rvForwarded.applyBottomInsetPadding()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getInteraction().observe(viewLifecycleOwner, ::onMessageLoaded)
        viewModel.loadMessage(messageId ?: 0)
    }

    private fun onMessageLoaded(data: Wrapper<Interaction>) {
        if (data.data != null) {
            if (data.data.type == Interaction.Type.ADD) {
                binding.progressBar.hide()
                adapter.add(data.data.messages.first())
            }
        } else {
            showError(context, data.error ?: getString(R.string.error))
        }
    }

    private fun loadMore(offset: Int) {
        adapter.stopLoading(finished = true)
    }

    private fun getSettings() = MessagesAdapter.Settings(
            isImportant = false,
            fullDeepness = true
    )

    companion object {

        private const val ARG_MESSAGE_ID = "messageId"

        fun newInstance(arguments: Bundle?): DeepForwardedFragment {
            val fragment = DeepForwardedFragment()
            fragment.arguments = arguments
            return fragment
        }

        fun createArgs(messageId: Int) = Bundle().apply {
            putInt(ARG_MESSAGE_ID, messageId)
        }
    }

    private inner class ForwardedMessageCallback : MessagesAdapter.Callback {

        override fun onClicked(message: Message) {

        }

        override fun onUserClicked(userId: Int) {
            ChatOwnerFactory.launch(context, userId)
        }
    }

    private inner class ForwardedAttachmentsCallback(context: Context)
        : AttachmentsInflater.DefaultCallback(context, PermissionHelper(this)) {

        override fun onVideoClicked(video: Video) {
            context?.also {
                viewModel.loadVideo(it, video, { player ->
                    BrowsingUtils.openUrl(it, player, ignoreNative = true)
                }, { error ->
                    showError(it, error)
                })
            }
        }

        override fun onEncryptedDocClicked(doc: Doc) {
        }
    }
}