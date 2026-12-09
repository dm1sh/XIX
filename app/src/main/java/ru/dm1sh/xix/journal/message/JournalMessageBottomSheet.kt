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

package ru.dm1sh.xix.journal.message

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.base.BaseBottomSheet
import ru.dm1sh.xix.databinding.FragmentJournalMessageBinding
import ru.dm1sh.xix.journal.message.model.MessageInfo
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.uikit.extensions.lowerIf

class JournalMessageBottomSheet private constructor(): BaseBottomSheet<FragmentJournalMessageBinding>() {

    private val messageInfo by lazy {
        arguments?.getParcelable<MessageInfo>(ARG_DATA)
    }
    private val adapter by lazy {
        MessageEventAdapter(requireContext())
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentJournalMessageBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.apply {
            tvName.text = messageInfo?.fromName
            tvName.lowerIf(Prefs.lowerTexts)

            rvEvents.layoutManager = LinearLayoutManager(requireContext())
                .apply { stackFromEnd = true }
            rvEvents.adapter = adapter
        }
        messageInfo?.events?.also(adapter::update)
    }

    companion object {

        private const val ARG_DATA = "data"

        fun newInstance(messageInfo: MessageInfo) = JournalMessageBottomSheet().apply {
            arguments = bundleOf(
                ARG_DATA to messageInfo
            )
        }
    }
}