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
import ru.dm1sh.xix.chats.messages.chat.usual.ChatActivity
import ru.dm1sh.xix.databinding.FragmentMessageSearchBinding
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.utils.subscribeSmart
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding

/** VK message search. Requests and results are tied to the current query. */
class MessageSearchFragment : BaseFragment<FragmentMessageSearchBinding>() {
    @Inject lateinit var api: ApiService
    private val handler = Handler(Looper.getMainLooper())
    private var request: Disposable? = null
    private var pending: Runnable? = null
    private var generation = 0
    private var query = ""
    private val entries = arrayListOf<MessageSearchItem>()
    private var hasMore = false
    private val peerId get() = arguments?.getInt(ARG_PEER_ID)?.takeIf { it != 0 }
    private lateinit var listAdapter: ArrayAdapter<String>

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentMessageSearchBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        if (arguments?.getBoolean("embedded") == true) binding.search.rlSearch.visibility = View.GONE
        if (arguments?.getBoolean("embedded") != true) binding.search.rlSearch.applyTopInsetMargin()
        binding.results.applyBottomInsetPadding()
        listAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_2, android.R.id.text1, arrayListOf<String>())
        binding.results.adapter = listAdapter
        binding.search.rlSearch.background.paint(Munch.color.color20)
        binding.search.ivDelete.paint(Munch.color.colorDark(50))
        binding.search.ivBack.paint(Munch.color.colorDark(50))
        binding.search.ivBack.setOnClickListener { onBackPressed() }
        binding.search.ivDelete.setOnClickListener { binding.search.etSearch.setText("") }
        binding.search.etSearch.doOnTextChanged { text, _, _, _ ->
            query = text?.toString()?.trim().orEmpty()
            generation++
            request?.dispose()
            pending?.let(handler::removeCallbacks)
            entries.clear()
            listAdapter.clear()
            binding.more.visibility = View.GONE
            if (query.isNotEmpty()) {
                val token = generation
                pending = Runnable { search(0, token) }.also { handler.postDelayed(it, 300) }
            } else binding.status.setText(R.string.search_messages_hint)
        }
        binding.search.etSearch.setOnEditorActionListener { _, _, _ ->
            pending?.let(handler::removeCallbacks)
            if (query.isNotEmpty()) search(0, generation)
            activity?.let { hideKeyboard(it) }
            true
        }
        binding.more.setOnClickListener { if (hasMore) search(entries.size, generation) }
        binding.results.setOnItemClickListener { _, _, index, _ ->
            val item = entries.getOrNull(index) ?: return@setOnItemClickListener
            if (item.peerId !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
                showError(context, getString(R.string.search_peer_too_large))
            } else {
                ChatActivity.openAtMessage(context, item.peerId.toInt(), item.id)
            }
        }
    }

    fun setQuery(query: String) {
        val input = _binding?.search?.etSearch ?: return
        if (input.text.toString() != query) input.setText(query)
    }

    private fun search(offset: Int, token: Int) {
        request?.dispose()
        val text = query
        binding.status.setText(R.string.search_loading)
        request = api.searchMessages(text, peerId, PAGE_SIZE, offset).subscribeSmart({ result ->
            if (token != generation || text != query || _binding == null) return@subscribeSmart
            if (offset == 0) entries.clear()
            entries.addAll(result.items)
            listAdapter.clear()
            listAdapter.addAll(entries.map { "id${it.peerId} · ${it.text}" })
            hasMore = result.items.size == PAGE_SIZE && entries.size.toLong() < result.count
            binding.more.visibility = if (hasMore) View.VISIBLE else View.GONE
            binding.status.text = getString(R.string.search_matches, entries.size)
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
        private const val PAGE_SIZE = 100
        fun createArgs(peerId: Int = 0) = Bundle().apply { putInt(ARG_PEER_ID, peerId) }
    }
}

data class MessageSearchItem(
    @com.google.gson.annotations.SerializedName("id") val id: Long = 0,
    @com.google.gson.annotations.SerializedName("peer_id") val peerId: Long = 0,
    @com.google.gson.annotations.SerializedName("text") val text: String = ""
)
