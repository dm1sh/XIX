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

package ru.dm1sh.xix.egg

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentEggBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetMargin
import ru.dm1sh.xix.uikit.extensions.show

/**
 * Created by chuck palahniuk on 8/18/17.
 */

class EggFragment : BaseFragment<FragmentEggBinding>() {

    private val egg by lazy {
        arguments?.getSerializable(ARG_EGG) as? Egg
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentEggBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        when (val egg = egg ?: Egg.getRandomEgg()) {
            is Egg.ImageEgg -> {
                binding.ivImage.load(egg.imageUrl, placeholder = false) {
                    fitCenter()
                }
            }
            is Egg.ImageAndTextEgg -> {
                binding.apply {
                    ivImage.load(egg.imageUrl, placeholder = false) {
                        centerCrop()
                    }
                    tvText.applyBottomInsetMargin()
                    tvText.show()
                    tvText.setText(egg.textRes)
                }
            }
        }
    }

    companion object {

        private const val ARG_EGG = "egg"

        fun createArgs(egg: Egg) = Bundle().apply {
            putSerializable(ARG_EGG, egg)
        }
    }
}