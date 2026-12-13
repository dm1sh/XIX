package ru.dm1sh.xix.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter
import androidx.viewpager.widget.ViewPager
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.databinding.FragmentSearchHubBinding
import ru.dm1sh.xix.uikit.Munch
import ru.dm1sh.xix.uikit.extensions.applyTopInsetMargin
import ru.dm1sh.xix.uikit.paint
import ru.dm1sh.xix.utils.focusAndShowKeyboard
import ru.dm1sh.xix.utils.hideKeyboard

class SearchHubFragment : BaseFragment<FragmentSearchHubBinding>() {
    private var pagerAdapter: SearchPagerAdapter? = null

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
        if (savedInstanceState == null) focusAndShowKeyboard(binding.search.etSearch)

        // Remove children saved by the previous, non-pager implementation on upgrade.
        val obsolete = childFragmentManager.fragments.filter { it.tag == "messages" || it.tag == "contacts" }
        if (obsolete.isNotEmpty()) {
            childFragmentManager.beginTransaction().apply { obsolete.forEach { remove(it) } }.commitNow()
        }
        val adapter = SearchPagerAdapter(childFragmentManager)
        pagerAdapter = adapter
        binding.searchPager.adapter = adapter
        binding.tabs.setupWithViewPager(binding.searchPager)
        binding.tabs.setSelectedTabIndicatorColor(Munch.color.color)
        binding.tabs.setTabTextColors(ContextCompat.getColor(requireContext(), R.color.minor_text), Munch.color.color)
        binding.searchPager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
            override fun onPageSelected(position: Int) { activateCurrentPage() }
        })
        binding.searchPager.setCurrentItem(savedInstanceState?.getInt("selected", 0) ?: 0, false)
        activateCurrentPage()
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        activateCurrentPage()
    }

    internal fun onSearchPageReady(fragment: Fragment) {
        val binding = _binding ?: return
        if (pagerAdapter?.pageAt(binding.searchPager.currentItem) === fragment) activateCurrentPage()
    }

    private fun updateQuery(query: String) {
        val binding = _binding ?: return
        when (val page = pagerAdapter?.pageAt(binding.searchPager.currentItem)) {
            is MessageSearchFragment -> page.setQuery(query)
            is SearchFragment -> page.setQuery(query)
        }
    }

    private fun activateCurrentPage() {
        val binding = _binding ?: return
        val query = binding.search.etSearch.text?.toString().orEmpty()
        when (val page = pagerAdapter?.pageAt(binding.searchPager.currentItem)) {
            is MessageSearchFragment -> page.activateQuery(query)
            is SearchFragment -> page.activateQuery(query)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("query", _binding?.search?.etSearch?.text?.toString().orEmpty())
        outState.putInt("selected", _binding?.searchPager?.currentItem ?: 0)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        binding.searchPager.adapter = null
        pagerAdapter = null
        super.onDestroyView()
    }

    private inner class SearchPagerAdapter(fm: FragmentManager) :
        FragmentStatePagerAdapter(fm, FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
        private val pages = mutableMapOf<Int, Fragment>()
        override fun getCount() = 2
        override fun getPageTitle(position: Int) = getString(
            if (position == 0) R.string.search_tab_messages else R.string.search_tab_contacts)
        override fun getItem(position: Int): Fragment =
            (if (position == 0) MessageSearchFragment() else SearchFragment()).apply {
                arguments = Bundle().apply { putBoolean("embedded", true) }
            }
        override fun instantiateItem(container: ViewGroup, position: Int): Any =
            super.instantiateItem(container, position).also { pages[position] = it as Fragment }
        override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
            pages.remove(position)
            super.destroyItem(container, position, obj)
        }
        fun pageAt(position: Int): Fragment? = pages[position]
    }
}
