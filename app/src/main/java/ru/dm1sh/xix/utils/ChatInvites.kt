package ru.dm1sh.xix.utils

import android.app.Dialog
import android.content.Context
import android.text.Spannable
import android.text.style.URLSpan
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.network.response.ChatPreview
import ru.dm1sh.xix.views.LoadingDialog

private const val CHAT_PEER_OFFSET = 2000000000

private val CHAT_INVITE_REGEX = Regex(
        "^(?:https?://)?(?:www\\.|m\\.)?vk\\.(?:me|com|ru)/join/[^\\s/?#][^\\s?#]*(?:[?#]\\S*)?$",
        RegexOption.IGNORE_CASE
)

/**
 * @return if [url] invites to a chat, like https://vk.me/join/AJQ1d7mKlA==
 */
fun isChatInvite(url: String?): Boolean = url != null && CHAT_INVITE_REGEX.matches(url.trim())

fun chatIdToPeerId(chatId: Int): Int = CHAT_PEER_OFFSET + chatId

/**
 * lets the user choose between joining the chat and the way links are usually opened
 */
fun showChatInviteActions(context: Context?, url: String?, onOpenInBrowser: () -> Unit) {
    if (context == null || url.isNullOrBlank()) return
    val actions = listOf(R.string.join_chat, R.string.open_in_browser)
    val labels = actions.map(context::getString).toTypedArray()
    AlertDialog.Builder(context).setTitle(url.trim()).setItems(labels) { _, which ->
        when (actions[which]) {
            R.string.join_chat -> joinChat(context, url.trim())
            R.string.open_in_browser -> onOpenInBrowser()
        }
    }.create().also { it.show(); it.stylize() }
}

/**
 * makes invite links of already set text of [textView] offer joining the chat
 */
fun wrapChatInvites(textView: TextView) {
    val text = textView.text as? Spannable ?: return
    text.getSpans(0, text.length, URLSpan::class.java)
            .filter { it !is ChatInviteSpan && isChatInvite(it.url) }
            .forEach { span ->
                val start = text.getSpanStart(span)
                val end = text.getSpanEnd(span)
                val flags = text.getSpanFlags(span)
                text.removeSpan(span)
                text.setSpan(ChatInviteSpan(span.url), start, end, flags)
            }
}

private class ChatInviteSpan(url: String) : URLSpan(url) {

    override fun onClick(widget: View) {
        showChatInviteActions(widget.context, url) {
            try {
                super.onClick(widget)
            } catch (e: Exception) {
                showError(widget.context, e.message)
            }
        }
    }
}

private fun joinChat(context: Context, url: String) {
    val api = App.appComponent?.apiService() ?: return
    val loadingDialog = LoadingDialog(context)
    loadingDialog.show()

    val onError = { error: String ->
        loadingDialog.dismissSafely()
        showError(context, error)
    }
    api.getChatPreview(url)
            .subscribeSmart({ response ->
                val preview = response.preview
                if (preview != null && preview.isJoined && preview.localId != 0) {
                    loadingDialog.dismissSafely()
                    openChat(context, preview.localId, preview)
                } else {
                    api.joinChatByInviteLink(url)
                            .subscribeSmart({ joined ->
                                loadingDialog.dismissSafely()
                                openChat(context, joined.chatId, preview)
                            }, onError)
                }
            }, onError)
}

private fun openChat(context: Context, chatId: Int, preview: ChatPreview?) {
    if (chatId == 0) {
        showError(context, R.string.error)
        return
    }
    val title = preview?.title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.conversation)
    ChatActivity.launch(context, chatIdToPeerId(chatId), title, preview?.photo?.photo100?.takeIf { it.isNotBlank() })
}

private fun Dialog.dismissSafely() {
    try {
        if (isShowing) dismiss()
    } catch (e: Exception) {
        // the window is already gone
    }
}
