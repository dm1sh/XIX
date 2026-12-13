package ru.dm1sh.xix.background.longpoll.models.events

import ru.dm1sh.xix.model.messages.Reaction

/**
 * reactions of the message have changed
 *
 * @param ownReactionId reaction of the current user: 0 if it was removed,
 * null if this event doesn't tell anything about it
 */
class ReactionsEvent(
        val peerId: Int,
        val cmid: Int,
        val ownReactionId: Int?,
        val reactions: List<Reaction>
) : BaseLongPollEvent() {

    override fun getType() = TYPE_REACTIONS

    companion object {

        private const val ACTION_OWN_SET = 1
        private const val ACTION_OWN_REMOVED = 3

        /**
         * [601, action, peerId, cmid, (own reaction id if action is 1), reactionsCount, ...blocks]
         * each block is [length, reactionId, count, usersCount, ...userIds],
         * where length doesn't count itself. something may follow the blocks
         */
        fun parse(update: List<Any>): ReactionsEvent? {
            val values = update.takeWhile { it is Number }.map { (it as Number).toInt() }
            if (values.size < 5) return null

            val action = values[1]
            var pos = 4
            val ownReactionId = when (action) {
                ACTION_OWN_SET -> values[pos++]
                ACTION_OWN_REMOVED -> 0
                else -> null
            }
            val reactionsCount = values.getOrNull(pos++) ?: return null
            if (reactionsCount < 0) return null

            val reactions = arrayListOf<Reaction>()
            repeat(reactionsCount) {
                val length = values.getOrNull(pos) ?: return null
                if (length < 3 || pos + length >= values.size) return null

                reactions.add(Reaction(
                        reactionId = values[pos + 1],
                        count = values[pos + 2],
                        userIds = values.subList(pos + 4, pos + length + 1).toList()
                ))
                pos += length + 1
            }
            return ReactionsEvent(values[2], values[3], ownReactionId, reactions)
        }
    }
}
