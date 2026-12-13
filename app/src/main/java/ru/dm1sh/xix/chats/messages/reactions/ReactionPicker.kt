package ru.dm1sh.xix.chats.messages.reactions

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.dm1sh.xix.databinding.ItemReactionPickerBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.base.adapters.BaseAdapter
import ru.dm1sh.xix.utils.stylize

private const val SPAN_COUNT = 6
private const val SELECTED_ALPHA = 40

/**
 * @param selectedId reaction to be highlighted, 0 if there is no one
 */
fun createReactionPicker(
        context: Context,
        reactionIds: List<Int>,
        selectedId: Int,
        onPicked: (Int) -> Unit
): AlertDialog {
    val dialog = AlertDialog.Builder(context).create()
    val adapter = ReactionPickerAdapter(context, selectedId) { reactionId ->
        dialog.dismiss()
        onPicked(reactionId)
    }
    adapter.addAll(reactionIds.toMutableList())

    val recyclerView = RecyclerView(context)
    recyclerView.layoutManager = GridLayoutManager(context, SPAN_COUNT)
    recyclerView.adapter = adapter
    dialog.setView(recyclerView)
    dialog.stylize()
    return dialog
}

private class ReactionPickerAdapter(
        context: Context,
        private val selectedId: Int,
        private val onClick: (Int) -> Unit
) : BaseAdapter<Int, ReactionPickerAdapter.ReactionViewHolder>(context) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            ReactionViewHolder(ItemReactionPickerBinding.inflate(inflater, parent, false))

    override fun onBindViewHolder(holder: ReactionViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ReactionViewHolder(
            private val binding: ItemReactionPickerBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(reactionId: Int) {
            with(binding) {
                // picker is opened by user, so images are allowed to be loaded
                ivReaction.load(ReactionAssets.getUrl(reactionId), placeholder = false, explicit = true)
                ivReaction.background = when (reactionId) {
                    selectedId -> GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Munch.color.color(SELECTED_ALPHA))
                    }
                    else -> null
                }
                flBack.setOnClickListener { onClick(reactionId) }
            }
        }
    }
}
