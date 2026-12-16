package ru.dm1sh.xix.downloads

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import ru.dm1sh.xix.R
import ru.dm1sh.xix.uikit.utils.SizeUtils

/**
 * shows progress of the download of a file as an outline of the circle the view takes.
 * nothing is drawn while the file is not being downloaded
 */
class DownloadProgressView(context: Context, attributeSet: AttributeSet) : View(context, attributeSet) {

    /**
     * address of the file to show the progress for
     */
    var url: String? = null
        set(value) {
            field = value
            key = value?.let(Downloads::getKey)
            invalidate()
        }

    private var key: String? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = SizeUtils.pxFromDp(context, STROKE_WIDTH).toFloat()
        color = ContextCompat.getColor(context, R.color.icons)
    }
    private val circle = RectF()

    private val progressListener: (String) -> Unit = { changedKey ->
        if (changedKey == key) invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        Downloads.addProgressListener(progressListener)
        invalidate()
    }

    override fun onDetachedFromWindow() {
        Downloads.removeProgressListener(progressListener)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // the outline is inside the circle and touches its edge
        val inset = paint.strokeWidth / 2
        circle.set(inset, inset, w - inset, h - inset)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val progress = key?.let(Downloads::getProgress) ?: return

        paint.alpha = REMAINING_ALPHA
        canvas.drawOval(circle, paint)
        paint.alpha = DONE_ALPHA
        if (progress == Downloads.PROGRESS_UNKNOWN) {
            val turn = SystemClock.uptimeMillis() % TURN_DURATION * FULL_ANGLE / TURN_DURATION
            canvas.drawArc(circle, START_ANGLE + turn, UNKNOWN_ANGLE, false, paint)
            postInvalidateOnAnimation()
        } else {
            canvas.drawArc(circle, START_ANGLE, progress * FULL_ANGLE / 100, false, paint)
        }
    }

    companion object {

        private const val STROKE_WIDTH = 3

        private const val REMAINING_ALPHA = 80
        private const val DONE_ALPHA = 255

        private const val START_ANGLE = -90f
        private const val FULL_ANGLE = 360f
        private const val UNKNOWN_ANGLE = 90f
        private const val TURN_DURATION = 1200L
    }
}
