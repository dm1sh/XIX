package ru.dm1sh.xix.utils

import com.google.gson.ExclusionStrategy
import com.google.gson.FieldAttributes
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import ru.dm1sh.xix.core.crypto.algorithm.Cipher
import ru.dm1sh.xix.lg.L
import java.io.File

/**
 * stores the lists shown on the main screens (friends, last messages of chats)
 * to show them before the network responds.
 * every account has its own directory, files are encrypted with [keyProvider]'s key.
 * the data of other app versions is dropped as the models might be changed
 *
 * all the methods do file io, so they must be called from background
 */
class ListsCache(
        private val rootDir: File,
        private val version: Int,
        private val keyProvider: () -> ByteArray
) {

    private val gson = GsonBuilder()
            .setExclusionStrategies(object : ExclusionStrategy {
                // delegates of lazy properties are not data
                override fun shouldSkipClass(clazz: Class<*>?) =
                        clazz != null && Lazy::class.java.isAssignableFrom(clazz)

                override fun shouldSkipField(f: FieldAttributes) = false
            })
            .create()

    private var isObsoleteDropped = false

    /**
     * @return null if nothing is stored or the stored data can't be read
     */
    @Synchronized
    fun <T> read(userId: Int, name: String, itemClass: Class<T>): ArrayList<T>? {
        if (userId == 0) return null

        val file = getFile(userId, name)
        return try {
            if (!file.exists()) return null

            val decrypted = Cipher.decrypt(file.readBytes(), keyProvider())
            val bytes = decrypted.bytes?.takeIf { decrypted.verified }
            if (bytes == null) {
                file.delete()
                return null
            }
            val type = TypeToken.getParameterized(ArrayList::class.java, itemClass).type
            val items: ArrayList<T?>? = gson.fromJson(String(bytes, Charsets.UTF_8), type)
            @Suppress("UNCHECKED_CAST")
            items?.takeIf { null !in it } as ArrayList<T>?
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("unable to read $name")
            file.delete()
            null
        }
    }

    @Synchronized
    fun <T> write(userId: Int, name: String, items: List<T>) {
        if (userId == 0) return

        try {
            dropObsolete()
            val dir = getDir(userId)
            if (!dir.exists() && !dir.mkdirs()) return

            val json = gson.toJson(items)
            val bytes = Cipher.encrypt(json.toByteArray(Charsets.UTF_8), keyProvider())
            val temp = File(dir, "$name$EXT_TEMP")
            temp.writeBytes(bytes)
            // a half written file must never be read
            if (!temp.renameTo(getFile(userId, name))) {
                temp.delete()
            }
            trim(dir)
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("unable to write $name")
        } catch (e: StackOverflowError) {
            L.tag(TAG).throwable(e).log("unable to serialize $name")
        }
    }

    /**
     * @param userId whose data should be removed, null to remove everything
     */
    @Synchronized
    fun clear(userId: Int? = null) {
        try {
            when (userId) {
                null -> rootDir.deleteRecursively()
                else -> getDir(userId).deleteRecursively()
            }
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("unable to clear")
        }
    }

    private fun getDir(userId: Int) = File(File(rootDir, version.toString()), userId.toString())

    private fun getFile(userId: Int, name: String) = File(getDir(userId), "$name$EXT")

    private fun dropObsolete() {
        if (isObsoleteDropped) return

        isObsoleteDropped = true
        rootDir.listFiles()
                ?.filter { it.name != version.toString() }
                ?.forEach { it.deleteRecursively() }
    }

    /**
     * keeps only recently used files
     */
    private fun trim(dir: File) {
        val files = dir.listFiles() ?: return
        if (files.size <= MAX_FILES + TRIM_THRESHOLD) return

        files.sortedByDescending { it.lastModified() }
                .drop(MAX_FILES)
                .forEach { it.delete() }
    }

    companion object {

        private const val TAG = "lists cache"

        private const val EXT = ".json"
        private const val EXT_TEMP = ".tmp"

        private const val MAX_FILES = 100
        private const val TRIM_THRESHOLD = 20

        const val FRIENDS = "friends"

        fun messages(peerId: Int) = "messages_$peerId"
    }
}
