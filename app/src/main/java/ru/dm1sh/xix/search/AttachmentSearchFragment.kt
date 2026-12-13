package ru.dm1sh.xix.search

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.doOnTextChanged
import io.reactivex.disposables.Disposable
import javax.inject.Inject
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentMessageSearchBinding
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.background.music.models.Track
import ru.dm1sh.xix.background.music.services.MusicService
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.showLinkActions
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.focusAndShowKeyboard
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.utils.subscribeSmart
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.web.VideoPlayer

/** Searches all pages of a conversation's link or document history. */
class AttachmentSearchFragment : BaseFragment<FragmentMessageSearchBinding>() {
    @Inject lateinit var api: ApiService
    private val handler = Handler(Looper.getMainLooper())
    private var request: Disposable? = null
    private var pending: Runnable? = null
    private var generation = 0
    private var query = ""
    private data class Match(val label: String, val url: String?, val messageId: Long, val attachment: Attachment)
    private val matches = arrayListOf<Match>()
    private val seenCursors = mutableSetOf<String>()
    private lateinit var listAdapter: ArrayAdapter<String>
    private val peerId get() = arguments?.getInt(ARG_PEER_ID) ?: 0
    private val kind get() = arguments?.getString(ARG_KIND).orEmpty()

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentMessageSearchBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        binding.search.rlSearch.applyTopInsetMargin()
        binding.results.applyBottomInsetPadding()
        listAdapter = ArrayAdapter(requireContext(), R.layout.item_search_text, android.R.id.text1, arrayListOf<String>())
        binding.results.adapter = listAdapter
        binding.search.etSearch.setHint(when (kind) { "doc" -> R.string.search_files; "link" -> R.string.search_links; else -> R.string.search_hint })
        binding.status.visibility = View.GONE
        binding.search.rlSearch.background.mutate().paint(Munch.color.color20)
        binding.search.ivDelete.paint(Munch.color.colorDark(50))
        binding.search.ivBack.paint(Munch.color.colorDark(50))
        binding.search.ivBack.setOnClickListener { onBackPressed() }
        binding.search.ivDelete.setOnClickListener { binding.search.etSearch.setText("") }
        binding.search.etSearch.doOnTextChanged { text, _, _, _ ->
            query = text?.toString()?.trim().orEmpty()
            generation++
            request?.dispose()
            pending?.let(handler::removeCallbacks)
            seenCursors.clear()
            matches.clear()
            listAdapter.clear()
            if (query.isNotEmpty()) {
                val token = generation
                pending = Runnable { scan(null, token) }.also { handler.postDelayed(it, 400) }
            }
        }
        binding.search.etSearch.setOnEditorActionListener { _, _, _ ->
            pending?.let(handler::removeCallbacks)
            if (query.isNotEmpty()) {
                generation++
                request?.dispose()
                matches.clear()
                seenCursors.clear()
                listAdapter.clear()
                scan(null, generation)
            }
            activity?.let { hideKeyboard(it) }
            true
        }
        if (savedInstanceState == null) focusAndShowKeyboard(binding.search.etSearch)
        binding.results.setOnItemClickListener { _, _, index, _ ->
            val match = matches.getOrNull(index) ?: return@setOnItemClickListener
            when (kind) {
                "audio" -> {
                    val tracks = ArrayList(matches.mapNotNull { it.attachment.audio?.let { Track(it) } })
                    val selected = match.attachment.audio?.let { Track(it) } ?: return@setOnItemClickListener
                    MusicService.launch(context?.applicationContext, tracks, tracks.indexOf(selected))
                }
                "video" -> match.attachment.video?.let { video ->
                    api.getVideos(video.videoIdWithKey).subscribeSmart({ result ->
                        val player = result.items.firstOrNull()?.player ?: video.player
                        if (player != null) VideoPlayer.open(context, player, ignoreNative = true, accessKey = video.accessKey)
                        else showError(context, getString(R.string.not_playable_video))
                    }, { showError(context, it) })
                }
                else -> match.url?.let { BrowsingUtils.openUrl(context, it) }
            }
        }
        binding.results.setOnItemLongClickListener { _, _, index, _ ->
            val match = matches.getOrNull(index) ?: return@setOnItemLongClickListener false
            if (kind == "link" && !match.url.isNullOrBlank()) {
                val goToMessage: (() -> Unit)? = if (match.messageId > 0L) {
                    { ChatActivity.openAtMessage(context, peerId, match.messageId) }
                } else null
                showLinkActions(context, match.url, goToMessage)
                true
            } else if (match.messageId > 0L) {
                ChatActivity.openAtMessage(context, peerId, match.messageId)
                true
            } else false
        }
    }

    private fun scan(cursor: String?, token: Int) {
        if (cursor != null && !seenCursors.add(cursor)) {
            showError(context, getString(R.string.search_repeated_cursor))
            return
        }
        val text = query
        request = api.getHistoryAttachments(peerId, kind, 200, cursor).subscribeSmart({ response ->
            if (token != generation || text != query || _binding == null) return@subscribeSmart
            response.items.forEach { container ->
                val attachment = container.attachment ?: return@forEach
                val item = when (kind) {
                    "doc" -> attachment.doc?.let { it.title.orEmpty() to it.url }
                    "link" -> attachment.link?.let { listOf(it.title, it.caption, it.url).filterNotNull().joinToString(" · ") to it.url }
                    "audio" -> attachment.audio?.let { listOfNotNull(it.artist, it.title).joinToString(" · ") to it.url }
                    "video" -> attachment.video?.let { it.title.orEmpty() to it.link }
                    else -> null
                }
                if (item != null && item.first.contains(text, ignoreCase = true)) {
                    val match = Match(item.first, item.second, container.messageId, attachment)
                    if (match in matches) return@forEach
                    matches.add(match)
                    listAdapter.add(item.first)
                }
            }
            val next = response.nextFrom
            if (!next.isNullOrEmpty()) scan(next, token)

        }, { error ->
            if (token == generation && _binding != null) showError(context, error)
        })
    }

    override fun onDestroyView() {
        generation++
        pending?.let(handler::removeCallbacks)
        request?.dispose()
        super.onDestroyView()
    }

    companion object {
        private const val ARG_PEER_ID = "peerId"
        private const val ARG_KIND = "kind"
        fun createArgs(peerId: Int, kind: String) = Bundle().apply {
            putInt(ARG_PEER_ID, peerId)
            putString(ARG_KIND, kind)
        }
    }
}
