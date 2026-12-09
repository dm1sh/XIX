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

package ru.dm1sh.xix.journal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.updatePadding
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentJournalBinding
import ru.dm1sh.xix.journal.message.JournalMessageBottomSheet
import ru.dm1sh.xix.journal.message.model.MessageInfo
import ru.dm1sh.xix.journal.online.JournalOnlineBottomSheet
import ru.dm1sh.xix.journal.online.model.OnlineInfo
import ru.dm1sh.xix.utils.AppBarLifter
import ru.dm1sh.xix.utils.contextpopup.ContextPopupItem
import ru.dm1sh.xix.utils.contextpopup.createContextPopup
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.core.journal.model.JournalEvent
import ru.dm1sh.xix.core.journal.model.JournalEventWithPeer
import ru.dm1sh.xix.core.journal.model.JournalFilter
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding

class JournalFragment : BaseFragment<FragmentJournalBinding>() {

    private val viewModel by viewModels<JournalViewModel>()

    private val adapter by lazy {
        JournalAdapter(requireContext(), ::onClick)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentJournalBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initRecyclerView()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.loadEvents()

        viewModel.events.observe(::onEventsLoaded)
        viewModel.onlineEvents.observe(::openOnlineBottomSheet)
        viewModel.messageEvents.observe(::openMessageBottomSheet)
        viewModel.error.observe { errorMessage -> showError(context, errorMessage) }
    }

    override fun getMenu(): Int = R.menu.menu_journal

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when(item.itemId) {
            R.id.menu_filter -> {
                createContextPopup(requireContext(), listOf(
                        ContextPopupItem(0, R.string.journal_filter_all) {
                            viewModel.loadEvents(JournalFilter.ALL)
                        },
                        ContextPopupItem(0, R.string.journal_filter_deleted_messages) {
                            viewModel.loadEvents(JournalFilter.DELETED_MESSAGES)
                        },
                        ContextPopupItem(0, R.string.journal_filter_edited_messages) {
                            viewModel.loadEvents(JournalFilter.EDITED_MESSAGES)
                        },
                        ContextPopupItem(0, R.string.journal_filter_statuses) {
                            viewModel.loadEvents(JournalFilter.STATUSES)
                        }
                )).show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun onEventsLoaded(events: List<JournalEventWithPeer>) {
        adapter.update(events)
        binding.rvEvents.scrollToPosition(events.size - 1)
    }

    private fun initRecyclerView() = with(binding) {
        rvEvents.layoutManager = LinearLayoutManager(requireContext())
                .apply { stackFromEnd = true }
        rvEvents.adapter = adapter
        rvEvents.addOnScrollListener(AppBarLifter(xviiToolbar))
        tvDisclaimer.post {
            rvEvents.updatePadding(top = tvDisclaimer.height)
        }
        rvEvents.applyBottomInsetPadding()
    }

    private fun onClick(event: JournalEventWithPeer) {
        when (event.journalEvent) {
            is JournalEvent.StatusJE -> viewModel.loadOnlineEvents(event)
            is JournalEvent.MessageJE -> viewModel.loadMessageEvents(event)
            else -> {}
        }
    }

    private fun openOnlineBottomSheet(onlineInfo: OnlineInfo) {
        JournalOnlineBottomSheet
                .newInstance(onlineInfo)
                .show(childFragmentManager)
    }

    private fun openMessageBottomSheet(messageInfo: MessageInfo) {
        JournalMessageBottomSheet
                .newInstance(messageInfo)
                .show(childFragmentManager)
    }
}