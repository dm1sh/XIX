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

package ru.dm1sh.xix.wallpost

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chats.attachments.AttachmentsInflater
import ru.dm1sh.xix.databinding.ContentWallPostBinding
import ru.dm1sh.xix.databinding.FragmentWallPostBinding
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.Group
import ru.dm1sh.xix.model.WallPost
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.network.response.WallPostResponse
import ru.dm1sh.xix.report.ReportFragment
import ru.dm1sh.xix.uikit.XviiAvatar
import ru.dm1sh.xix.utils.ApiUtils
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.PermissionHelper
import ru.dm1sh.xix.utils.getTime
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.subscribeSmart
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.uikit.extensions.lowerIf
import ru.dm1sh.xix.uikit.extensions.show
import javax.inject.Inject

class WallPostFragment : BaseFragment<FragmentWallPostBinding>() {

    private val postId by lazy { arguments?.getString(ARG_POST_ID) }
    private lateinit var postResponse: WallPostResponse

    private val attachmentsInflater by lazy {
        AttachmentsInflater(requireContext(), WallPostCallback(requireContext()))
    }

    @Inject
    lateinit var api: ApiService

    @Inject
    lateinit var apiUtils: ApiUtils

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        getWallPostRequest()
        binding.svContent.applyBottomInsetPadding()
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentWallPostBinding.inflate(inflater, container, false)

    override fun getMenu(): Int = R.menu.menu_wall_post

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        R.id.menu_open_url -> {
            BrowsingUtils.openUrl(context, "$WALL_POST_URL$postId")
            true
        }
        R.id.menu_report -> {
            if (::postResponse.isInitialized) {
                postResponse.items.firstOrNull()?.also { wallPost ->
                    val args = ReportFragment.createArgs(wallPost = wallPost)
                    startFragment<ReportFragment>(args)
                }
            }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun getWallPostRequest() = with(binding) {
        loader.show()
        api.getWallPostById(postId ?: "")
                .subscribeSmart({ response ->
                    loader.hide()
                    postResponse = response
                    if (response.items.size > 0) {
                        putViews(WallViewHolder(fillContent(llRoot)), response.items[0])
                    } else {
                        showError(context, getString(R.string.error))
                    }
                }, {
                    showError(context, it)
                })
    }

    private fun putViews(holder: WallViewHolder, post: WallPost, level: Int = 0) {
        val group = getGroup(-post.fromId)
        if (level == 0) {
            binding.apply {
                val tvChatTitle = xviiToolbar.findViewById<TextView>(R.id.tvChatTitle)
                val civAvatar = xviiToolbar.findViewById<XviiAvatar>(R.id.civAvatar)
                val tvSubtitle = xviiToolbar.findViewById<TextView>(R.id.tvSubtitle)

                tvChatTitle.text = group.name
                tvChatTitle.lowerIf(Prefs.lowerTexts)

                civAvatar.load(group.photo100)
                tvSubtitle.text = getTime(post.date, withSeconds = Prefs.showSeconds)
            }
            holder.rlHeader.hide()
        } else {
            holder.tvTitle.text = group.name
            holder.tvTitle.lowerIf(Prefs.lowerTexts)

            holder.civAvatar.load(group.photo100)
            holder.tvDate.text = getTime(post.date, withSeconds = Prefs.showSeconds)
        }
        holder.tvPost.text = post.text
        attachmentsInflater.createViewsFor(post)
                .forEach(holder.llContainer::addView)

        if (post.copyHistory != null && post.copyHistory.size > 0) {
            putViews(WallViewHolder(fillContent(holder.llContainer)), post.copyHistory[0], level + 1)
        }
    }

    private fun getGroup(fromId: Int): Group {
        for (group in postResponse.groups) {
            if (group.id == fromId) {
                return group
            }
        }
        return Group()
    }

    private fun fillContent(root: ViewGroup): ContentWallPostBinding {
        val binding = ContentWallPostBinding.inflate(LayoutInflater.from(context))
        root.addView(binding.root)
        return binding
    }

    companion object {

        const val WALL_POST_URL = "https://vk.com/wall"

        const val ARG_POST_ID = "postId"

        fun newInstance(postId: String): WallPostFragment {
            return WallPostFragment().apply {
                arguments = createArgs(postId)
            }
        }

        fun createArgs(postId: String) = Bundle().apply {
            putString(ARG_POST_ID, postId)
        }
    }

    private inner class WallViewHolder(val binding: ContentWallPostBinding) {

        val rlHeader: RelativeLayout = binding.rlHeader
        val civAvatar: XviiAvatar = binding.civAvatar
        val tvTitle: TextView = binding.tvTitle
        val tvDate: TextView = binding.tvDate
        val tvPost: TextView = binding.tvPost
        val llContainer: LinearLayout = binding.llContainer
    }

    private inner class WallPostCallback(context: Context)
        : AttachmentsInflater.DefaultCallback(context, PermissionHelper(this)) {

        override fun onEncryptedDocClicked(doc: Doc) {
        }

        override fun onVideoClicked(video: Video) {
            context?.also {
                apiUtils.openVideo(it, video)
            }
        }
    }
}