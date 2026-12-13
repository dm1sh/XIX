/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package ru.dm1sh.xix.model

import com.google.gson.JsonElement
import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName

/**
 * Created by root on 10/14/16.
 */

data class Uploaded(

        @SerializedName("server")
        @Expose
        val server: Int = 0,

        @SerializedName("photo")
        @Expose
        val photo: String? = null,

        @SerializedName("hash")
        @Expose
        val hash: String? = null,

        @SerializedName("file")
        @Expose
        val file: String? = null,

        @SerializedName("error")
        @Expose
        val error: JsonElement? = null,

        @SerializedName("error_code")
        @Expose
        val errorCode: JsonElement? = null,

        @SerializedName("error_msg")
        @Expose
        val errorMsg: JsonElement? = null,

        @SerializedName("error_descr")
        @Expose
        val errorDescr: JsonElement? = null
) {

    /**
     * a photo was accepted by upload server.
     * the server returns an empty list for a file it can't use as a photo
     */
    fun hasPhoto() = !photo.isNullOrBlank() && photo != "[]"

    /**
     * what upload server returned instead of the uploaded file
     */
    fun getErrorDescription(): String = listOfNotNull(error, errorCode, errorMsg, errorDescr)
            .filterNot { it.isJsonNull }
            .joinToString()
            .ifEmpty { "no error details" }
}
