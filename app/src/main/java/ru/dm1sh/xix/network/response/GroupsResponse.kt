package ru.dm1sh.xix.network.response

import com.google.gson.annotations.SerializedName
import ru.dm1sh.xix.model.Group

/**
 * groups.getById wraps the list into an object since 5.139
 */
data class GroupsResponse(

        @SerializedName("groups")
        val groups: ArrayList<Group> = arrayListOf()
)
