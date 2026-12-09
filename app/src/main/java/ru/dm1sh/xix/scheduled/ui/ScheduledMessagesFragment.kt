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

package ru.dm1sh.xix.scheduled.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentScheduledMessagesBinding
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.AppBarLifter
import ru.dm1sh.xix.utils.showConfirm
import ru.dm1sh.xix.utils.showToast
import ru.dm1sh.xix.data.scheduled.ScheduledMessage
import ru.dm1sh.xix.uikit.extensions.EndAnimatorListener
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding

class ScheduledMessagesFragment : BaseFragment<FragmentScheduledMessagesBinding>() {

    private val viewModel by lazy {
        ViewModelProviders.of(this)[ScheduledMessagesViewModel::class.java]
    }
    private val adapter by lazy {
        ScheduledMessagesAdapter(requireContext(), ::onClicked)
    }
    private val translateHorizontal by lazy {
        context?.resources
                ?.getDimensionPixelSize(R.dimen.scheduled_messages_finger_translation_horizontal)
                ?.toFloat() ?: 100f
    }
    private val translateVertical by lazy {
        context?.resources
                ?.getDimensionPixelSize(R.dimen.scheduled_messages_finger_translation_vertical)
                ?.toFloat() ?: 16f
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentScheduledMessagesBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.apply {
            ivSend.setOnClickListener {
                showToast(context, R.string.scheduled_messages_not_here)
            }

            rvMessages.layoutManager = LinearLayoutManager(context)
            rvMessages.adapter = adapter
            rvMessages.addOnScrollListener(AppBarLifter(xviiToolbar))
            adapter.emptyView = rlHint

            ivSend.paint(Munch.color.color)
            rvMessages.applyBottomInsetPadding()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.scheduledMessages
                .observe(viewLifecycleOwner, Observer(this::onScheduledMessagesLoaded))
        viewModel.peersMap
                .observe(viewLifecycleOwner, Observer(adapter::updatePeersMap))
        viewModel.loadScheduledMessages()
    }

    private fun onScheduledMessagesLoaded(messages: List<ScheduledMessage>) {
        adapter.update(messages)
        if (messages.isEmpty()) {
            animateFinger()
        }
    }

    private fun onClicked(scheduledMessage: ScheduledMessage) {
        showConfirm(context, getString(R.string.scheduled_messages_cancel_prompt)) { yes ->
            if (yes) viewModel.cancelScheduledMessage(requireContext(), scheduledMessage)
        }
    }

    private fun animateFinger() = with(binding) {
        ivFinger?.animate()
                ?.scaleX(-SCALE_PRESSED)
                ?.scaleY(SCALE_PRESSED)
                ?.translationX(-translateHorizontal)
                ?.translationY(-translateVertical)
                ?.setDuration(DURATION)
                ?.setListener(EndAnimatorListener {
                    ivFinger?.animate()
                            ?.setStartDelay(DELAY)
                            ?.setDuration(DURATION)
                            ?.translationX(0f)
                            ?.translationY(0f)
                            ?.scaleY(1f)
                            ?.scaleX(-1f)
                            ?.start()
                })
                ?.start()
    }

    companion object {

        private const val SCALE_PRESSED = 0.75f
        private const val DURATION = 800L
        private const val DELAY = 500L

        fun newInstance() = ScheduledMessagesFragment()
    }
}