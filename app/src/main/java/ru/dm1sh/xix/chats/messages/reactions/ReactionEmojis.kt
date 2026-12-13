package ru.dm1sh.xix.chats.messages.reactions

/**
 * emojis vk reactions stand for. vk identifies reactions by ids
 * and gives only images for them, so the matching is kept here
 */
object ReactionEmojis {

    private val emojis = mapOf(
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
            16 to "\uD83C\uDF89", // 🎉
            17 to "\uD83E\uDD21", // 🤡
            18 to "\uD83E\uDD1D", // 🤝
            19 to "\uD83D\uDE2E", // 😮
            20 to "\uD83D\uDE10", // 😐
            21 to "\uD83D\uDDFF", // 🗿
            22 to "\uD83D\uDE44", // 🙄
            23 to "\uD83D\uDC94", // 💔
            24 to "\uD83D\uDE0E", // 😎
            26 to "\uD83D\uDC4F", // 👏
            27 to "\uD83D\uDE22", // 😢
            28 to "\u2705", // ✅
            29 to "\uD83C\uDFC6", // 🏆
            30 to "\uD83D\uDE31", // 😱
            31 to "\uD83E\uDD2C", // 🤬
            32 to "\uD83D\uDC40", // 👀
            34 to "\uD83C\uDF1A", // 🌚
            35 to "\uD83D\uDCAF", // 💯
            36 to "\uD83D\uDC85", // 💅
            37 to "\uD83E\uDD2F", // 🤯
            38 to "\uD83D\uDE34", // 😴
            39 to "\uD83D\uDE08", // 😈
            40 to "\uD83E\uDEE1", // 🫡
            42 to "\uD83E\uDD2E", // 🤮
            44 to "\uD83D\uDE33", // 😳
            45 to "\uD83E\uDD73", // 🥳
            46 to "\uD83E\uDD29", // 🤩
            47 to "\uD83D\uDCA3", // 💣
            48 to "\uD83E\uDD2A", // 🤪
            50 to "\uD83D\uDC98", // 💘
            64 to "\u26A1" // ⚡
    )

    /**
     * reactions that can be set, in the order vk shows them.
     * the rest ones are known but can't be set anymore
     */
    val ids: List<Int> = listOf(
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
            11, 12, 13, 14, 15, 16, 17, 18, 30, 31,
            20, 21, 39, 40, 22, 23, 24, 64, 26, 42,
            27, 19, 32, 34, 35, 36, 37, 38, 28, 29
    )

    fun get(reactionId: Int): String? = emojis[reactionId]
}
