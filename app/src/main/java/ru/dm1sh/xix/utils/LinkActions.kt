package ru.dm1sh.xix.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AlertDialog
import ru.dm1sh.xix.R

/** Actions for the exact link selected by the user. */
fun showLinkActions(context: Context?, url: String?, onGoToMessage: (() -> Unit)? = null) {
    if (context == null || url.isNullOrBlank()) return
    val actions = arrayListOf(R.string.copy, R.string.share, R.string.open_in_browser)
    if (onGoToMessage != null) actions.add(R.string.go_to_message)
    val labels = actions.map(context::getString).toTypedArray()
    AlertDialog.Builder(context).setTitle(url).setItems(labels) { _, which ->
        when (actions[which]) {
            R.string.copy -> copyToClip(url)
            R.string.share -> {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
                try { context.startActivity(Intent.createChooser(send, context.getString(R.string.share))) }
                catch (e: Exception) { showError(context, e.message) }
            }
            R.string.open_in_browser -> {
                val address = if (url.startsWith("http://", true) || url.startsWith("https://", true)) url else "https://$url"
                try {
                    val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
                    browser.data = Uri.parse(address)
                    context.startActivity(browser)
                } catch (e: Exception) {
                    showError(context, e.message)
                }
            }
            R.string.go_to_message -> onGoToMessage?.invoke()
        }
    }.create().also { it.show(); it.stylize() }
}
