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
import ru.dm1sh.xix.utils.BrowsingUtils
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.utils.subscribeSmart
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding

/** Searches all pages of a conversation's link or document history. */
class AttachmentSearchFragment : BaseFragment<FragmentMessageSearchBinding>() {
    @Inject lateinit var api: ApiService
    private val handler = Handler(Looper.getMainLooper())
    private var request: Disposable? = null
    private var pending: Runnable? = null
    private var generation = 0
    private var query = ""
    private val matches = arrayListOf<Triple<String, String, Long>>()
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
        listAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, arrayListOf<String>())
        binding.results.adapter = listAdapter
        binding.search.etSearch.setHint(if (kind == "doc") R.string.search_files else R.string.search_links)
        binding.status.setText(R.string.search_attachments_hint)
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
            if (query.isEmpty()) binding.status.setText(R.string.search_attachments_hint)
            else {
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
        binding.results.setOnItemClickListener { _, _, index, _ ->
            matches.getOrNull(index)?.second?.let { BrowsingUtils.openUrl(context, it) }
        }
        binding.results.setOnItemLongClickListener { _, _, index, _ ->
            val id = matches.getOrNull(index)?.third ?: 0L
            if (id > 0L) {
                ChatActivity.openAtMessage(context, peerId, id)
                true
            } else false
        }
    }

    private fun scan(cursor: String?, token: Int) {
        if (cursor != null && !seenCursors.add(cursor)) {
            binding.status.setText(R.string.search_repeated_cursor)
            return
        }
        val text = query
        binding.status.setText(R.string.search_loading)
        request = api.getHistoryAttachments(peerId, kind, 200, cursor).subscribeSmart({ response ->
            if (token != generation || text != query || _binding == null) return@subscribeSmart
            response.items.forEach { container ->
                val attachment = container.attachment ?: return@forEach
                val item = if (kind == "doc") {
                    attachment.doc?.let { (it.title.orEmpty() to it.url.orEmpty()) }
                } else {
                    attachment.link?.let { (listOf(it.title, it.caption, it.url).filterNotNull().joinToString(" · ") to it.url.orEmpty()) }
                }
                if (item != null && item.first.contains(text, ignoreCase = true) && item.second.isNotBlank()) {
                    val match = Triple(item.first, item.second, container.messageId)
                    if (match in matches) return@forEach
                    matches.add(match)
                    listAdapter.add(item.first)
                }
            }
            val next = response.nextFrom
            if (!next.isNullOrEmpty()) scan(next, token)
            else binding.status.text = getString(R.string.search_attachments_matches, matches.size)
        }, { error ->
            if (token == generation && _binding != null) binding.status.text = error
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
