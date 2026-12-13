package ru.dm1sh.xix.chats.messages.reactions

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dm1sh.xix.background.longpoll.models.events.BaseLongPollEvent
import ru.dm1sh.xix.background.longpoll.models.events.ReactionsEvent
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.model.messages.Reaction
import ru.dm1sh.xix.model.messages.withOwnReaction
import ru.dm1sh.xix.network.response.BaseResponse
import ru.dm1sh.xix.network.response.ReactionsAssetsResponse

class ReactionsTest {

    @Test fun parsesEventOfOwnReaction() {
        val event = ReactionsEvent.parse(update(601, 1, 2000000153, 1841767, 2, 4,
                5, 4, 2, 2, 443182555, 63518289,
                4, 32, 1, 1, 138269465,
                6, 2, 3, 3, 131819250, 172894294, 647599618,
                4, 15, 1, 1, 355807901))!!
        assertEquals(BaseLongPollEvent.TYPE_REACTIONS, event.getType())
        assertEquals(2000000153, event.peerId)
        assertEquals(1841767, event.cmid)
        assertEquals(2, event.ownReactionId)
        assertEquals(listOf(4, 32, 2, 15), event.reactions.map { it.reactionId })
        assertEquals(listOf(2, 1, 3, 1), event.reactions.map { it.count })
        assertEquals(listOf(443182555, 63518289), event.reactions[0].userIds)
        assertEquals(listOf(131819250, 172894294, 647599618), event.reactions[2].userIds)
    }

    @Test fun parsesEventOfSomeoneElseReaction() {
        val event = ReactionsEvent.parse(update(601, 2, 2000000153, 1841767, 5,
                3, 2, 3, 0,
                3, 4, 2, 0,
                3, 5, 1, 0,
                3, 6, 1, 0,
                3, 15, 1, 0,
                0, 6))!!
        assertNull(event.ownReactionId)
        assertEquals(listOf(2, 4, 5, 6, 15), event.reactions.map { it.reactionId })
        assertEquals(listOf(3, 2, 1, 1, 1), event.reactions.map { it.count })
        assertTrue(event.reactions.all { it.userIds!!.isEmpty() })
    }

    @Test fun parsesEventOfRemovedReactions() {
        val own = ReactionsEvent.parse(update(601, 3, 42, 7, 0))!!
        assertEquals(0, own.ownReactionId)
        assertTrue(own.reactions.isEmpty())

        val someoneElse = ReactionsEvent.parse(update(601, 4, 42, 7, 1, 4, 3, 1, 1, 8))!!
        assertNull(someoneElse.ownReactionId)
        assertEquals(listOf(Reaction(3, 1, listOf(8))), someoneElse.reactions)
    }

    @Test fun ignoresNonNumericTailOfEvent() {
        val update = update(601, 2, 42, 7, 1, 3, 2, 1, 0) + listOf<Any>(mapOf("x" to 1.0))
        val event = ReactionsEvent.parse(update)!!
        assertEquals(listOf(Reaction(2, 1, emptyList())), event.reactions)
    }

    @Test fun malformedEventIsDropped() {
        assertNull(ReactionsEvent.parse(update(601, 2, 42)))
        assertNull(ReactionsEvent.parse(update(601, 1, 42, 7, 2)))
        assertNull(ReactionsEvent.parse(update(601, 2, 42, 7, -1)))
        // block is longer than the event
        assertNull(ReactionsEvent.parse(update(601, 2, 42, 7, 1, 5, 2, 2, 2, 8)))
        // less blocks than promised
        assertNull(ReactionsEvent.parse(update(601, 2, 42, 7, 2, 3, 2, 1, 0)))
        // block can't be shorter than its header
        assertNull(ReactionsEvent.parse(update(601, 2, 42, 7, 1, 2, 2, 1, 0)))
    }

    @Test fun ownReactionIsAdded() {
        val reactions = listOf(Reaction(1, 2, listOf(5, 6)))
        assertEquals(
                listOf(Reaction(1, 2, listOf(5, 6)), Reaction(3, 1, listOf(8))),
                reactions.withOwnReaction(0, 3, 8)
        )
        assertEquals(
                listOf(Reaction(1, 3, listOf(5, 6, 8))),
                reactions.withOwnReaction(0, 1, 8)
        )
        assertEquals(listOf(Reaction(3, 1, listOf(8))), emptyList<Reaction>().withOwnReaction(0, 3, 8))
    }

    @Test fun ownReactionIsChanged() {
        val reactions = listOf(Reaction(1, 2, listOf(5, 8)), Reaction(2, 1, listOf(8)), Reaction(3, 4, null))
        assertEquals(
                listOf(Reaction(1, 1, listOf(5)), Reaction(2, 1, listOf(8)), Reaction(3, 5, listOf(8))),
                reactions.withOwnReaction(1, 3, 8)
        )
        // the only reaction of that kind disappears
        assertEquals(
                listOf(Reaction(1, 3, listOf(5, 8)), Reaction(3, 4, null)),
                reactions.withOwnReaction(2, 1, 8)
        )
    }

    @Test fun ownReactionIsRemoved() {
        val reactions = listOf(Reaction(1, 2, listOf(5, 8)), Reaction(2, 1, listOf(8)))
        assertEquals(
                listOf(Reaction(1, 1, listOf(5)), Reaction(2, 1, listOf(8))),
                reactions.withOwnReaction(1, 0, 8)
        )
        assertEquals(
                listOf(Reaction(1, 2, listOf(5, 8))),
                reactions.withOwnReaction(2, 0, 8)
        )
    }

    @Test fun sameOwnReactionChangesNothing() {
        val reactions = listOf(Reaction(1, 2, listOf(5, 8)))
        assertEquals(reactions, reactions.withOwnReaction(1, 1, 8))
        assertEquals(reactions, reactions.withOwnReaction(0, 0, 8))
    }

    @Test fun decodesReactionsOfMessage() {
        val message = Gson().fromJson(
                """{"id":10,"conversation_message_id":3,"peer_id":8,"text":"hi","reaction_id":2,"reactions":[{"reaction_id":2,"count":2,"user_ids":[8,9]},{"reaction_id":5,"count":1,"user_ids":[4]}]}""",
                Message::class.java)
        assertEquals(3, message.conversationMessageId)
        assertEquals(2, message.reactionId)
        assertEquals(listOf(Reaction(2, 2, listOf(8, 9)), Reaction(5, 1, listOf(4))), message.reactions)
    }

    @Test fun decodesMessageWithoutReactions() {
        val message = Gson().fromJson("""{"id":10,"peer_id":8,"text":"hi"}""", Message::class.java)
        assertEquals(0, message.conversationMessageId)
        assertEquals(0, message.reactionId)
        assertNull(message.reactions)
    }

    @Test fun assetsKeepOrderOfSendableReactions() {
        ReactionAssets.update(parseAssets(
                """{"response":{"reaction_ids":[3,1,7],"assets":[{"reaction_id":1,"links":{"big_animation":"a1","static":"s1"}},{"reaction_id":2,"links":{"static":"s2"}},{"reaction_id":3,"links":{"static":"s3"}},{"reaction_id":4,"links":{}}]}}"""))
        assertTrue(ReactionAssets.isLoaded)
        // 7 has no image, 2 can't be sent but still can be shown
        assertEquals(listOf(3, 1), ReactionAssets.sendableIds)
        assertEquals("s2", ReactionAssets.getUrl(2))
        assertNull(ReactionAssets.getUrl(4))
        assertNull(ReactionAssets.getUrl(7))
    }

    @Test fun assetsWithoutSendableListAllowEverything() {
        ReactionAssets.update(parseAssets(
                """{"response":{"assets":[{"reaction_id":5,"links":{"static":"s5"}},{"reaction_id":6,"links":{"static":"s6"}}]}}"""))
        assertEquals(listOf(5, 6), ReactionAssets.sendableIds)

        // useless response doesn't drop known images
        ReactionAssets.update(parseAssets("""{"response":{"reaction_ids":[1],"assets":[]}}"""))
        assertEquals(listOf(5, 6), ReactionAssets.sendableIds)
        assertEquals("s5", ReactionAssets.getUrl(5))
    }

    /**
     * gson decodes numbers of longpoll updates as doubles
     */
    private fun update(vararg values: Int): List<Any> = values.map { it.toDouble() }

    private fun parseAssets(json: String): ReactionsAssetsResponse {
        val type = object : TypeToken<BaseResponse<ReactionsAssetsResponse>>() {}.type
        return Gson().fromJson<BaseResponse<ReactionsAssetsResponse>>(json, type).response!!
    }
}
