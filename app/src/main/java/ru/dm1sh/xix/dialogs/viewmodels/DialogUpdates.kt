package ru.dm1sh.xix.dialogs.viewmodels

import ru.dm1sh.xix.background.longpoll.models.events.OwnMessageEvent
import ru.dm1sh.xix.data.dialogs.Dialog

/**
 * @return false if the dialog already shows a newer message and is left as is
 */
internal fun Dialog.showOwnMessage(event: OwnMessageEvent): Boolean {
    when {
        event.id > messageId -> {
            messageId = event.id
            text = event.text
            timeStamp = event.timeStamp
            isOut = true
            isRead = false
        }
        event.id == messageId -> text = event.text
        else -> return false
    }
    return true
}

/**
 * @return false if the edited message is not the one the dialog shows
 */
internal fun Dialog.showEditedMessage(editedMessageId: Int, editedText: String): Boolean {
    if (editedMessageId != messageId) return false

    text = editedText
    return true
}
