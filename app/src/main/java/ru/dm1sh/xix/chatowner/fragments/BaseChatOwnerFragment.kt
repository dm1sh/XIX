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

package ru.dm1sh.xix.chatowner.fragments

import android.app.Activity
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.cardview.widget.CardView
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.viewModels
import androidx.viewbinding.ViewBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import ru.dm1sh.xix.R
import android.view.MenuItem
import ru.dm1sh.xix.base.FragmentPlacementActivity.Companion.startFragment
import ru.dm1sh.xix.chats.attachments.attachments.AttachmentsFragment
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chatowner.ChatOwnerViewModel
import ru.dm1sh.xix.chatowner.model.ChatOwner
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.ItemChatOwnerFieldBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.model.attachments.Photo
import ru.dm1sh.xix.photoviewer.ImageViewerActivity
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.XviiFab
import ru.dm1sh.xix.uikit.XviiToolbar
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.copyToClip
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.showToast
import ru.dm1sh.xix.views.XviiSwitch
import ru.dm1sh.xix.uikit.extensions.SimpleBitmapTarget
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.fadeIn
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.uikit.extensions.load
import ru.dm1sh.xix.uikit.extensions.lowerIf
import ru.dm1sh.xix.uikit.extensions.setVisible
import ru.dm1sh.xix.uikit.extensions.show

abstract class BaseChatOwnerFragment<T : ChatOwner, VB : ViewBinding> : BaseFragment<VB>() {

    private var openAvatarWhenLoaded = false

    private val peerId by lazy {
        arguments?.getInt(ARG_PEER_ID) ?: 0
    }
    private var chatOwner: ChatOwner? = null

    protected val viewModel by viewModels<ChatOwnerViewModel>()

    abstract fun getChatOwnerClass(): Class<T>

    abstract fun bindChatOwner(chatOwner: T?)

    abstract fun getBottomPaddableView(): View

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val behavior = BottomSheetBehavior.from(
            view.findViewById<NestedScrollView>(R.id.nsvContent)
        )
        behavior.addBottomSheetCallback(ProfileBottomSheetCallback(activity ?: return))
        view.findViewById<XviiFab>(R.id.fabOpenChat).setOnClickListener {
            chatOwner?.also {
                ChatActivity.launch(context, it)
            }
        }
        view.findViewById<ImageView>(R.id.ivAvatar)?.setOnClickListener(::onAvatarClicked)
        view.findViewById<ImageView>(R.id.ivAvatarHighRes)?.setOnClickListener(::onAvatarClicked)
        //context?.let { RateAlertDialog(it).show() } // TODO: don't need until release
        view.findViewById<ImageView>(R.id.ivBack).apply {
            applyTopInsetMargin()
            setOnClickListener {
                onBackPressed()
            }
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        viewModel.apply {
            chatOwner.observe(::onChatOwnerLoaded)
            photos.observe(::onPhotosLoaded)
            alias.observe(::onAliasLoaded)

            loadChatOwner(peerId, getChatOwnerClass())
            loadAlias(peerId)
        }

        setStatusBarLight(isLight = false)

        getBottomPaddableView().applyBottomInsetMargin()
    }

    @Suppress("UNCHECKED_CAST")
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_attachments) {
            if (peerId != 0) startFragment<AttachmentsFragment>(AttachmentsFragment.createArgs(peerId))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    protected fun getChatOwner(): T? = viewModel.chatOwner.value?.data as? T

    @Suppress("UNCHECKED_CAST")
    private fun onChatOwnerLoaded(data: Wrapper<ChatOwner>) {
        if (data.data != null) {
            binding.root.findViewById<RelativeLayout>(R.id.rlLoader).hide()
            chatOwner = data.data
            chatOwner?.apply {
                binding.root.findViewById<ImageView>(R.id.ivAvatar)?.load(getAvatar())

                val title = getTitle().lowerIf(Prefs.lowerTexts)
                binding.root.findViewById<TextView>(R.id.tvTitle).text = title
                binding.root.findViewById<XviiToolbar>(R.id.xviiToolbar)?.title = title

                context?.also {
                    binding.root.findViewById<TextView>(R.id.tvInfo).text = getInfoText(it)
                    getPrivacyInfo(it).also { privacyInfo ->
                        binding.root.findViewById<ImageView>(R.id.ivWarning).setVisible(privacyInfo != null)
                        binding.root.findViewById<TextView>(R.id.tvPrivacy).setVisible(privacyInfo != null)
                        privacyInfo?.also { binding.root.findViewById<TextView>(R.id.tvPrivacy).text = it }
                    }
                }

                binding.root.findViewById<TextView>(R.id.tvInfo).lowerIf(Prefs.lowerTexts)
                binding.root.findViewById<XviiSwitch>(R.id.swNotifications).isChecked = viewModel.getShowNotifications(getPeerId())
                resetValues()
                bindChatOwner(this as? T)
                if (Prefs.automaticNetwork) viewModel.loadPhotos(getPeerId(), getChatOwnerClass())
            }
        } else {
            showError(context, data.error ?: "")
        }
    }

    private fun onPhotosLoaded(photos: List<Photo>) {
        if (openAvatarWhenLoaded) {
            openAvatarWhenLoaded = false
            if (photos.isNotEmpty()) ImageViewerActivity.viewImages(context, ArrayList(photos))
            return
        }
        if (Prefs.automaticNetwork && photos.isNotEmpty()) {
            binding.root.findViewById<ImageView>(R.id.ivAvatar)?.postDelayed({
                loadHighResWithAnimation(photos[0].getOptimalPhoto()?.url)
            }, 1000L)
        }
    }

    private fun onAliasLoaded(alias: String) {
        binding.root.findViewById<TextView>(R.id.tvAlias).show()
        binding.root.findViewById<TextView>(R.id.tvAlias).text = getString(R.string.aka_prefix, alias)
    }

    private fun onAvatarClicked(v: View) {
        if (!Prefs.automaticNetwork && viewModel.photos.value.isNullOrEmpty()) {
            openAvatarWhenLoaded = true
            viewModel.loadPhotos(peerId, getChatOwnerClass())
            return
        }
        viewModel.photos.value?.also { photos ->
            if (photos.isNotEmpty()) {
                ImageViewerActivity.viewImages(context, ArrayList(photos))
            }
        }
    }

    private fun resetValues() {
        binding.root.findViewById<LinearLayout>(R.id.llContainer).removeAllViews()
    }

    protected fun addValue(
            @DrawableRes icon: Int,
            text: String?,
            onClick: ((String) -> Unit)? = null,
            onLongClick: ((String) -> Unit)? = null
    ) {
        if (text.isNullOrBlank()) return


        val llContainer = binding.root.findViewById<LinearLayout>(R.id.llContainer)
        val itemBinding = ItemChatOwnerFieldBinding.inflate(
            LayoutInflater.from(context),
            binding.root.findViewById<LinearLayout>(R.id.llContainer),
            false
        )

        itemBinding.apply {
            if (icon != 0) {
                ivIcon.setImageResource(icon)
                ivIcon.paint(Munch.color.color)
            }
            tvValue.text = text.toLowerCase()
            onClick?.also {
                rlItem.setOnClickListener { onClick(text) }
            }
            onLongClick?.also {
                rlItem.setOnLongClickListener { onLongClick(text); true }
            }
            llContainer.addView(root)
        }
    }

    protected fun copy(text: String?, title: Int) {
        copyToClip(text ?: return)
        showToast(activity, getString(R.string.copied, getString(title)))
    }

    protected fun goTo(url: String?) {
        BrowsingUtils.openUrl(context, url)
    }

    private fun loadHighResWithAnimation(url: String?) {
        val context = context ?: return
        url ?: return
        SimpleBitmapTarget { bitmap, _ ->
            binding.root.findViewById<ImageView>(R.id.ivAvatarHighRes)?.setImageBitmap(bitmap)
            binding.root.findViewById<ImageView>(R.id.ivAvatarHighRes)?.fadeIn(700L) {
                binding.root.findViewById<ImageView>(R.id.ivAvatar)?.hide()
            }
        }.load(context, url)
    }

    override fun onDestroyView() {
        chatOwner?.getPeerId()?.also { peerId ->
            viewModel.setShowNotifications(peerId, binding.root.findViewById<XviiSwitch>(R.id.swNotifications).isChecked)
        }
        super.onDestroyView()
    }

    companion object {

        const val ARG_PEER_ID = "peerId"
        const val PARALLAX_COEFF = 0.5f
    }

    private inner class ProfileBottomSheetCallback(activity: Activity) : BottomSheetBehavior.BottomSheetCallback() {

        private var toolbarColored = false
        private val imageHeight = resources.getDimensionPixelSize(R.dimen.profile_avatar_height)
        private val screenHeight = activity.let {
            val displayMetrics = DisplayMetrics()
            it.windowManager.defaultDisplay.getMetrics(displayMetrics)
            displayMetrics.heightPixels
        }

        override fun onSlide(p0: View, offset: Float) {
            when {
                offset <= 0f -> return
                offset == 1f -> if (!toolbarColored && shouldColorToolbar()) {
                    toolbarColored = true
                    if (Prefs.isLightTheme) {
                        setStatusBarLight(isLight = true)
                    }
                }
                toolbarColored -> {
                    toolbarColored = false
                    setStatusBarLight(isLight = false)
                }
                else -> {
                    val margin = imageHeight * -offset * PARALLAX_COEFF
                    (binding.root.findViewById<ImageView>(R.id.ivAvatar)?.layoutParams as? CoordinatorLayout.LayoutParams)?.apply {
                        topMargin = margin.toInt()
                        binding.root.findViewById<ImageView>(R.id.ivAvatar)?.layoutParams = this
                    }
                    (binding.root.findViewById<ImageView>(R.id.ivAvatarHighRes)?.layoutParams as? CoordinatorLayout.LayoutParams)?.apply {
                        topMargin = margin.toInt()
                        binding.root.findViewById<ImageView>(R.id.ivAvatarHighRes)?.layoutParams = this
                    }
                }
            }
        }

        override fun onStateChanged(p0: View, state: Int) {

        }

        private fun shouldColorToolbar() = binding.root.findViewById<XviiToolbar>(R.id.xviiToolbar)
                ?.let { (screenHeight - it.height + 92) <= binding.root.findViewById<CardView>(R.id.cvInfo).height } ?: false
    }
}