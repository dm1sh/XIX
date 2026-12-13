package ru.dm1sh.xix.model.messages

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class Reaction(

        @SerializedName("reaction_id")
        val reactionId: Int = 0,

        @SerializedName("count")
        val count: Int = 0,

        /**
         * vk doesn't send all the users when there are a lot of them
         */
        @SerializedName("user_ids")
        val userIds: List<Int>? = null
) : Parcelable

/**
 * applies the change of own reaction to counters of the message.
 * 0 stands for no reaction
 */
fun List<Reaction>.withOwnReaction(oldReactionId: Int, newReactionId: Int, userId: Int): ArrayList<Reaction> {
    val result = ArrayList<Reaction>(size + 1)
    if (oldReactionId == newReactionId) {
        result.addAll(this)
        return result
    }

    var added = newReactionId == 0
    forEach { reaction ->
        when (reaction.reactionId) {
            oldReactionId -> if (reaction.count > 1) {
                result.add(reaction.copy(
                        count = reaction.count - 1,
                        userIds = reaction.userIds?.minus(userId)
                ))
            }
            newReactionId -> {
                added = true
                result.add(reaction.copy(
                        count = reaction.count + 1,
                        userIds = reaction.userIds.orEmpty().minus(userId).plus(userId)
                ))
            }
            else -> result.add(reaction)
        }
    }
    if (!added) {
        result.add(Reaction(newReactionId, 1, listOf(userId)))
    }
    return result
}
