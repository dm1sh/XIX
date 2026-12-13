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

package ru.dm1sh.xix.dagger

import ru.dm1sh.xix.accounts.fragments.AccountsFragment
import ru.dm1sh.xix.activities.ExceptionActivity
import ru.dm1sh.xix.analyzer.dialog.AnalyzeDialogFragment
import ru.dm1sh.xix.background.longpoll.core.LongPollCore
import ru.dm1sh.xix.background.longpoll.receivers.KeyExchangeHandler
import ru.dm1sh.xix.background.longpoll.receivers.MarkAsReadBroadcastReceiver
import ru.dm1sh.xix.background.longpoll.services.NotificationService
import ru.dm1sh.xix.background.messaging.MessageDestructionService
import ru.dm1sh.xix.chatowner.ChatOwnerViewModel
import ru.dm1sh.xix.chats.attachments.audios.AudioAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.docs.DocAttachFragment
import ru.dm1sh.xix.chats.attachments.docs.DocAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.gallery.GalleryFragment
import ru.dm1sh.xix.chats.attachments.links.LinkAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.photos.PhotoAttachFragment
import ru.dm1sh.xix.chats.attachments.photos.PhotoAttachmentsFragment
import ru.dm1sh.xix.chats.attachments.stickers.StickersWindow
import ru.dm1sh.xix.chats.attachments.stickersemoji.StickersEmojiRepository
import ru.dm1sh.xix.chats.attachments.videos.VideoAttachFragment
import ru.dm1sh.xix.chats.attachments.videos.VideoAttachmentsFragment
import ru.dm1sh.xix.chats.messages.chat.base.BaseChatMessagesViewModel
import ru.dm1sh.xix.chats.messages.chat.secret.SecretChatMessagesFragment
import ru.dm1sh.xix.chats.messages.chat.usual.ChatMessagesFragment
import ru.dm1sh.xix.chats.messages.deepforwarded.DeepForwardedFragment
import ru.dm1sh.xix.chats.messages.starred.StarredMessagesFragment
import ru.dm1sh.xix.dagger.modules.ContextModule
import ru.dm1sh.xix.dagger.modules.NetworkModule
import ru.dm1sh.xix.dagger.modules.PresenterModule
import ru.dm1sh.xix.dialogs.fragments.DialogsForwardFragment
import ru.dm1sh.xix.dialogs.fragments.DialogsFragment
import ru.dm1sh.xix.features.FeaturesFragment
import ru.dm1sh.xix.features.general.GeneralViewModel
import ru.dm1sh.xix.friends.fragments.FriendsFragment
import ru.dm1sh.xix.journal.JournalViewModel
import ru.dm1sh.xix.login.AccountRefresher
import ru.dm1sh.xix.login.LoginActivity
import ru.dm1sh.xix.login.LoginViewModel
import ru.dm1sh.xix.main.MainActivity
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.photoviewer.ImageViewerActivity
import ru.dm1sh.xix.pin.PinActivity
import ru.dm1sh.xix.poll.PollFragment
import ru.dm1sh.xix.scheduled.core.SendMessageWorker
import ru.dm1sh.xix.scheduled.ui.ScheduledMessagesViewModel
import ru.dm1sh.xix.search.SearchFragment
import ru.dm1sh.xix.utils.AppLifecycleTracker
import ru.dm1sh.xix.utils.DefaultPeerResolver
import ru.dm1sh.xix.utils.ReloginHandler
import ru.dm1sh.xix.wallpost.WallPostFragment
import ru.dm1sh.xix.web.GifViewerFragment
import dagger.Component
import javax.inject.Singleton

@Singleton
@Component(modules = [ContextModule::class, NetworkModule::class, PresenterModule::class])
interface AppComponent {

    //activities
    fun inject(loginActivity: LoginActivity)
    fun inject(mainActivity: MainActivity)
    fun inject(exceptionActivity: ExceptionActivity)
    fun inject(imageViewerActivity: ImageViewerActivity)
    fun inject(pinActivity: PinActivity)

    // fragments
    fun inject(wallPostFragment: WallPostFragment)
    fun inject(gifViewerFragment: GifViewerFragment)
    fun inject(accountsFragment: AccountsFragment)
    fun inject(friendsFragment: FriendsFragment)
    fun inject(dialogsFragment: DialogsFragment)
    fun inject(dialogsForwardFragment: DialogsForwardFragment)
    fun inject(docAttachmentsFragment: DocAttachmentsFragment)
    fun inject(linkAttachmentsFragment: LinkAttachmentsFragment)
    fun inject(videoAttachmentsFragment: VideoAttachmentsFragment)
    fun inject(photoAttachmentsFragment: PhotoAttachmentsFragment)
    fun inject(audioAttachmentsFragment: AudioAttachmentsFragment)
    fun inject(photoAttachFragment: PhotoAttachFragment)
    fun inject(galleryFragment: GalleryFragment)
    fun inject(docAttachFragment: DocAttachFragment)
    fun inject(videoAttachFragment: VideoAttachFragment)
    fun inject(starredMessagesFragment: StarredMessagesFragment)
    fun inject(chatMessagesFragment: ChatMessagesFragment)
    fun inject(secretChatMessagesFragment: SecretChatMessagesFragment)
    fun inject(deepForwardedFragment: DeepForwardedFragment)
    fun inject(featuresFragment: FeaturesFragment)
    fun inject(searchFragment: SearchFragment)
    fun inject(messageSearchFragment: ru.dm1sh.xix.search.MessageSearchFragment)
    fun inject(attachmentSearchFragment: ru.dm1sh.xix.search.AttachmentSearchFragment)
    fun inject(analyzeDialogFragment: AnalyzeDialogFragment)
    fun inject(pollFragment: PollFragment)

    //other
    fun inject(notificationService: NotificationService)
    fun inject(destructionService: MessageDestructionService)
    fun inject(sendMessageWorker: SendMessageWorker)
    fun inject(longPollCore: LongPollCore)
    fun inject(markAsReadBroadcastReceiver: MarkAsReadBroadcastReceiver)
    fun inject(stickersWindow: StickersWindow)
    fun inject(appLifecycleTracker: AppLifecycleTracker)
    fun inject(stickersEmojiRepository: StickersEmojiRepository)
    fun inject(defaultPeerResolver: DefaultPeerResolver)
    fun inject(receiver: KeyExchangeHandler.Receiver)
    fun inject(keyExchangeHandler: KeyExchangeHandler)
    fun inject(reloginHandler: ReloginHandler)

    fun inject(chatOwnerViewModel: ChatOwnerViewModel)
    fun inject(generalViewModel: GeneralViewModel)
    fun inject(baseChatMessagesViewModel: BaseChatMessagesViewModel)
    fun inject(scheduledMessagesViewModel: ScheduledMessagesViewModel)
    fun inject(loginViewModel: LoginViewModel)
    fun inject(journalViewModel: JournalViewModel)
    fun inject(accountRefresher: AccountRefresher)

    fun apiService(): ApiService

}