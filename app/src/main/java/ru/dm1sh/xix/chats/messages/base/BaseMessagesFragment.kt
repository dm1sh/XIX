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

package ru.dm1sh.xix.chats.messages.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.base.BaseReachAdapter
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chats.attachments.AttachmentsInflater
import ru.dm1sh.xix.chats.messages.Interaction
import ru.dm1sh.xix.databinding.FragmentChatBinding
import ru.dm1sh.xix.dialogs.fragments.DialogsForwardFragment
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.utils.applyCompletableSchedulers
import ru.dm1sh.xix.utils.getDate
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.uikit.extensions.*
import io.reactivex.Completable
import io.reactivex.disposables.Disposable
import java.util.concurrent.TimeUnit
import javax.inject.Inject

abstract class BaseMessagesFragment<VM : BaseMessagesViewModel> : BaseFragment<FragmentChatBinding>() {

    @Inject
    lateinit var viewModelFactory: BaseMessagesViewModel.Factory
    protected lateinit var viewModel: VM

    private val dateScroller = RecyclerDateScroller()
    private val listScrollListener = ListScrollListener()

    protected val adapter by lazy {
        MessagesAdapter(
                requireContext(),
                ::loadMore,
                getAdapterCallback(),
                getAttachmentsCallback(),
                getAdapterSettings()
        )
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentChatBinding {
        return FragmentChatBinding.inflate(inflater, container, false)
    }

    abstract fun getViewModelClass(): Class<VM>

    abstract fun inject()

    abstract fun getAdapterCallback(): MessagesAdapter.Callback

    abstract fun getAttachmentsCallback(): AttachmentsInflater.Callback

    abstract fun getAdapterSettings(): MessagesAdapter.Settings

    protected open fun prepareViewModel() {}
    protected open fun initialMessageId(): Long = 0L
    private var pendingScrollTarget: Long = 0L

    /**
     * the first page of messages was requested and its result is not handled yet
     */
    private var awaitingRefresh = false

    protected fun scrollToMessage(messageId: Long): Boolean {
        val position = adapter.items.indexOfFirst { it.message.id.toLong() == messageId }
        if (position < 0) return false
        val list = binding.rvChatList
        list.post {
            if (_binding?.rvChatList !== list) return@post
            val currentPosition = adapter.items.indexOfFirst { it.message.id.toLong() == messageId }
            if (currentPosition >= 0) {
                (list.layoutManager as? LinearLayoutManager)
                    ?.scrollToPositionWithOffset(currentPosition, list.height / 3)
            }
        }
        return true
    }

    protected fun expectMessageAfterLoad(messageId: Long) {
        pendingScrollTarget = messageId
        binding.progressBar.show()
    }

    /**
     * handle 'scrolled to bottom' events
     */
    protected open fun onScrolled(isAtBottom: Boolean) {}

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setHasOptionsMenu(true)
        inject()
        initRecyclerView()
        initMultiAction()
        viewModel = ViewModelProviders.of(this, viewModelFactory)[getViewModelClass()]
        prepareViewModel()
        pendingScrollTarget = initialMessageId()
        if (Prefs.automaticNetwork || initialMessageId() > 0L) adapter.startLoading()

        if (Prefs.automaticNetwork || initialMessageId() > 0L) binding.progressBar.show() else binding.progressBar.hide()
        binding.xviiToolbar.isLifted = true
        binding.swipeContainer.setOnRefreshListener {
            loadMore(0)
            adapter.reset()
            adapter.startLoading()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getInteraction().observe(viewLifecycleOwner, ::updateMessages2)
        if (Prefs.automaticNetwork || initialMessageId() > 0L) {
            loadMore(0)
        } else {
            viewModel.loadCachedMessages()
        }
    }

    protected fun getSelectedMessageIds() = adapter.multiSelect
            .joinToString(separator = ",", transform = { it.message.id.toString() })

    private fun updateMessages2(data: Wrapper<Interaction>) {
        binding.swipeContainer.isRefreshing = false
        binding.progressBar.hide()
        if (data.data == null) {
            pendingScrollTarget = 0L
            showError(context, data.error)
            syncLoadingState()
        }
        val interaction = data.data ?: return

        try {
            when (interaction.type) {
                Interaction.Type.CLEAR -> {
                    adapter.clear()
                }
                Interaction.Type.ADD -> {
                    val firstLoad = adapter.isEmpty
                    val isAtEnd = adapter.isAtBottom(binding.rvChatList.layoutManager as? LinearLayoutManager)
                    adapter.addAll(interaction.messages.toMutableList(), interaction.position)
                    adapter.stopLoading(interaction.messages.isEmpty())
                    when {
                        firstLoad -> {
                            var unreadPos = adapter.itemCount - 1 // default last item
                            for (index in interaction.messages.indices) {
                                val message = interaction.messages[index].message
                                if (!message.read && !message.isOut()) {
                                    unreadPos = index
                                    break
                                }
                            }
                            binding.rvChatList.scrollToPosition(unreadPos)
                        }
                        isAtEnd -> {
                            binding.rvChatList.scrollToPosition(adapter.itemCount - 1)
                        }
                    }
                    if (firstLoad && pendingScrollTarget > 0L) {
                        val target = pendingScrollTarget
                        pendingScrollTarget = 0L
                        if (!scrollToMessage(target)) {
                            showError(context, getString(R.string.reply_message_unavailable))
                        }
                    }
                }
                Interaction.Type.UPDATE -> {
                    adapter.update(interaction.messages, interaction.position + adapter.getLoaderOffset())
                }
                Interaction.Type.REMOVE -> {
                    adapter.removeAt(interaction.position + adapter.getLoaderOffset())
                }
            }
            syncLoadingState()
        } catch (e: Exception) {
            e.printStackTrace()
            adapter.update(viewModel.getStoredMessages())
            binding.rvChatList.scrollToPosition(adapter.itemCount - 1)
        }
    }

    private fun loadMore(offset: Int) {
        viewModel.loadMessages(offset)
        awaitingRefresh = viewModel.isRefreshing
    }

    /**
     * shown messages can't be continued until the first page is loaded:
     * these may be cached ones which are about to be replaced
     */
    private fun syncLoadingState() {
        if (viewModel.isRefreshing) {
            awaitingRefresh = true
            if (adapter.state != BaseReachAdapter.State.LOADING) {
                adapter.startLoading()
            }
        } else if (awaitingRefresh) {
            awaitingRefresh = false
            if (adapter.state == BaseReachAdapter.State.LOADING) {
                adapter.stopLoading()
            }
        }
    }

    private fun initRecyclerView() {
        binding.rvChatList.layoutManager = LinearLayoutManager(context).apply {
            stackFromEnd = true
        }
        binding.rvChatList.adapter = adapter
        binding.rvChatList.itemAnimator = null

        binding.rvChatList.addOnScrollListener(dateScroller)
        adapter.multiSelectListener = ::onMultiSelectChanged

        binding.fabHasMore.setOnClickListener { binding.rvChatList.scrollToPosition(adapter.itemCount - 1) }
        binding.rvChatList.addOnScrollListener(listScrollListener)
    }

    override fun onDestroyView() {
        _binding?.rvChatList?.removeOnScrollListener(dateScroller)
        _binding?.rvChatList?.removeOnScrollListener(listScrollListener)
        dateScroller.dispose()
        super.onDestroyView()
    }

    private fun onMultiSelectChanged(selectedCount: Int) {
        val binding = _binding ?: return
        binding.multiSelect.rlMultiAction.setVisible(selectedCount > 0)
        if (selectedCount == 0 && adapter.multiSelectMode) {
            adapter.multiSelectMode = false
        }
        binding.multiSelect.tvSelectedCount.text = context?.resources
                ?.getQuantityString(R.plurals.messages, selectedCount, selectedCount)
    }

    private fun initMultiAction() {
        binding.multiSelect.ivCancelMulti.setOnClickListener {
            adapter.multiSelectMode = false
            binding.multiSelect.rlMultiAction.hide()
        }
        binding.multiSelect.ivForwardMulti.setOnClickListener {
            val messageIds = getSelectedMessageIds()
            adapter.multiSelectMode = false
            startFragment<DialogsForwardFragment>(
                    DialogsForwardFragment.createArgs(forwarded = messageIds)
            )
        }
    }

    private inner class ListScrollListener : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            super.onScrolled(recyclerView, dx, dy)

            val binding = _binding ?: return
            if (binding.fabHasMore.visibility != View.VISIBLE &&
                    adapter.lastVisiblePosition(binding.rvChatList.layoutManager) != adapter.itemCount - 1) {
                binding.fabHasMore.show()
                onScrolled(isAtBottom = false)
            } else if (binding.fabHasMore.visibility != View.INVISIBLE
                    && adapter.lastVisiblePosition(binding.rvChatList.layoutManager) == adapter.itemCount - 1) {
                binding.fabHasMore.hide()
                onScrolled(isAtBottom = true)
            }
        }
    }

    private inner class RecyclerDateScroller : RecyclerView.OnScrollListener() {

        private var lastHandledTopPosition = -1
        private var lastHandledBottomPosition = -1
        private var disposable: Disposable? = null

        fun dispose() {
            disposable?.dispose()
        }

        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            super.onScrolled(recyclerView, dx, dy)
            val adapterTopPosition = (recyclerView.layoutManager as? LinearLayoutManager)
                    ?.findFirstVisibleItemPosition() ?: -1
            val adapterBottomPosition = (recyclerView.layoutManager as? LinearLayoutManager)
                    ?.findLastVisibleItemPosition() ?: -1
            if (adapterTopPosition != lastHandledTopPosition
                    && adapterTopPosition != -1) {
                val message = adapter.items
                        .getOrNull(adapterTopPosition)
                        ?.message ?: return
                if (message.date == 0) return

                val uiDate = getDate(message.date)
                showDate(uiDate)
                lastHandledTopPosition = adapterTopPosition
                lastHandledBottomPosition = adapterBottomPosition

                disposable?.dispose()
                disposable = Completable.timer(2L, TimeUnit.SECONDS)
                        .compose(applyCompletableSchedulers())
                        .subscribe {
                            hideDate()
                        }

            }
        }

        private fun showDate(date: String) {
            val binding = _binding ?: return
            if (!binding.tvDatePopup.isShown) {
                binding.tvDatePopup.fadeIn(200L)
                binding.tvDatePopup.show()
            }
            binding.tvDatePopup.text = date
        }

        private fun hideDate() {
            _binding?.tvDatePopup?.fadeOut(200L) {
                _binding?.tvDatePopup?.hide()
            }
        }
    }
}
