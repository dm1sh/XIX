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

/**
 * @return those of [requestedIds] that were deleted
 */
fun JsonElement.getDeletedIds(requestedIds: List<Int>): List<Int> {
    if (isJsonObject) {
        return requestedIds.filter { asJsonObject.get(it.toString()).asIntOrNull() == 1 }
    }
    if (!isJsonArray) return requestedIds

    val items = asJsonArray.filterIsInstance<JsonObject>()
    val deleted = items.filterNot { it.isNotDeleted() }
    if (deleted.size == items.size) return requestedIds

    val deletedIds = deleted.mapNotNull { it.get("message_id").asIntOrNull() }
    return requestedIds.filter { it in deletedIds }
}

private fun JsonObject.isNotDeleted(): Boolean {
    val error = get("error")
    return error != null && !error.isJsonNull || get("response").asIntOrNull() == 0
}

private fun JsonElement?.asIntOrNull(): Int? =
        try {
            this?.takeIf { it.isJsonPrimitive }?.asInt
        } catch (e: NumberFormatException) {
            null
        }

private fun JsonElement?.asStringOrNull(): String? =
        this?.takeIf { it.isJsonPrimitive }?.asString
