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

package ru.dm1sh.xix.chats.attachments.photos

import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.chats.attachments.base.BaseAttachFragment
import ru.dm1sh.xix.databinding.ItemPhotoAttachmentBinding
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.model.attachments.Photo
import ru.dm1sh.xix.uikit.extensions.setVisible
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.subjects.PublishSubject

class PhotoAttachFragment : BaseAttachFragment<Photo, ItemPhotoAttachmentBinding>() {

    override val adapter by lazy {
        PhotoAttachmentsAdapter(requireContext(), viewModel::loadAttach) {}
    }

    override fun getLayoutManager() = GridLayoutManager(context, SPAN_COUNT)

    override fun getViewModelClass() = PhotoAttachViewModel::class.java

    override fun inject() {
        App.appComponent?.inject(this)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter.multiSelectMode = true
        adapter.multiListener = binding.fabDone::setVisible
        binding.fabDone.setOnClickListener {
            selectedSubject.onNext(adapter.multiSelect.map { Attachment(it) })
            adapter.clearMultiSelect()
        }
    }

    companion object {
        const val SPAN_COUNT = 4

        private val disposables = CompositeDisposable()
        private val selectedSubject = PublishSubject.create<List<Attachment>>()

        fun newInstance(onSelected: (List<Attachment>) -> Unit): PhotoAttachFragment {
            selectedSubject.subscribe(onSelected).let { disposables.add(it) }
            return PhotoAttachFragment()
        }

        fun clear() {
            disposables.clear()
        }
    }
}