package ru.dm1sh.xix.network.response

import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * messages.delete used to respond with a map of message id to 1, in 5.199 it is
 * a list with a result for every message, where a failure is reported
 * inside the item instead of the top level error
 *
 * @return the error of the first message that was not deleted
 */
fun JsonElement.findDeleteError(): Error? {
    if (!isJsonArray) return null

    for (item in asJsonArray) {
        val error = (item as? JsonObject)?.get("error") as? JsonObject ?: continue
        return Error(
                code = error.get("code").asIntOrNull() ?: 0,
                message = error.get("description").asStringOrNull()
        )
    }
    return null
}

private fun JsonElement?.asIntOrNull(): Int? =
        try {
            this?.takeIf { it.isJsonPrimitive }?.asInt
        } catch (e: NumberFormatException) {
            null
        }

private fun JsonElement?.asStringOrNull(): String? =
        this?.takeIf { it.isJsonPrimitive }?.asString
