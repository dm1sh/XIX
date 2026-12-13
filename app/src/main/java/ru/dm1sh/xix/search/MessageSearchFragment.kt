package ru.dm1sh.xix.search

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import androidx.core.widget.doOnTextChanged
import com.google.gson.annotations.SerializedName
import io.reactivex.disposables.Disposable
import javax.inject.Inject
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.FragmentMessageSearchBinding
import ru.dm1sh.xix.databinding.ItemMessageSearchResultBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.utils.focusAndShowKeyboard
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.subscribeSmart

class MessageSearchFragment : BaseFragment<FragmentMessageSearchBinding>() {
    @Inject lateinit var api: ApiService
    private val handler = Handler(Looper.getMainLooper())
    private var request: Disposable? = null
    private var openRequest: Disposable? = null
    private var pending: Runnable? = null
    private var generation = 0
    private var query = ""
    private var loading = false
    private var hasMore = false
    private var nextOffset = 0
    private val entries = arrayListOf<MessageSearchRow>()
    private val peerId get() = arguments?.getInt(ARG_PEER_ID)?.takeIf { it != 0 }
    private val rows = object : BaseAdapter() {
        override fun getCount() = entries.size
        override fun getItem(position: Int) = entries[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val b = if (convertView == null) ItemMessageSearchResultBinding.inflate(layoutInflater, parent, false)
                    else ItemMessageSearchResultBinding.bind(convertView)
            val row = entries[position]
            b.title.text = row.title
            b.body.text = row.body
            b.avatar.load(row.photo)
            return b.root
        }
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentMessageSearchBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        if (arguments?.getBoolean("embedded") == true) binding.search.rlSearch.visibility = View.GONE
        else binding.search.rlSearch.applyTopInsetMargin()
        binding.results.applyBottomInsetPadding()
        binding.status.visibility = View.GONE
        binding.more.visibility = View.GONE
        binding.search.rlSearch.background.mutate().paint(Munch.color.color20)
        binding.search.ivDelete.paint(Munch.color.colorDark(50))
        binding.search.ivBack.paint(Munch.color.colorDark(50))
        binding.results.adapter = rows
        binding.search.ivBack.setOnClickListener { onBackPressed() }
        binding.search.ivDelete.setOnClickListener { binding.search.etSearch.setText("") }
        binding.search.etSearch.doOnTextChanged { text, _, _, _ -> setSearch(text?.toString()?.trim().orEmpty()) }
        binding.search.etSearch.setOnEditorActionListener { _, _, _ ->
            pending?.let(handler::removeCallbacks)
            if (query.isNotEmpty()) search(0, generation)
            activity?.let { hideKeyboard(it) }
            true
        }
        binding.results.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(view: AbsListView?, scrollState: Int) = Unit
            override fun onScroll(view: AbsListView?, first: Int, visible: Int, total: Int) {
                if (visible > 0 && total > 0 && first + visible >= total - 5 && hasMore && !loading) {
                    search(nextOffset, generation)
                }
            }
        })
        binding.results.setOnItemClickListener { _, _, index, _ -> entries.getOrNull(index)?.let(::openMessage) }
        if (arguments?.getBoolean("embedded") == true) {
            view.post { (parentFragment as? SearchHubFragment)?.onSearchPageReady(this) }
        } else if (savedInstanceState == null) {
            focusAndShowKeyboard(binding.search.etSearch)
        }
    }

    fun activateQuery(value: String) {
        val input = _binding?.search?.etSearch ?: return
        if (input.text.toString() != value) input.setText(value)
        pending?.let(handler::removeCallbacks)
        pending = null
        if (query.isNotEmpty() && entries.isEmpty() && !loading) search(0, generation)
    }

    fun setQuery(query: String) {
        val input = _binding?.search?.etSearch ?: return
        if (input.text.toString() != query) input.setText(query)
    }

    private fun setSearch(value: String) {
        query = value
        generation++
        request?.dispose()
        pending?.let(handler::removeCallbacks)
        loading = false
        hasMore = false
        nextOffset = 0
        entries.clear()
        rows.notifyDataSetChanged()
        if (query.isNotEmpty()) {
            val token = generation
            pending = Runnable { search(0, token) }.also { handler.postDelayed(it, 300) }
        }
    }

    private fun search(offset: Int, token: Int) {
        if (query.isEmpty() || (loading && offset > 0)) return
        request?.dispose()
        loading = true
        val text = query
        request = api.searchMessages(text, peerId, PAGE_SIZE, offset).subscribeSmart({ result ->
            if (token != generation || text != query || _binding == null) return@subscribeSmart
            if (offset == 0) entries.clear()
            entries.addAll(result.toRows())
            nextOffset = offset + result.items.size
            hasMore = result.items.size == PAGE_SIZE && nextOffset.toLong() < result.count
            loading = false
            rows.notifyDataSetChanged()
        }, { error ->
            if (token == generation && _binding != null) {
                loading = false
                hasMore = false
                showError(context, error)
            }
        })
    }

    private fun openMessage(row: MessageSearchRow) {
        val item = row.item
        if (item.peerId !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            showError(context, getString(R.string.search_peer_too_large))
            return
        }
        val peer = item.peerId.toInt()
        val knownTitle = if (peerId == peer) arguments?.getString(ARG_TITLE).orEmpty().ifBlank { row.conversationTitle } else row.conversationTitle
        val knownPhoto = if (peerId == peer) arguments?.getString(ARG_PHOTO) ?: row.conversationPhoto else row.conversationPhoto
        if (knownTitle.isNotBlank()) {
            ChatActivity.openAtMessage(context, peer, item.id, knownTitle, knownPhoto)
            return
        }
        openRequest?.dispose()
        openRequest = api.getConversationsById(peer.toString(), "photo_100").subscribeSmart({ response ->
            if (_binding == null) return@subscribeSmart
            val conversation = response.items.firstOrNull { it.peer?.id == peer }
            val user = response.profiles.firstOrNull { it.id == peer }
            ChatActivity.openAtMessage(context, peer, item.id,
                conversation?.chatSettings?.title ?: user?.fullName.orEmpty(),
                conversation?.chatSettings?.photo?.photo100 ?: user?.photo100)
        }, { error -> if (_binding != null) showError(context, error) })
    }

    override fun onDestroyView() {
        generation++
        pending?.let(handler::removeCallbacks)
        request?.dispose()
        openRequest?.dispose()
        super.onDestroyView()
    }

    companion object {
        private const val ARG_PEER_ID = "peerId"
        private const val ARG_TITLE = "title"
        private const val ARG_PHOTO = "photo"
        private const val PAGE_SIZE = 100
        fun createArgs(peerId: Int = 0, title: String? = null, photo: String? = null) = Bundle().apply {
            putInt(ARG_PEER_ID, peerId)
            putString(ARG_TITLE, title)
            putString(ARG_PHOTO, photo)
        }
    }
}

data class MessageSearchItem(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("peer_id") val peerId: Long = 0,
    @SerializedName("from_id") val fromId: Long = 0,
    @SerializedName("text") val text: String = ""
)

data class MessageSearchRow(val item: MessageSearchItem, val title: String, val photo: String?, val body: String,
                            val conversationTitle: String, val conversationPhoto: String?)

data class MessageSearchResponse(
    val count: Long = 0,
    val items: List<MessageSearchItem> = emptyList(),
    val profiles: List<SearchUser> = emptyList(),
    val groups: List<SearchGroup> = emptyList(),
    val conversations: List<SearchConversation> = emptyList()
) {
    fun toRows(): List<MessageSearchRow> {
        val peers = SearchConversations(conversations, profiles, groups).toResults().associateBy { it.peerId }
        val users = profiles.associateBy { it.id }
        val communities = groups.associateBy { it.id }
        return items.map { item ->
            val peer = peers[item.peerId] ?: users[item.peerId]?.toResult()
                ?: if (item.peerId < 0 && item.peerId != Long.MIN_VALUE)
                    communities[-item.peerId]?.let { SearchResult(item.peerId, it.name.orEmpty(), it.photo) } else null
            val sender = users[item.fromId]?.toResult()
                ?: if (item.fromId < 0 && item.fromId != Long.MIN_VALUE)
                    communities[-item.fromId]?.let { SearchResult(item.fromId, it.name.orEmpty(), it.photo) } else null
            val peerTitle = peer?.title?.takeUnless { it == "id${item.peerId}" }.orEmpty()
            val senderTitle = sender?.title.orEmpty()
            MessageSearchRow(item, senderTitle.ifBlank { peerTitle }, sender?.photo ?: peer?.photo,
                listOfNotNull(peerTitle.takeIf { it.isNotBlank() && it != senderTitle }, item.text.takeIf { it.isNotBlank() }).joinToString(" · "),
                peerTitle, peer?.photo)
        }
    }
}
