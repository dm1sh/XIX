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

package ru.dm1sh.xix.web

import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.ActivityGifViewerBinding
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.utils.ApiUtils
import ru.dm1sh.xix.utils.DownloadUtils
import ru.dm1sh.xix.utils.PermissionHelper
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.applyTopInsetPadding
import ru.dm1sh.xix.uikit.extensions.toggle
import ru.dm1sh.xix.uikit.utils.GlideApp
import java.io.File
import javax.inject.Inject

class GifViewerFragment : BaseFragment<ActivityGifViewerBinding>() {

    private val doc by lazy {
        requireArguments().getParcelable<Doc>(ARG_DOC)
    }

    private val permissionHelper by lazy {
        PermissionHelper(this)
    }

    @Inject
    lateinit var apiUtils: ApiUtils

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        ActivityGifViewerBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        val doc = doc ?: return
        val url = doc.url ?: return

        binding.apply {
            tvTitle.text = doc.title
            ivGif.setOnClickListener {
                rlControls.toggle()
            }

            btnSaveToDocs.setOnClickListener {
                apiUtils.saveDoc(requireContext(), doc.ownerId, doc.id, doc.accessKey ?: "")
            }
            btnDownload.setOnClickListener {
                permissionHelper.doOrRequest(
                    arrayOf(PermissionHelper.WRITE_STORAGE, PermissionHelper.READ_STORAGE),
                    R.string.no_access_to_storage,
                    R.string.need_access_to_storage
                ) {
                    val fileName = "${doc.title}_${doc.id}.${doc.ext}"
                    val file = File(SAVE_FILE, fileName)
                    DownloadUtils.download(requireContext(), file, url)
                }
            }
            ivBack.setOnClickListener { onBackPressed() }

            GlideApp.with(ivGif)
                .load(url)
                .into(ivGif)

            setStatusBarLight(isLight = false)
            rlTop.applyTopInsetPadding()
            rlBottom.applyBottomInsetPadding()
        }
    }

    companion object {

        private const val SAVE_DIR = "vk"
        private val SAVE_FILE = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), SAVE_DIR)

        private const val ARG_DOC = "doc"

        fun createArgs(doc: Doc) = Bundle().apply {
            putParcelable(ARG_DOC, doc)
        }
    }
}