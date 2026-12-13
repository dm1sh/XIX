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

package ru.dm1sh.xix.dagger.modules

import android.app.Application
import android.content.Context
import ru.dm1sh.xix.chats.tools.ChatStorage
import dagger.Module
import dagger.Provides
import ru.dm1sh.xix.BuildConfig
import ru.dm1sh.xix.data.db.AppDb
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.utils.CacheFileUtils
import ru.dm1sh.xix.utils.ListsCache
import java.io.File
import javax.inject.Singleton

@Module
class ContextModule(private val app: Application) {

    @Provides
    @Singleton
    fun provideContext(): Context = app

    @Provides
    @Singleton
    fun provideAppDb(context: Context): AppDb = AppDb.buildDatabase(context)

    @Provides
    @Singleton
    fun provideChatStorage(context: Context): ChatStorage = ChatStorage(context)

    @Provides
    @Singleton
    fun provideListsCache(context: Context): ListsCache = ListsCache(
            File(context.cacheDir, CacheFileUtils.DIR_LISTS),
            BuildConfig.VERSION_CODE
    ) { SessionProvider.encryptionKey256 }

}