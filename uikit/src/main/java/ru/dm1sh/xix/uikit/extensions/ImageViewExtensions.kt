/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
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

package ru.dm1sh.xix.uikit.extensions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import ru.dm1sh.xix.uikit.utils.AvatarUrls
import ru.dm1sh.xix.uikit.utils.GlideApp


fun ImageView.load(
        url: String?,
        stubColorUrl: String,
        placeholderColor: Int,
        placeholder: Boolean = true,
        block: RequestBuilder<Drawable>.() -> RequestBuilder<Drawable> = { this }
) {
    val urlOrStub = when {
        url.isNullOrBlank() -> stubColorUrl
        else -> url
    }
    if (context.isValidForGlide()) {
        val requests = GlideApp.with(this)
        requests.load(urlOrStub)
                .block()
                .withFallbacks(urlOrStub) { requests.load(it).block() }
                .into(this)
    }
}

fun SimpleBitmapTarget.load(
        context: Context,
        url: String,
        block: RequestBuilder<Bitmap>.() -> RequestBuilder<Bitmap> = { this }
) {
    val requests = GlideApp.with(context)
    requests.asBitmap()
            .load(url)
            .block()
            .withFallbacks(url) { requests.asBitmap().load(it).block() }
            .into(this)
}

/**
 * makes the request try the other sizes of the picture if the one from [url] can't be loaded
 */
private fun <T> RequestBuilder<T>.withFallbacks(
        url: String,
        createRequest: (String) -> RequestBuilder<T>
): RequestBuilder<T> {
    val fallback = AvatarUrls.getFallbacks(url)
            .foldRight(null as RequestBuilder<T>?) { fallbackUrl, next ->
                createRequest(fallbackUrl).let { if (next != null) it.error(next) else it }
            }
    return if (fallback != null) error(fallback) else this
}

open class SimpleBitmapTarget(
        val tag: String = "bitmap target",
        private val result: (Bitmap?, Exception?) -> Unit
) : CustomTarget<Bitmap>() {

    override fun onLoadFailed(errorDrawable: Drawable?) {
        super.onLoadFailed(errorDrawable)
        result(null, Exception())
    }

    override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
        result(resource, null)
    }

    override fun onLoadCleared(placeholder: Drawable?) {
    }
}