/*
 * xviii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 * Copyright (C) 2026  RedFox3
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

package ru.dm1sh.xix.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.BuildConfig
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.databinding.FragmentSearchBinding
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.utils.notifications.NotificationUtils
import ru.dm1sh.xix.utils.showError
import ru.dm1sh.xix.utils.subscribeSearch
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import javax.inject.Inject

class SearchFragment : BaseFragment<FragmentSearchBinding>() {

    @Inject
    lateinit var viewModelFactory: SearchViewModel.Factory
    private lateinit var viewModel: SearchViewModel

    private val adapter by lazy {
        SearchAdapter(requireContext(), ::onClick, ::onLongClick)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentSearchBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initRecycler()
        App.appComponent?.inject(this)
        if (arguments?.getBoolean("embedded") == true) binding.search.rlSearch.visibility = View.GONE
        viewModel = ViewModelProviders.of(this, viewModelFactory)[SearchViewModel::class.java]

        binding.apply {
            search.etSearch.doOnTextChanged { text, _, _, _ -> viewModel.onQueryChanged(text?.toString().orEmpty()) }
            search.etSearch.subscribeSearch(true, viewModel::search)
            search.etSearch.setOnEditorActionListener { _, _, _ ->
                viewModel.search(search.etSearch.text.toString())
                activity?.let { hideKeyboard(it) }
                true
            }
            search.ivDelete.setOnClickListener { search.etSearch.setText("") }
            ivEmptyView.paint(Munch.color.color50)

            search.ivDelete.paint(Munch.color.colorDark(50))
            search.ivBack.paint(Munch.color.colorDark(50))
            search.ivBack.setOnClickListener { onBackPressed() }
            search.rlSearch.background.mutate().paint(Munch.color.color20)

            rvSearch.applyBottomInsetPadding()
            if (arguments?.getBoolean("embedded") != true) search.rlSearch.applyTopInsetMargin()
        }
    }

    fun setQuery(query: String) {
        val input = _binding?.search?.etSearch ?: return
        if (input.text.toString() != query) input.setText(query)
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getResult().observe(viewLifecycleOwner, ::updateResults)
    }

    private fun updateResults(data: Wrapper<ArrayList<SearchResult>>) {
        if (data.data != null) {
            adapter.update(data.data)
        } else {
            showError(context, data.error ?: getString(R.string.error))
        }
    }

    private fun onClick(dialog: SearchResult) {
        if (dialog.peerId in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            ChatOwnerFactory.launch(context, dialog.peerId.toInt())
        } else {
            showError(context, getString(R.string.search_peer_too_large))
        }
    }

    private fun onLongClick(dialog: SearchResult) {
        if (BuildConfig.DEBUG && dialog.peerId in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            val original = Dialog(dialog.peerId.toInt(), 0, dialog.title, dialog.photo, "", 0,
                false, true, 0, dialog.isOnline, false, false, null)
            NotificationUtils.showTestMessageNotification(requireContext(), original)
        }
    }

    private fun initRecycler() = with(binding) {
        rvSearch.layoutManager = LinearLayoutManager(context)
        rvSearch.adapter = adapter
        rvSearch.setOnTouchListener { _, _ ->
            activity?.let { hideKeyboard(it) }
            false
        }
        adapter.emptyView = llEmptyView
    }

    companion object {

        fun newInstance() = SearchFragment()
    }
}