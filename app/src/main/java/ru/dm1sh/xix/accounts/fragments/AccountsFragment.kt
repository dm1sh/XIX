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

package ru.dm1sh.xix.accounts.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.LinearLayoutManager
import ru.dm1sh.xix.App
import ru.dm1sh.xix.R
import ru.dm1sh.xix.accounts.adapters.AccountsAdapter
import ru.dm1sh.xix.accounts.viewmodel.AccountsViewModel
import ru.dm1sh.xix.background.longpoll.services.NotificationService
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chatowner.ChatOwnerFactory
import ru.dm1sh.xix.databinding.FragmentAccountsBinding
import ru.dm1sh.xix.login.LoginActivity
import ru.dm1sh.xix.utils.FakeData
import ru.dm1sh.xix.utils.restartApp
import ru.dm1sh.xix.utils.showDeleteDialog
import ru.dm1sh.xix.utils.showWarnConfirm
import ru.dm1sh.xix.core.accounts.model.Account
import ru.dm1sh.xix.uikit.extensions.applyBottomInsetPadding
import ru.dm1sh.xix.uikit.extensions.fadeIn
import ru.dm1sh.xix.uikit.extensions.show
import javax.inject.Inject

class AccountsFragment : BaseFragment<FragmentAccountsBinding>() {

    @Inject
    lateinit var viewModelFactory: AccountsViewModel.Factory
    private lateinit var viewModel: AccountsViewModel

    private val adapter by lazy {
        AccountsAdapter(requireContext(), ::onDeleteClick, ::onViewClick, ::onActivateClick)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentAccountsBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setHasOptionsMenu(true)
        initRecyclerView()
        App.appComponent?.inject(this)
        viewModel = ViewModelProviders.of(this, viewModelFactory)[AccountsViewModel::class.java]

        binding.apply {
            btnAddAccount.setOnClickListener {
                LoginActivity.launchForNewAccount(context)
            }
            btnLogOutAll.setOnClickListener { onLogOutAll() }
            nsvContent.applyBottomInsetPadding()
        }

    }

    private fun updateAccounts(accounts: List<Account>) {
        if (FakeData.ENABLED) {
            adapter.update(FakeData.accounts)
        } else {
            adapter.update(accounts)
        }
        binding.apply {
            llContent.show()
            llContent.fadeIn(200L)
        }
    }

    private fun initRecyclerView() {
        binding.apply {
            rvAccounts.layoutManager = LinearLayoutManager(context)
            rvAccounts.adapter = adapter
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel.getAccounts().observe(::updateAccounts)
        viewModel.getAccountSwitched().observe {
            restartApp(context, getString(R.string.restart_app))
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadAccounts()
    }

    private fun onDeleteClick(account: Account) {
        if (account.isActive) return

        showDeleteDialog(context, getString(R.string.this_account)) { viewModel.deleteAccount(account) }
    }

    private fun onViewClick(account: Account) {
        if (account.isActive) return

        ChatOwnerFactory.launch(context, account.userId)
    }

    private fun onActivateClick(account: Account) {
        if (account.isActive) return

        viewModel.switchTo(account)
    }

    private fun onLogOutAll() {
        showWarnConfirm(context, getString(R.string.accounts_log_out_all_accounts), getString(R.string.logout)) { logout ->
            if (logout) {
                NotificationService.stop(context)
                viewModel.logOutAll()
                restartApp(context, getString(R.string.restart_app))
            }
        }
    }

    companion object {
        fun newInstance() = AccountsFragment()
    }
}