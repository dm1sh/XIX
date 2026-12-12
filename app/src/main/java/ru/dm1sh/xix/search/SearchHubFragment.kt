package ru.dm1sh.xix.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.tabs.TabLayout
import androidx.core.widget.doOnTextChanged
import androidx.core.content.ContextCompat
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.hideKeyboard
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentSearchHubBinding
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin

/** Hosts the two existing searches without changing their request behaviour. */
class SearchHubFragment : BaseFragment<FragmentSearchHubBinding>() {
    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentSearchHubBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.search.rlSearch.applyTopInsetMargin()
        binding.search.rlSearch.background.mutate().paint(Munch.color.color20)
        binding.search.ivDelete.paint(Munch.color.colorDark(50))
        binding.search.ivBack.paint(Munch.color.colorDark(50))
        binding.search.ivBack.setOnClickListener { onBackPressed() }
        binding.search.ivDelete.setOnClickListener { binding.search.etSearch.setText("") }
        binding.search.etSearch.setText(savedInstanceState?.getString("query").orEmpty())
        binding.search.etSearch.doOnTextChanged { text, _, _, _ -> updateQuery(text?.toString().orEmpty()) }
        binding.search.etSearch.setOnEditorActionListener { _, _, _ ->
            activity?.let { hideKeyboard(it) }
            true
        }
        binding.tabs.setSelectedTabIndicatorColor(Munch.color.color)
        binding.tabs.setTabTextColors(ContextCompat.getColor(requireContext(), R.color.minor_text), Munch.color.color)
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.search_tab_messages))
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.search_tab_contacts))
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) { showSearch(tab.position) }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        val selected = savedInstanceState?.getInt("selected", 0) ?: 0
        binding.tabs.getTabAt(selected)?.select()
        showSearch(selected)
    }

    private fun showSearch(position: Int) {
        val tag = if (position == 0) "messages" else "contacts"
        val manager = childFragmentManager
        val transaction = manager.beginTransaction()
        manager.fragments.forEach { transaction.hide(it) }
        val existing = manager.findFragmentByTag(tag)
        if (existing != null) transaction.show(existing)
        else {
            val fragment = if (position == 0) MessageSearchFragment() else SearchFragment()
            fragment.arguments = Bundle().apply { putBoolean("embedded", true) }
            transaction.add(R.id.searchContent, fragment, tag)
        }
        transaction.commitNow()
        updateQuery(binding.search.etSearch.text?.toString().orEmpty())
    }

    private fun updateQuery(query: String) {
        val tag = if (binding.tabs.selectedTabPosition == 0) "messages" else "contacts"
        when (val child = childFragmentManager.findFragmentByTag(tag)) {
            is MessageSearchFragment -> child.setQuery(query)
            is SearchFragment -> child.setQuery(query)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("query", _binding?.search?.etSearch?.text?.toString().orEmpty())
        outState.putInt("selected", _binding?.tabs?.selectedTabPosition?.coerceAtLeast(0) ?: 0)
        super.onSaveInstanceState(outState)
    }
}
