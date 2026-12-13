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

package ru.dm1sh.xix.data.db

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.dm1sh.xix.data.accounts.AccountEntity
import ru.dm1sh.xix.data.accounts.AccountsDao
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.data.dialogs.DialogsDao
import ru.dm1sh.xix.data.journal.JournalDao
import ru.dm1sh.xix.data.journal.JournalEntity
import ru.dm1sh.xix.data.scheduled.ScheduledMessage
import ru.dm1sh.xix.data.scheduled.ScheduledMessageDao
import ru.dm1sh.xix.data.stickersemoji.db.EmojisDao
import ru.dm1sh.xix.data.stickersemoji.db.StickersDao
import ru.dm1sh.xix.data.stickersemoji.model.Emoji
import ru.dm1sh.xix.data.stickersemoji.model.EmojiUsage
import ru.dm1sh.xix.data.stickersemoji.model.Sticker
import ru.dm1sh.xix.data.stickersemoji.model.StickerUsage
import io.reactivex.Completable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.schedulers.Schedulers
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets


@Database(entities = [
    Dialog::class, AccountEntity::class,
    Sticker::class, Emoji::class,
    StickerUsage::class, EmojiUsage::class,
    ScheduledMessage::class, JournalEntity::class], version = Migrations.DB_VERSION)
abstract class AppDb : RoomDatabase() {

    abstract fun dialogsDao(): DialogsDao

    abstract fun accountsDao(): AccountsDao

    abstract fun stickersDao(): StickersDao

    abstract fun emojisDao(): EmojisDao

    abstract fun scheduledMessagesDao(): ScheduledMessageDao

    abstract fun journalDao(): JournalDao

    @SuppressLint("CheckResult")
    fun clearAsync() {
        Completable.fromCallable {
            clearAllTables()
        }
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({}) {
//                    L.tag(TAG)
//                            .throwable(it)
//                            .log("error clearing all tables")
                }
    }

    companion object {

        private const val TAG = "app db"



        fun buildDatabase(context: Context) =
                Room.databaseBuilder(context.applicationContext,
                        AppDb::class.java, "xvii_room.db")
                        .addMigrations(*Migrations.getMigrations())
//                        .fallbackToDestructiveMigration()
                        .addCallback(object : Callback() {
                            override fun onOpen(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                fillWithEmojisIfEmpty(context, db)
                            }
                        })
                        .build()

        private fun fillWithEmojisIfEmpty(context: Context, db: SupportSQLiteDatabase) {
            var cursor: Cursor? = null
            var count = 0
            try {
                cursor = db.query("SELECT 1 FROM emojis LIMIT 1")
                count = cursor.count
            } catch (e: Exception) {
//                L.tag(TAG)
//                        .throwable(e)
//                        .log("error getting emojis count")
            } finally {
                cursor?.close()
            }

            if (count == 0) {
                var br: BufferedReader? = null
                try {
                    val inputStream: InputStream = context.assets.open("emojis.sql")
                    br = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8))

                    var str: String? = br.readLine()
                    while (str != null) {
                        db.execSQL(str)
                        str = br.readLine()
                    }
                } catch (e: Exception) {
//                    L.tag(TAG)
//                            .throwable(e)
//                            .log("error inserting emojis")
                } finally {
                    br?.close()
                }
            }
        }
    }
}