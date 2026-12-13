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

package ru.dm1sh.xix.features.general

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import androidx.fragment.app.viewModels
import ru.dm1sh.xix.R
import ru.dm1sh.xix.background.longpoll.services.NotificationService
import ru.dm1sh.xix.utils.startNotificationService
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentGeneralBinding
import ru.dm1sh.xix.downloads.Downloads
import ru.dm1sh.xix.downloads.DownloadsFolderActivity
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.utils.getSize
import ru.dm1sh.xix.utils.showToast
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.setVisible

/**
 * Created by root on 2/2/17.
 */

class GeneralFragment : BaseFragment<FragmentGeneralBinding>() {

    private val viewModel by viewModels<GeneralViewModel>()

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentGeneralBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initSwitches()
        binding.apply {
            btnClearCache.setOnClickListener {
                viewModel.clearCache()
            }
            btnRefreshStickers.setOnClickListener {
                viewModel.refreshStickers()
            }
            btnDownloadsFolder.setOnClickListener {
                DownloadsFolderActivity.launch(requireContext())
            }
            svContent.applyBottomInsetPadding()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.calculateCacheSize()

        viewModel.cacheSize.observe(viewLifecycleOwner) { size ->
            context?.resources?.also {
                binding.tvCacheSize.text = getString(R.string.cache_size, getSize(it, size.toInt()))
            }
        }
        viewModel.stickersRefreshing.observe(viewLifecycleOwner) { loading ->
            binding.btnRefreshStickers.setVisible(!loading)
            if (!loading) {
                showToast(context, R.string.stickers_refreshed)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // the folder may have been changed in the system picker
        val folder = Downloads.getFolderName(requireContext())
                ?: getString(R.string.downloads_folder_not_chosen)
        binding.tvDownloadsFolder.text = getString(R.string.downloads_folder, folder)
    }

    private fun initSwitches() {
        binding.apply {
            switchAutomaticNetwork.isChecked = Prefs.automaticNetwork
            switchAutomaticNetwork.onCheckedListener = CompoundButton.OnCheckedChangeListener { _, enabled ->
                Prefs.automaticNetwork = enabled
                context?.let { if (enabled) startNotificationService(it) else NotificationService.stop(it) }
            }
            switchOffline.isChecked = Prefs.beOffline
            switchOnline.isChecked = Prefs.beOnline
            switchHideStatus.isChecked = Prefs.hideStatus
            switchRead.isChecked = Prefs.markAsRead
            switchTyping.isChecked = Prefs.showTyping
            switchSendByEnter.isChecked = Prefs.sendByEnter
            switchStickerSuggestions.isChecked = Prefs.stickerSuggestions
            switchExactSuggestions.isChecked = Prefs.exactSuggestions
            switchSwipeToBack.isChecked = Prefs.enableSwipeToBack
            switchStoreKeys.isChecked = Prefs.storeCustomKeys
            switchLiftKeyboard.isChecked = Prefs.liftKeyboard
            switchSuggestPeople.isChecked = Prefs.suggestPeople
            tvStealthCommonHint.setVisible(Prefs.beOffline)

            switchOffline.onCheckedListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
                if (isChecked) switchOnline.isChecked = false
                tvStealthCommonHint.setVisible(isChecked)
            }
            switchOnline.onCheckedListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
                if (isChecked) switchOffline.isChecked = false
            }
            switchHideStatus.onCheckedListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
                viewModel.setHideMyStatus(isChecked)
            }
            switchStickerSuggestions.onCheckedListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
                switchExactSuggestions.setVisible(isChecked)
            }
        }
    }

    private fun saveSwitches() {
        binding.apply {
            Prefs.beOffline = switchOffline.isChecked
            Prefs.beOnline = switchOnline.isChecked
            Prefs.hideStatus = switchHideStatus.isChecked
            Prefs.markAsRead = switchRead.isChecked
            Prefs.showTyping = switchTyping.isChecked
            Prefs.sendByEnter = switchSendByEnter.isChecked
            Prefs.stickerSuggestions = switchStickerSuggestions.isChecked
            Prefs.exactSuggestions = switchExactSuggestions.isChecked
            Prefs.enableSwipeToBack = switchSwipeToBack.isChecked
            Prefs.storeCustomKeys = switchStoreKeys.isChecked
            Prefs.liftKeyboard = switchLiftKeyboard.isChecked
            Prefs.suggestPeople = switchSuggestPeople.isChecked
        }
    }

    override fun onStop() {
        super.onStop()
        saveSwitches()
    }

    companion object {

        fun newInstance() = GeneralFragment()
    }
}
