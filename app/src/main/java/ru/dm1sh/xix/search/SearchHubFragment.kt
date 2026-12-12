package ru.dm1sh.xix.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.tabs.TabLayout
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
        binding.tabs.applyTopInsetMargin()
        binding.tabs.setSelectedTabIndicatorColor(Munch.color.color)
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
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected", _binding?.tabs?.selectedTabPosition?.coerceAtLeast(0) ?: 0)
        super.onSaveInstanceState(outState)
    }
}
