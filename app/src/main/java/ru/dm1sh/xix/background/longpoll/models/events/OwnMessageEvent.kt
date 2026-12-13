package ru.dm1sh.xix.background.longpoll.models.events

/**
 * is not sent by long poll: the app publishes it after loading own message
 * that was sent or edited, so dialogs are up to date even if long poll is not running
 *
 * @param text the text as dialogs show it
 */
class OwnMessageEvent(
        val id: Int,
        val peerId: Int,
        val timeStamp: Int,
        val text: String,
        val isEdited: Boolean
) : BaseLongPollEvent() {

    override fun getType() = TYPE_OWN_MESSAGE
}
