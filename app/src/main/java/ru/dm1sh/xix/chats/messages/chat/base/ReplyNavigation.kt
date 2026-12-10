package ru.dm1sh.xix.chats.messages.chat.base

/** A reply with no peer is understood as belonging to the current conversation. */
internal fun replyTargetId(currentPeer: Int, messageId: Int, replyPeer: Int): Long? =
    messageId.takeIf { it > 0 && (replyPeer == 0 || replyPeer == currentPeer) }?.toLong()
