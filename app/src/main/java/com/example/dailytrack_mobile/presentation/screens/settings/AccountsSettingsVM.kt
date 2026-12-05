package com.example.dailytrack_mobile.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailytrack_mobile.data.remote.dto.AccountDto
import com.example.dailytrack_mobile.data.repository.MoneyRepository
import com.example.dailytrack_mobile.data.repository.isCcAccount
import com.example.dailytrack_mobile.presentation.util.Currencies
import com.example.dailytrack_mobile.presentation.util.CurrencyTotal
import com.example.dailytrack_mobile.presentation.util.totalsByCurrency
import com.example.dailytrack_mobile.presentation.util.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Settings → Accounts: every account, adding a savings account or a credit card,
 * deleting one (hidden, history kept, when it has transactions) and bringing a
 * hidden one back.
 */
@HiltViewModel
class AccountsSettingsVM @Inject constructor(
    private val repository: MoneyRepository
) : ViewModel() {

    data class State(
        val loading: Boolean = true,
        val loadError: String? = null,
        val savings: List<AccountDto> = emptyList(),
        val cards: List<AccountDto> = emptyList(),
        /** Deleted while they had transactions: hidden, and can be restored. */
        val deleted: List<AccountDto> = emptyList(),
        /** The account being deleted or restored right now. */
        val busy: String? = null,
        /** Adding one: the request is out. */
        val adding: Boolean = false,
        /** Why adding failed, shown in the sheet. */
        val addError: String? = null,
        /** Bumped each time one is added, so the sheet knows to close. */
        val addedCount: Int = 0,
        val message: String? = null
    ) {
        /** In rupees: accounts in another currency at today's rate. Tracked ones only, like Home and the web. */
        val savingsTotal: Double get() = savings.filter { it.balanceTracked }.sumOf { it.toRupees(it.balance ?: 0.0) }
        /** The same, a total per currency in its own money (BHD beside rupees). */
        val savingsByCurrency: List<CurrencyTotal>
            get() = totalsByCurrency(savings.filter { it.balanceTracked }.map { it.currency to (it.balance ?: 0.0) })
        val names: Set<String> get() = (savings + cards).map { it.account.lowercase() }.toSet()
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        load(force = true)
    }

    fun load(force: Boolean = false) {
        viewModelScope.launch {
            repository.getAccounts(forceRefresh = force)
                .onSuccess { accounts -> _state.update { it.withAccounts(accounts).copy(loading = false, loadError = null) } }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, loadError = e.message ?: "Couldn't load your accounts") }
                }
        }
        loadDeleted()
    }

    private fun loadDeleted() {
        viewModelScope.launch {
            repository.getDeletedAccounts().onSuccess { hidden ->
                _state.update { it.copy(deleted = hidden.sortedBy { a -> a.account.lowercase() }) }
            }
        }
    }

    /**
     * Deletes [account]: for good when it has no transactions, otherwise hidden
     * with its history kept, listed under Deleted accounts.
     */
    fun delete(account: AccountDto) {
        if (_state.value.busy != null) return
        _state.update { it.copy(busy = account.account) }
        viewModelScope.launch {
            repository.deleteAccount(account.account)
                .onSuccess { removal ->
                    _state.update { s ->
                        s.copy(
                            busy = null,
                            savings = s.savings.filterNot { it.account == account.account },
                            cards = s.cards.filterNot { it.account == account.account },
                            deleted = if (removal.deleted) s.deleted
                                else (s.deleted + account.copy(archived = true)).sortedBy { it.account.lowercase() },
                            message = if (removal.deleted) "${account.account} deleted"
                                else "${account.account} hidden; its ${removal.transactions} " +
                                    (if (removal.transactions == 1) "transaction stays" else "transactions stay")
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(busy = null, message = e.message ?: "Couldn't delete ${account.account}") } }
        }
    }

    /** Brings back an account that was deleted with its history kept. */
    fun restore(account: AccountDto) {
        if (_state.value.busy != null) return
        _state.update { it.copy(busy = account.account) }
        viewModelScope.launch {
            repository.restoreAccount(account.account)
                .onSuccess {
                    val all = repository.getCachedAccountDetails()
                    _state.update { s ->
                        s.withAccounts(all.ifEmpty { current() + account.copy(archived = false) }).copy(
                            busy = null,
                            deleted = s.deleted.filterNot { it.account == account.account },
                            message = "${account.account} is back"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(busy = null, message = e.message ?: "Couldn't restore ${account.account}") } }
        }
    }

    fun add(name: String, creditCard: Boolean, balance: Double?, minBalance: Double?, currency: String) {
        if (_state.value.adding) return
        _state.update { it.copy(adding = true, addError = null) }
        viewModelScope.launch {
            repository.createAccount(name, creditCard, balance, minBalance, currency)
                .onSuccess { account ->
                    val all = repository.getCachedAccountDetails().ifEmpty { current() + account }
                    _state.update {
                        it.withAccounts(all).copy(
                            adding = false,
                            addedCount = it.addedCount + 1,
                            message = if (creditCard) "${account.account} added"
                                else "${account.account} added with ${formatMoney(account.balance ?: 0.0, account.currency)}"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(adding = false, addError = e.message ?: "Couldn't add the account") } }
        }
    }

    /**
     * Saves a savings account's balance, minimum (null = none) and what the bank
     * shows (null = not set) from the edit dialog; only what changed is sent.
     */
    fun saveAccount(account: AccountDto, balance: Double, min: Double?, real: Double?) {
        viewModelScope.launch {
            val balanceChanged = balance != account.balance || min != account.minBalance
            val realChanged = real != account.realBalance
            val saved = runCatching {
                if (balanceChanged) repository.updateBalance(account.account, balance, min).getOrThrow()
                if (realChanged) repository.setRealBalance(account.account, real).getOrThrow()
            }
            saved
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            savings = s.savings.map {
                                if (it.account == account.account) it.copy(balance = balance, minBalance = min, realBalance = real) else it
                            },
                            message = if (balanceChanged || realChanged) "${account.account} saved" else null
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(message = e.message ?: "Couldn't save") }
                    load(force = true) // part of it may have saved
                }
        }
    }

    /** Sets or, with null, removes a savings account's minimum balance. */
    fun setMinBalance(account: String, min: Double?) {
        viewModelScope.launch {
            repository.setMinBalance(account, min)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            savings = s.savings.map { if (it.account == account) it.copy(minBalance = min) else it },
                            message = if (min == null) "Minimum removed for $account"
                            else "You'll be alerted when $account drops below ${formatMoney(min, currencyOf(account))}"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Couldn't save the minimum") } }
        }
    }

    /** Sets or, with null, removes a credit card's monthly budget. */
    fun setCardBudget(card: String, budget: Double?) {
        viewModelScope.launch {
            repository.setCardBudget(card, budget)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            cards = s.cards.map { if (it.account == card) it.copy(monthlyBudget = budget) else it },
                            message = if (budget == null) "Budget removed for $card"
                            else "You'll be alerted when $card goes over ${formatMoney(budget, currencyOf(card))} in a month"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Couldn't save the budget") } }
        }
    }

    fun clearAddError() = _state.update { it.copy(addError = null) }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    private fun current(): List<AccountDto> = _state.value.savings + _state.value.cards

    private fun currencyOf(account: String): String = current().firstOrNull { it.account == account }?.currency ?: Currencies.HOME

    private fun State.withAccounts(accounts: List<AccountDto>): State {
        val (cards, savings) = accounts.partition { isCcAccount(it.account) }
        return copy(
            savings = savings.sortedBy { it.account.lowercase() },
            cards = cards.sortedBy { it.account.lowercase() }
        )
    }
}
