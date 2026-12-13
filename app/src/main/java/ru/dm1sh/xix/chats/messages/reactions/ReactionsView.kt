package ru.dm1sh.xix.chats.messages.reactions

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import ru.dm1sh.xix.R
import ru.dm1sh.xix.databinding.ItemReactionBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.messages.Reaction
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.extensions.setVisible
import kotlin.math.max
import kotlin.math.min

/**
 * reactions of the message: wraps them to the next row when there is no space
 */
class ReactionsView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    private val inflater = LayoutInflater.from(context)

    private val maxWidth = resources.getDimensionPixelSize(R.dimen.chat_message_max_width)
    private val spacing = resources.getDimensionPixelSize(R.dimen.chat_reaction_spacing)
    private val radius = resources.getDimensionPixelSize(R.dimen.chat_reaction_height) / 2f

    private val usualColor = ContextCompat.getColor(context, R.color.message_background_gray)
    private val ownColor = Munch.color.color(OWN_REACTION_ALPHA)

    /**
     * rows stick to the end. for outgoing messages
     */
    var alignEnd = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    fun bind(
            reactions: List<Reaction>,
            ownReactionId: Int,
            onClick: (Int) -> Unit,
            onLongClick: () -> Boolean
    ) {
        setVisible(reactions.isNotEmpty())
        while (childCount > reactions.size) {
            removeViewAt(childCount - 1)
        }
        while (childCount < reactions.size) {
            addView(inflater.inflate(R.layout.item_reaction, this, false))
        }
        reactions.forEachIndexed { index, reaction ->
            bindReaction(ItemReactionBinding.bind(getChildAt(index)), reaction, reaction.reactionId == ownReactionId)
            getChildAt(index).apply {
                setOnClickListener { onClick(reaction.reactionId) }
                setOnLongClickListener { onLongClick() }
            }
        }
    }

    private fun bindReaction(binding: ItemReactionBinding, reaction: Reaction, isOwn: Boolean) {
        with(binding) {
            tvCount.text = reaction.count.toString()

            val background = llReaction.background as? GradientDrawable
                    ?: GradientDrawable().also { llReaction.background = it }
            background.cornerRadius = radius
            background.setColor(if (isOwn) ownColor else usualColor)

            val url = ReactionAssets.getUrl(reaction.reactionId)
            if (url == null) {
                Glide.with(ivReaction).clear(ivReaction)
                ivReaction.setImageResource(R.drawable.ic_emoji_recent)
            } else {
                // without automatic updates only already downloaded images are shown
                ivReaction.load(url, placeholder = false, explicit = true) {
                    onlyRetrieveFromCache(!Prefs.automaticNetwork)
                            .error(R.drawable.ic_emoji_recent)
                }
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val horizontalPadding = paddingLeft + paddingRight
        val availableWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> min(widthSize, maxWidth)
            else -> maxWidth
        } - horizontalPadding

        val childWidthSpec = MeasureSpec.makeMeasureSpec(
                max(availableWidth, 0) + horizontalPadding, MeasureSpec.AT_MOST)
        val childHeightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        for (i in 0 until childCount) {
            measureChild(getChildAt(i), childWidthSpec, childHeightSpec)
        }

        val rows = getRows(availableWidth)
        val contentWidth = rows.maxOfOrNull { it.width } ?: 0
        val contentHeight = rows.sumOf { it.height } + spacing * max(rows.size - 1, 0)

        val width = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            else -> contentWidth + horizontalPadding
        }
        val height = resolveSize(contentHeight + paddingTop + paddingBottom, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val availableWidth = r - l - paddingLeft - paddingRight
        var top = paddingTop
        getRows(availableWidth).forEach { row ->
            var left = when {
                alignEnd -> r - l - paddingRight - row.width
                else -> paddingLeft
            }
            row.views.forEach { child ->
                child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
                left += child.measuredWidth + spacing
            }
            top += row.height + spacing
        }
    }

    /**
     * splits already measured children into rows not wider than [availableWidth]
     */
    private fun getRows(availableWidth: Int): List<Row> {
        val rows = arrayListOf<Row>()
        var row = Row()
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue

            if (row.views.isNotEmpty() && row.width + spacing + child.measuredWidth > availableWidth) {
                rows.add(row)
                row = Row()
            }
            if (row.views.isNotEmpty()) {
                row.width += spacing
            }
            row.width += child.measuredWidth
            row.height = max(row.height, child.measuredHeight)
            row.views.add(child)
        }
        if (row.views.isNotEmpty()) {
            rows.add(row)
        }
        return rows
    }

    private class Row {
        val views = arrayListOf<View>()
        var width = 0
        var height = 0
    }

    companion object {
        private const val OWN_REACTION_ALPHA = 40
    }
}
