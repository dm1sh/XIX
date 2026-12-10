package ru.dm1sh.xix.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import javax.inject.Inject
import io.reactivex.disposables.Disposable
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentMessageSearchBinding
import ru.dm1sh.xix.network.ApiService
import ru.dm1sh.xix.utils.subscribeSmart

/** Read-only context for IDs which the legacy chat cannot yet represent. */
class LargeIdMessageContextFragment : BaseFragment<FragmentMessageSearchBinding>() {
    @Inject lateinit var api: ApiService
    private var request: Disposable? = null
    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentMessageSearchBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.appComponent?.inject(this)
        binding.search.root.visibility = View.GONE
        binding.more.visibility = View.GONE
        binding.status.setText(R.string.search_loading)
        val peer = arguments?.getLong(ARG_PEER) ?: 0L
        val target = arguments?.getLong(ARG_MESSAGE) ?: 0L
        if (peer == 0L || target <= 0L) {
            binding.status.setText(R.string.search_context_unavailable)
            return
        }
        request = api.getLargeIdMessageContext(peer, target, 50, -20).subscribeSmart({ response ->
            if (_binding == null) return@subscribeSmart
            val messages = response.items.reversed()
            val selected = messages.indexOfFirst { it.id == target }
            val rows = messages.map { (if (it.id == target) "▶ " else "") + it.text }
            binding.results.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, rows)
            binding.status.setText(if (selected >= 0) R.string.search_context_read_only else R.string.search_context_unavailable)
            if (selected >= 0) binding.results.post { _binding?.results?.setSelection(selected) }
        }, { error -> if (_binding != null) binding.status.text = error })
    }

    override fun onDestroyView() {
        request?.dispose()
        super.onDestroyView()
    }

    companion object {
        private const val ARG_PEER = "peerId64"
        private const val ARG_MESSAGE = "messageId64"
        fun createArgs(peer: Long, message: Long) = Bundle().apply {
            putLong(ARG_PEER, peer)
            putLong(ARG_MESSAGE, message)
        }
    }
}
