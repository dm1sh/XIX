package ru.dm1sh.xix.chats.messages.reactions

/**
 * emojis vk reactions stand for. vk identifies reactions by ids
 * and gives only images for them, so the matching is kept here
 */
object ReactionEmojis {

    private val emojis = linkedMapOf(
            1 to "\u2764\uFE0F", // ❤️
            2 to "\uD83D\uDD25", // 🔥
            3 to "\uD83D\uDE02", // 😂
            4 to "\uD83D\uDC4D", // 👍
            5 to "\uD83D\uDCA9", // 💩
            6 to "\u2049\uFE0F", // ⁉️
            7 to "\uD83D\uDE2D", // 😭
            8 to "\uD83D\uDE21", // 😡
            9 to "\uD83D\uDC4E", // 👎
            10 to "\uD83D\uDC4C", // 👌
            11 to "\uD83D\uDE04", // 😄
            12 to "\uD83E\uDD14", // 🤔
            13 to "\uD83D\uDE4F", // 🙏
            14 to "\uD83D\uDE18", // 😘
            15 to "\uD83D\uDE0D", // 😍
            16 to "\uD83C\uDF89" // 🎉
    )

    /**
     * reactions that can be set, in the order to show.
     * reaction without known emoji can't be offered
     */
    val ids: List<Int> = emojis.keys.toList()

    fun get(reactionId: Int): String? = emojis[reactionId]
}
