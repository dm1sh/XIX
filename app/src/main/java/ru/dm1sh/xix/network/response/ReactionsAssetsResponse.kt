package ru.dm1sh.xix.network.response

import com.google.gson.annotations.SerializedName

data class ReactionsAssetsResponse(

        @SerializedName("assets")
        val assets: List<ReactionAsset>? = null,

        /**
         * reactions that can be sent, in the order vk wants them to be shown.
         * [assets] may also contain reactions that can't be sent anymore
         */
        @SerializedName("reaction_ids")
        val reactionIds: List<Int>? = null
)

data class ReactionAsset(

        @SerializedName("reaction_id")
        val reactionId: Int = 0,

        @SerializedName("links")
        val links: Links? = null
) {

    data class Links(

            @SerializedName("static")
            val staticUrl: String? = null
    )
}
