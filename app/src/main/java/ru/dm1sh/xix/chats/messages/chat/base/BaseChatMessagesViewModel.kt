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

package ru.dm1sh.xix.chats.messages.chat.base

import android.annotation.SuppressLint
import android.content.Context
import io.reactivex.disposables.Disposable
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.background.longpoll.models.events.*
import ru.dm1sh.xix.background.messaging.MessageDestructionService
import ru.dm1sh.xix.chats.attachments.stickersemoji.StickersEmojiRepository
import ru.dm1sh.xix.chats.messages.Interaction
import ru.dm1sh.xix.chats.messages.base.BaseMessagesViewModel
import ru.dm1sh.xix.chats.messages.reactions.ReactionAssets
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.model.CanWrite
import ru.dm1sh.xix.model.LastSeen
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.model.attachments.Sticker
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.model.attachments.isWallPost
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.model.messages.WrappedMessage
import ru.dm1sh.xix.model.messages.withOwnReaction
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.network.response.BaseResponse
import ru.dm1sh.xix.network.response.MessagesHistoryResponse
import ru.dm1sh.xix.network.response.findDeleteError
import ru.dm1sh.xix.scheduled.core.SendMessageWorker
import ru.dm1sh.xix.storage.SessionProvider
import ru.dm1sh.xix.utils.*
import ru.dm1sh.xix.data.db.AppDb
import ru.dm1sh.xix.data.scheduled.ScheduledMessage
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import kotlin.random.Random

abstract class BaseChatMessagesViewModel(api: ApiService) : BaseMessagesViewModel(api) {

    /**
     * Boolean - online flag
     * Int - last seen time
     * Int - device code
     *
     * [LastSeen] doesn't support online flag
     */
    private val lastSeenLiveData = MutableLiveData<Triple<Boolean, Int, Int>>()
    private val canWriteLiveData = MutableLiveData<CanWrite>()
    private val activityLiveData = MutableLiveData<String>()
    private val eventsDisposable = getEventSubscription()

    /**
     * id of last message that was marked as read. to prevent too many requests
     */
    private var lastMarkedAsReadId: Int = 0

    private val repo by lazy {
        StickersEmojiRepository()
    }

    private val members = arrayListOf<User>()

    private val mentionedMembersLiveData = MutableLiveData<List<User>>()

    @Inject
    lateinit var appDb: AppDb

    val mentionedMembers: LiveData<List<User>>
        get() = mentionedMembersLiveData

    var initialMessageId: Long = 0L
    private var historyAnchor: Long? = null
    private var historyRequest: Disposable? = null

    private var reactionAssetsRequested = false

    /**
     * cmids of messages being resolved after reactions event
     */
    private val resolvingCmids = hashSetOf<Int>()

    var peerId: Int = 0
        set(value) {
            if (field == 0) {
                field = value
            }
        }

    var isShown = false
        set(value) {
            if (field == value) return

            field = value
            if (field) {
                val message = messages.lastOrNull()?.message ?: return

                // An anchored history page is not necessarily the newest page.
                // markAsRead(peer_id) without a bound would mark the entire dialog read.
                if (historyAnchor == null && message.id != lastMarkedAsReadId) {
                    markAsRead(message.id)
                }
            }
        }

    init {
        App.appComponent?.inject(this)
    }

    /**
     * prepares outgoing message text before sending or editing
     */
    abstract fun prepareTextOut(text: String?): String

    /**
     * prepares incoming message text before showing
     */
    abstract fun prepareTextIn(text: String): String

    /**
     * attaching photo has different logic
     */
    abstract fun attachPhoto(path: String, onAttached: (String, Attachment) -> Unit)

    fun getLastSeen() = lastSeenLiveData as LiveData<Triple<Boolean, Int, Int>>

    fun getCanWrite() = canWriteLiveData as LiveData<CanWrite>

    fun getActivity() = (activityLiveData as LiveData<String>)

    protected fun setOffline() {
        if (Prefs.automaticNetwork && Prefs.beOffline) {
            api.setOffline()
                    .subscribeSmart({}, {})
        }
    }

    fun loadMembers() {
        api.getConversationMembers(peerId)
                .subscribeSmart({ membersResponse ->
                    members.clear()
                    members.addAll(membersResponse.profiles)
                }, { error ->
                    lw("unable to get conv members: $error")
                })
    }

    fun getMatchingMembers(query: String?) {
        if (query == null) return

        val lowerQuery = query.toLowerCase()
        val mentioned = arrayListOf<User>()
        members.forEach { member ->
            if (member.domain?.toLowerCase()?.startsWith(lowerQuery) == true
                    || member.firstName?.toLowerCase()?.startsWith(lowerQuery) == true
                    || member.lastName?.toLowerCase()?.startsWith(lowerQuery) == true) {
                mentioned.add(member)
            }
        }
        if (USER_ONLINE.domain?.startsWith(lowerQuery) == true) {
            mentioned.add(0, USER_ONLINE)
        }
        if (USER_ALL.domain?.startsWith(lowerQuery) == true) {
            mentioned.add(0, USER_ALL)
        }
        mentionedMembersLiveData.value = mentioned
    }

    fun setActivity(type: String = ACTIVITY_TYPING) {
        if (Prefs.showTyping) {
            api.setActivity(peerId, type)
                    .subscribeSmart({}, {})
        }
    }

    fun markAsRead(messageIds: List<Int>) {
        val latestKnownId = messages.map { it.message.id }.filter { it > 0 }.maxOrNull()
            ?: messageIds.maxOrNull() ?: return
        api.markAsRead(peerId)
                .subscribeSmart({ result ->
                    if (result == 1) {
                        lastMarkedAsReadId = latestKnownId
                        messages.forEach { wrapped ->
                            if (!wrapped.message.isOut() && wrapped.message.id <= latestKnownId) wrapped.message.read = true
                        }
                        if (messages.isNotEmpty()) {
                            interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, 0, ArrayList(messages)))
                        }
                        EventBus.publishLongPollEventReceived(ReadIncomingEvent(peerId, latestKnownId))
                    }
                }, ::onErrorOccurred)
    }

    private fun markAsRead(messageId: Int) {
        if (Prefs.automaticNetwork && Prefs.markAsRead && isShown) {
            api.markAsRead(peerId)
                    .subscribeSmart({
                        lastMarkedAsReadId = messageId
                    }, {})
        }
    }

    fun editMessage(messageId: Int, text: String) {
        val attachments = messages
                .map { it.message }
                .find { it.id == messageId }
                ?.attachments
                ?.map(Attachment::toString)
                ?.filterNot("null"::equals)
                ?.joinToString(separator = ",")
        api.editMessage(peerId, prepareTextOut(text), messageId, attachments)
                .subscribeSmart({}, ::onErrorOccurred)
    }

    fun sendMessage(text: String? = null, attachments: String? = null,
                    replyTo: Int? = null, forwardedMessages: String? = null,
                    timeToLive: Int? = null
    ) {
        val randomId = getRandomId()
        val textOut = prepareTextOut(text)
        val sendAsReply = text.isNullOrEmpty() && replyTo != null
        val fwdMessages = when {
            sendAsReply -> "$replyTo"
            else -> forwardedMessages
        }
        val hasAttachmentsOrForwarded = !attachments.isNullOrBlank() || !fwdMessages.isNullOrBlank()
        addWrappedNotSentMessage(peerId, randomId, textOut, hasAttachmentsOrForwarded)
        // reply with empty message is prohibited. send it as forwarded
        if (sendAsReply) {
            api.sendMessage(peerId, randomId, textOut, fwdMessages, attachments)
        } else {
            api.sendMessage(peerId, randomId, textOut, fwdMessages, attachments, replyTo)
        }
                .subscribeSmart({ messageId ->
                    setOffline()
                    text?.also { StatTool.get()?.messageSent(it) }
                    timeToLive?.also {
                        MessageDestructionService.start(App.context, messageId, timeToLive)
                    }
                }, { error ->
                    lw("send message: $error")
                })
    }

    @SuppressLint("CheckResult")
    fun scheduleMessage(context: Context, whenMs: Long, text: String,
                        attachments: String? = null, forwardedMessages: String? = null) {
        val scheduledMessage = ScheduledMessage(
            id = 0,
            peerId = peerId,
            whenMs = whenMs,
            text = text,
            attachments = attachments,
            forwardedMessages = forwardedMessages
        )
        appDb.scheduledMessagesDao()
                .addScheduledMessage(scheduledMessage)
                .compose(applyCompletableSchedulers())
                .subscribe({
                    appDb.scheduledMessagesDao()
                            .getLastScheduledMessage()
                            .compose(applySingleSchedulers())
                            .subscribe({ messages ->
                                messages.getOrNull(0)?.also { lastScheduledMessage ->
                                    SendMessageWorker.enqueueWorker(context, lastScheduledMessage)
                                }

                            }, { error ->
                                lw("get last scheduled message: $error")
                            })
                }, { error ->
                    lw("add scheduled message: $error")
                })

    }

    fun sendSticker(sticker: Sticker, replyTo: Int? = null) {
        api.sendMessage(peerId, getRandomId(), stickerId = sticker.stickerId, replyTo = replyTo)
                .subscribeSmart({
                    setOffline()
                    StatTool.get()?.stickerSent()
                    repo.setStickerUsed(sticker.stickerId)
                }, { error ->
                    lw("send sticker: $error")
                })
    }

    fun markAsImportant(messageIds: String) {
        api.markMessagesAsImportant(messageIds, important = 1)
                .subscribeSmart({}, ::onErrorOccurred)
    }

    fun unmarkAsImportant(messageIds: String) {
        api.markMessagesAsImportant(messageIds, important = 0)
                .subscribeSmart({}, ::onErrorOccurred)
    }

    /**
     * sets the reaction. choosing own reaction once again removes it
     */
    fun toggleReaction(messageId: Int, reactionId: Int) {
        withCmid(messageId) { cmid ->
            val message = messages.find { it.message.id == messageId }?.message
                    ?: return@withCmid
            val newReactionId = if (message.reactionId == reactionId) 0 else reactionId
            val request = when (newReactionId) {
                0 -> api.deleteReaction(peerId, cmid)
                else -> api.sendReaction(peerId, cmid, newReactionId)
            }
            request.subscribeSmart({
                onOwnReactionChanged(messageId, newReactionId)
            }, ::onErrorOccurred)
        }
    }

    /**
     * loads images of reactions on user's demand
     */
    fun loadReactionAssets(onLoaded: () -> Unit) {
        if (ReactionAssets.isLoaded) {
            onLoaded()
        } else {
            requestReactionAssets(onLoaded, ::onErrorOccurred)
        }
    }

    private fun loadReactionAssetsIfNeeded(messages: List<Message>) {
        if (!Prefs.automaticNetwork || ReactionAssets.isLoaded || reactionAssetsRequested) return
        if (messages.all { it.reactions.isNullOrEmpty() }) return

        reactionAssetsRequested = true
        requestReactionAssets({}) { error ->
            reactionAssetsRequested = false
            lw("unable to get reaction assets: $error")
        }
    }

    private fun requestReactionAssets(onLoaded: () -> Unit, onError: (String) -> Unit) {
        api.getReactionsAssets()
                .subscribeSmart({ response ->
                    ReactionAssets.update(response)
                    // images of already shown reactions are known now
                    if (ReactionAssets.isLoaded && messages.any { !it.message.reactions.isNullOrEmpty() }) {
                        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, 0, ArrayList(messages)))
                    }
                    onLoaded()
                }, onError)
    }

    /**
     * reactions are bound to cmid, but messages created from longpoll events don't have it
     */
    private fun withCmid(messageId: Int, action: (Int) -> Unit) {
        if (messageId == 0) return

        val message = messages.find { it.message.id == messageId }?.message ?: return
        if (message.conversationMessageId != 0) {
            action(message.conversationMessageId)
            return
        }
        api.getMessageById(messageId.toString())
                .subscribeSmart({ response ->
                    val loaded = response.items.find { it.id == messageId }
                    if (loaded == null || loaded.conversationMessageId == 0) {
                        onErrorOccurred(App.context.getString(R.string.reactions_unavailable))
                    } else {
                        updateReactions(messageId, loaded)
                        action(loaded.conversationMessageId)
                    }
                }, ::onErrorOccurred)
    }

    private fun onOwnReactionChanged(messageId: Int, reactionId: Int) {
        val pos = messages.indexOfFirst { it.message.id == messageId }
        if (pos == -1) return

        val message = messages[pos].message
        // nothing to do if longpoll event was faster
        if (message.reactionId == reactionId) return

        val reactions = message.reactions.orEmpty()
                .withOwnReaction(message.reactionId, reactionId, SessionProvider.userId)
        replaceMessage(pos, message.copy(reactionId = reactionId, reactions = reactions))
    }

    private fun onReactionsChanged(event: ReactionsEvent) {
        if (event.cmid <= 0) return

        val pos = messages.indexOfFirst { it.message.conversationMessageId == event.cmid }
        if (pos != -1) {
            val message = messages[pos].message
            val updated = message.copy(
                    reactionId = event.ownReactionId ?: message.reactionId,
                    reactions = ArrayList(event.reactions)
            )
            replaceMessage(pos, updated)
            loadReactionAssetsIfNeeded(listOf(updated))
            return
        }

        // event may belong to a message created from longpoll event: its cmid is unknown.
        // cmids grow along with the history, so there is no need to check older messages
        val firstUnknownPos = messages.indexOfFirst {
            it.sent && it.message.id != 0 && it.message.conversationMessageId == 0
        }
        if (firstUnknownPos == -1) return

        val lastKnownCmid = messages.take(firstUnknownPos)
                .maxOfOrNull { it.message.conversationMessageId } ?: 0
        if (event.cmid <= lastKnownCmid || !Prefs.automaticNetwork) return
        if (!resolvingCmids.add(event.cmid)) return

        api.getMessagesByCmid(peerId, event.cmid.toString())
                .subscribeSmart({ response ->
                    resolvingCmids.remove(event.cmid)
                    response.items
                            .find { it.conversationMessageId == event.cmid }
                            ?.also { loaded ->
                                updateReactions(loaded.id, loaded)
                                loadReactionAssetsIfNeeded(listOf(loaded))
                            }
                }, { error ->
                    resolvingCmids.remove(event.cmid)
                    lw("unable to resolve message of reactions event: $error")
                })
    }

    /**
     * copies cmid and reactions from [loaded] to the stored message
     */
    private fun updateReactions(messageId: Int, loaded: Message) {
        val pos = messages.indexOfFirst { it.message.id == messageId }
        if (pos == -1) return

        replaceMessage(pos, messages[pos].message.copy(
                conversationMessageId = loaded.conversationMessageId,
                reactionId = loaded.reactionId,
                reactions = loaded.reactions
        ))
    }

    private fun replaceMessage(pos: Int, message: Message) {
        val wrappedMessage = messages[pos].copy(message = message)
        messages[pos] = wrappedMessage
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, pos, arrayListOf(wrappedMessage)))
    }

    fun deleteMessages(messageIds: String, forAll: Boolean) {
        api.deleteMessages(messageIds, if (forAll) 1 else 0)
                .subscribeSmart({ response ->
                    response.findDeleteError()
                            ?.let { onErrorOccurred(it.friendlyMessage() ?: "null") }
                }, ::onErrorOccurred)
    }

    fun attachVoice(path: String, onAttached: (String) -> Unit) {
        api.getDocUploadServer("audio_message")
                .subscribeSmart({ uploadServer ->
                    val file = File(path)
                    val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

                    api.uploadDoc(uploadServer.uploadUrl ?: return@subscribeSmart, body)
                            .compose(applySchedulers())
                            .subscribe({ response ->
                                api.saveDoc(response.file ?: return@subscribe)
                                        .subscribeSmart({ attachment ->
                                            attachment.audioMessage?.also { audioMessage ->
                                                onAttached(path)
                                                sendMessage(attachments = audioMessage.getId())
                                            }
                                        }, { error ->
                                            lw("saving voice error: $error")
                                            onErrorOccurred(error)
                                        })
                            }, {
                                lw("uploading error", it)
                                onErrorOccurred(it.message ?: "")
                            })
                }, { error ->
                    lw("getting upload server error: $error")
                    onErrorOccurred(error)
                })
    }

    fun attachVideo(path: String, onAttached: (String, Attachment) -> Unit) {
        api.getVideoUploadServer()
                .subscribeSmart({ uploadServer ->
                    val file = File(path)
                    val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

                    api.uploadVideo(uploadServer.uploadUrl ?: return@subscribeSmart, body)
                            .compose(applySchedulers())
                            .subscribe({ response ->
                                val video = Video(response.videoId, response.ownerId)
                                onAttached(path, Attachment(video))
                            }, {
                                lw("uploading error", it)
                                onErrorOccurred(it.message ?: "")
                            })
                }, { error ->
                    lw("getting upload server error: $error")
                    onErrorOccurred(error)
                })
    }

    open fun attachDoc(path: String, onAttached: (String, Attachment) -> Unit) {
        api.getDocUploadServer("doc")
                .subscribeSmart({ uploadServer ->
                    val file = File(path)
                    val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

                    api.uploadDoc(uploadServer.uploadUrl ?: return@subscribeSmart, body)
                            .compose(applySchedulers())
                            .subscribe({ response ->
                                api.saveDoc(response.file ?: return@subscribe)
                                        .subscribeSmart({ attachment ->
                                            onAttached(path, attachment)
                                        }, { error ->
                                            lw("saving voice error: $error")
                                            onErrorOccurred(error)
                                        })
                            }, {
                                lw("uploading error", it)
                                onErrorOccurred(it.message ?: "")
                            })
                }, { error ->
                    lw("getting upload server error: $error")
                    onErrorOccurred(error)
                })
    }

    /**
     * helps with synchronising ui and viewmodel
     * checks [lastMessageId] with id of last stored message in [messages]
     * if not the same invokes interaction to update ui
     */
    fun invalidateMessages(message: Message) {
        val lastMessage = messages.lastOrNull()?.message ?: return

        if (lastMessage.id != message.id || message.read != lastMessage.read) {
            lw("invalidate messages: last was ${message.id}")
            interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.CLEAR))
            interactionsLiveData.value = Wrapper((Interaction(Interaction.Type.ADD, 0, messages)))
        }
    }

    override fun loadMessages(offset: Int) {
        historyRequest?.dispose()
        val previousAnchor = historyAnchor
        if (offset == 0) {
            historyAnchor = initialMessageId.takeIf { it > 0L }
            initialMessageId = 0L
        }
        // VK requires offset <= 0 whenever start_message_id is present. For later
        // pages, anchor at the oldest loaded message and drop that duplicate.
        val olderAnchor = if (historyAnchor != null && offset > 0)
            messages.firstOrNull()?.message?.id?.toLong() else null
        val startId = olderAnchor ?: historyAnchor
        val startOffset = when {
            olderAnchor != null -> 0
            historyAnchor != null -> -ANCHOR_CONTEXT
            else -> offset
        }
        val count = if (olderAnchor != null) COUNT + 1 else COUNT
        historyRequest = api.getMessages(peerId, count, startOffset, startMessageId = startId)
                .map { convert(it) }
                .subscribeSmart({ loaded ->
                    val messages = if (olderAnchor != null)
                        ArrayList(loaded.filter { it.id.toLong() != olderAnchor }) else loaded
                    onMessagesLoaded(messages, offset)
                    loadReactionAssetsIfNeeded(messages)
                    if (offset == 0 && historyAnchor == null && messages.isNotEmpty()) {
                        markAsRead(messages[0].id)
                    }
                }, { error ->
                    historyAnchor = previousAnchor
                    onErrorOccurred(error)
                })
    }

    fun onResume(lastMessage: Message? = null) {
        isShown = true
        activityLiveData.value = ACTIVITY_NONE
        lastMessage?.also(::invalidateMessages)
        l("onResume")
    }

    fun onPause() {
        isShown = false
        activityLiveData.value = ACTIVITY_NONE
        l("onPause")
    }

    private fun readOutgoingMessages() {
        val firstUnreadPos = messages.indexOfFirst { !it.message.read }
        if (firstUnreadPos == -1) return

        val unreadMessages = messages.subList(firstUnreadPos, messages.size)
        unreadMessages.forEach { it.message.read = true }
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, firstUnreadPos, unreadMessages))
    }

    protected open fun onMessageReceived(event: BaseMessageEvent) {
        if (!event.isOut()) {
            val deviceCode = lastSeenLiveData.value?.third ?: 0
            lastSeenLiveData.value = Triple(true, event.timeStamp, deviceCode)
            activityLiveData.value = ACTIVITY_NONE
        }
        if (event.text.isEmpty() || event.hasMedia() || !peerId.matchesUserId()) {
            api.getMessageById(event.id.toString())
                    .map { convert(it, notify = false) }
                    .subscribeSmart({
                        val message = it.getOrNull(0) ?: return@subscribeSmart
                        when (event) {
                            is NewMessageEvent -> addNewMessage(message)
                            is EditMessageEvent -> updateMessage(message, overrideUpdateTime = false)
                        }
                    }, { error ->
                        lw("new message error: $error")
                    })
        } else {
            val message = Message(event, ::prepareTextIn)
            when (event) {
                is NewMessageEvent -> addNewMessage(message)
                is EditMessageEvent -> updateMessage(message)
            }
        }
    }

    private fun addNewMessage(message: Message) {
        if (updateNotSentIfNeeded(message)) return

        // check if [message] is not the latest
        val lastMessage = messages.lastOrNull()?.message ?: return
        val wrappedMessage = WrappedMessage(message)
        if (lastMessage.id > message.id) return

        if (lastMessage.id == message.id) {
            updateMessage(message, overrideUpdateTime = false)
            // update being sent
            return
        }

        val count = messages.size
        messages.add(wrappedMessage)
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.ADD, count, arrayListOf(wrappedMessage)))
        markAsRead(message.id)
    }

    /**
     * @return true if the deal is done
     */
    private fun updateNotSentIfNeeded(message: Message): Boolean {
        val messageIndex = messages
                .indexOfFirst { it.message.randomId == message.randomId }
                .takeIf { it != -1 }
                ?.takeUnless { messages[it].sent }
                ?: return false

        val wrappedMessage = WrappedMessage(message)
        messages[messageIndex] = wrappedMessage
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, messageIndex, arrayListOf(wrappedMessage)))
        return true
    }

    private fun updateMessage(message: Message, overrideUpdateTime: Boolean = true) {
        val pos = messages.indexOfFirst { it.message.id == message.id }
        if (pos == -1) return

        // messages created from longpoll events know nothing about reactions
        val oldMessage = messages[pos].message
        val updatedMessage = when (message.conversationMessageId) {
            0 -> message.copy(
                    conversationMessageId = oldMessage.conversationMessageId,
                    reactionId = oldMessage.reactionId,
                    reactions = oldMessage.reactions
            )
            else -> message
        }

        val wrappedMessage = WrappedMessage(updatedMessage)
        if (overrideUpdateTime) {
            updatedMessage.updateTime = time()
        }
        updatedMessage.read = oldMessage.read
        messages[pos] = wrappedMessage
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.UPDATE, pos, arrayListOf(wrappedMessage)))
    }

    private fun deleteMessage(messageId: Int) {
        val pos = messages.indexOfFirst { it.message.id == messageId }
        if (pos == -1) return

        messages.removeAt(pos)
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.REMOVE, pos))
    }

    private fun convert(resp: BaseResponse<MessagesHistoryResponse>, notify: Boolean = true): BaseResponse<ArrayList<Message>> {
        val messages = arrayListOf<Message>()
        val response = resp.response
        response?.items?.forEach {
            val message = putTitles(it, response)
            message.read = response.isMessageRead(message)
            message.action?.apply {
                subject = response.getProfileById(message.fromId)
                memberId?.also { objekt = response.getProfileById(it) }
            }
            try {
                if (it.attachments?.isWallPost() == true) {
                    val wallPost = it.attachments.getOrNull(0)?.wall
                    wallPost?.group = response.getGroupById(-(wallPost?.fromId ?: 0))
                    wallPost?.user = response.getProfileById(wallPost?.fromId ?: 0)
                }
            } catch (e: Exception) {
                lw("error getting group for wall post", e)
            }
            val isEmptyMessage = message.text.isEmpty()
                    && message.fwdMessages.isNullOrEmpty()
                    && message.attachments.isNullOrEmpty()
                    && !message.isSystem()
            if (!isEmptyMessage) {
                messages.add(message)
            }
        }

        if (notify) {
            if (peerId.matchesUserId()) {
                response?.getProfileById(peerId)?.also { user ->
                    val lastSeen = user.lastSeen
                    val value = if (lastSeen == null) {
                        Triple(user.isOnline, 0, 0)
                    } else {
                        Triple(user.isOnline, lastSeen.time, lastSeen.platform)
                    }
                    lastSeenLiveData.postValue(value)
                }
            }
            response?.conversations?.getOrNull(0)?.canWrite?.also { canWrite ->
                canWriteLiveData.postValue(canWrite)
            }
        }
        return BaseResponse(messages, resp.error)
    }

    private fun putTitles(message: Message, response: MessagesHistoryResponse): Message {
        message.name = response.getNameForMessage(message)
        message.photo = response.getPhotoForMessage(message)
        message.text = prepareTextIn(message.text)
        val fwd = arrayListOf<Message>()
        message.fwdMessages?.forEach {
            fwd.add(putTitles(it, response))
        }
        message.replyMessage?.also {
            message.replyMessage = putTitles(it, response)
        }
        message.fwdMessages?.clear()
        message.fwdMessages?.addAll(fwd)
        return message
    }

    private fun getEventSubscription() = EventBus.subscribeLongPollEventReceived { event ->
        when (event) {
            is OnlineEvent -> if (event.userId == peerId) {
                lastSeenLiveData.value = Triple(true, event.timeStamp, event.deviceCode)
            }
            is OfflineEvent -> if (event.userId == peerId) {
                val deviceCode = lastSeenLiveData.value?.third ?: 0
                lastSeenLiveData.value = Triple(false, event.timeStamp, deviceCode)
            }
            is ReadOutgoingEvent -> if (event.peerId == peerId) {
                readOutgoingMessages()
            }
            is TypingEvent -> if (event.userId == peerId) {
                activityLiveData.value = ACTIVITY_TYPING
            }
            is TypingChatEvent -> if (event.peerId == peerId) {
                activityLiveData.value = ACTIVITY_TYPING
            }
            is RecordingAudioEvent -> if (event.peerId == peerId) {
                activityLiveData.value = ACTIVITY_VOICE
            }
            is BaseMessageEvent -> if (event.peerId == peerId) {
                onMessageReceived(event)
            }
            is InstallFlagsEvent -> if (event.peerId == peerId && event.isDeleted) {
                deleteMessage(event.id)
            }
            is ReactionsEvent -> if (event.peerId == peerId) {
                onReactionsChanged(event)
            }
        }
    }

    private fun addWrappedNotSentMessage(peerId: Int, randomId: Int, text: String, hasAttachmentsOrForwarded: Boolean) {
        val message = Message(
                peerId = peerId,
                text = text,
                date = time(),
                fromId = SessionProvider.userId,
                out = 1,
                randomId = randomId
        )
        val wrappedMessage = WrappedMessage(
                message = message,
                sent = false,
                hasAttachmentsOrForwarded = hasAttachmentsOrForwarded
        )
        val count = messages.size
        messages.add(wrappedMessage)
        interactionsLiveData.value = Wrapper(Interaction(Interaction.Type.ADD, count, arrayListOf(wrappedMessage)))
    }

    override fun onCleared() {
        historyRequest?.dispose()
        super.onCleared()
        eventsDisposable.dispose()
        repo.destroy()
    }

    protected fun getRandomId() = Random.nextInt()

    protected open fun lw(s: String, throwable: Throwable? = null) {
        L.tag(TAG)
                .throwable(throwable)
                .log(s)
    }

    protected open fun ld(s: String) {
        L.tag(TAG).debug().log(s)
    }

    protected open fun l(s: String) {
        L.tag(TAG).log(s)
    }

    companion object {
        private const val ANCHOR_CONTEXT = 20

        val USER_ALL = User(
                domain = "all",
                firstName = "all",
                lastName = ""
        )
        val USER_ONLINE = User(
                domain = "online",
                firstName = "online",
                lastName = ""
        )

        const val COUNT = 50

        const val ACTIVITY_TYPING = "typing"
        const val ACTIVITY_VOICE = "audiomessage"
        const val ACTIVITY_NONE = "none"

        private const val TAG = "chat"
    }
}