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

package ru.dm1sh.xix.dialogs.adapters

import android.content.Context
import android.text.Html
import android.text.SpannableStringBuilder
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseReachAdapter
import ru.dm1sh.xix.databinding.ItemDialogBinding
import ru.dm1sh.xix.extensions.getInitials
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.EmojiHelper
import ru.dm1sh.xix.utils.getTime
import ru.dm1sh.xix.utils.wrapMentions
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.uikit.extensions.lowerIf
import ru.dm1sh.xix.uikit.extensions.setVisible
import ru.dm1sh.xix.uikit.extensions.setVisibleWithInvis

class DialogsAdapter(
        context: Context,
        loader: (Int) -> Unit,
        private val onClick: (Dialog) -> Unit,
        private val onLongClick: (Dialog) -> Unit
) : BaseReachAdapter<Dialog, DialogsAdapter.DialogViewHolder>(context, loader) {

    var typingPeerIds: Set<Int> = emptySet()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var firstItemPadding = 0

    override fun createStubLoadItem() = Dialog(
        0, 0, "", null, "", 0,
        false, true, 0, false, false,
        false, null
    )

    override fun createHolder(parent: ViewGroup, viewType: Int)
            = DialogViewHolder(ItemDialogBinding.inflate(inflater, parent, false))

    override fun bind(holder: DialogViewHolder, item: Dialog) {
        holder.bind(item, items[0] == item)
    }

    inner class DialogViewHolder(private val binding: ItemDialogBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(dialog: Dialog, isFirst: Boolean) {
            with(binding) {
                val topPadding = if (isFirst) firstItemPadding else 0
                root.setPadding(0, topPadding, 0, 0)

                civPhoto.load(dialog.photo, dialog.aliasOrTitle.getInitials(), id = dialog.peerId)

                tvTitle.text = dialog.aliasOrTitle
                tvTitle.lowerIf(Prefs.lowerTexts)
                tvBody.text = if (EmojiHelper.hasEmojis(dialog.text)) {
                    EmojiHelper.getEmojied(
                            context,
                            dialog.text,
                            Html.fromHtml(getMessageBody(context, dialog)) as SpannableStringBuilder
                    )
                } else {
                    Html.fromHtml(getMessageBody(context, dialog))
                }

                val isTyping = dialog.peerId in typingPeerIds
                typingView.setVisible(isTyping)
                tvYou.setVisibleWithInvis(!isTyping)
                tvBody.setVisibleWithInvis(!isTyping)

                tvDate.text = getTime(dialog.timeStamp, shortened = true, withSeconds = Prefs.showSeconds)

                ivMute.setVisible(dialog.isMute)
                tvYou.setVisible(dialog.isOut && !isTyping)
                ivPinned.setVisible(dialog.isPinned)
                ivOnlineDot.setVisible(dialog.isOnline)
                ivUnreadDotOut.setVisible(!dialog.isRead && dialog.isOut)
                rlUnreadCount.setVisible(!dialog.isRead && !dialog.isOut && dialog.unreadCount > 0)

                if (dialog.unreadCount != 0) {
                    val unread = if (dialog.unreadCount > 99) {
                        context.getString(R.string.unread100)
                    } else {
                        dialog.unreadCount.toString()
                    }
                    tvUnreadCount.text = unread
                }

                ivOnlineDot.paint(Munch.color.color)
                ivUnreadDotOut.paint(Munch.color.color)
                rlUnreadCount.background.paint(Munch.color.color)
                rlItemContainer.setOnClickListener {
                    items.getOrNull(adapterPosition)?.also(onClick)
                }
                rlItemContainer.setOnLongClickListener {
                    items.getOrNull(adapterPosition)?.also(onLongClick)
                    true
                }
            }
        }

        private fun getMessageBody(context: Context, dialog: Dialog): String {
            if (dialog.text.isNotEmpty()) {
                return wrapMentions(context, dialog.text).toString()
            }
            return context.getString(R.string.error_message)
        }
    }
}
