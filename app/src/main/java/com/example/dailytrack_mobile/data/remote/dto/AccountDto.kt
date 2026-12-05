package com.example.dailytrack_mobile.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AccountDto(
    @Json(name = "account") val account: String,
    // null when the user's category scope hides balances (see ACCESS_CONTROL.md)
    @Json(name = "balance") val balance: Double?,
    @Json(name = "real_balance") val realBalance: Double?,
    @Json(name = "balance_tracked") val balanceTracked: Boolean,
    // Floor the user wants to keep; null when unset or balances are hidden.
    @Json(name = "min_balance") val minBalance: Double? = null,
    // Credit cards only: spent on the card this calendar month (resets on the 1st)…
    @Json(name = "used_this_month") val usedThisMonth: Double? = null,
    // …the part of it the budget counts (not what's left out of the spending analyser)…
    @Json(name = "budget_used_this_month") val budgetUsedThisMonth: Double? = null,
    // …and the most the user wants to spend on it in a month; null when unset.
    @Json(name = "monthly_budget") val monthlyBudget: Double? = null,
    // The currency its balance, minimum and budget are in (Currencies).
    @Json(name = "currency") val currency: String = "INR",
    // Rupees per unit at today's rate, for totals; null when there's no rate.
    @Json(name = "inr_rate") val inrRate: Double? = null,
    // Deleted while it still had transactions: hidden, history kept. Only listed
    // when asked for (getAccountsWithDeleted).
    @Json(name = "archived") val archived: Boolean = false
) {
    /** [amount] of this account's currency in rupees; as-is without a rate. */
    fun toRupees(amount: Double): Double =
        com.example.dailytrack_mobile.presentation.util.toRupees(amount, inrRate)
}

/**
 * A new account. [type] is "savings" or "credit_card"; a card is named CC-… on
 * the server, and only a savings account keeps [balance] and [minBalance].
 */
@JsonClass(generateAdapter = true)
data class CreateAccountRequestDto(
    @Json(name = "name") val name: String,
    @Json(name = "type") val type: String,
    @Json(name = "balance") val balance: Double? = null,
    @Json(name = "min_balance") val minBalance: Double? = null,
    @Json(name = "currency") val currency: String? = null
)

/**
 * What deleting an account did: [deleted] for good when it had no transactions,
 * else [archived] (hidden) with its [transactions] kept.
 */
@JsonClass(generateAdapter = true)
data class DeleteAccountResponseDto(
    @Json(name = "success") val success: Boolean,
    @Json(name = "message") val message: String? = null,
    @Json(name = "deleted") val deleted: Boolean = false,
    @Json(name = "archived") val archived: Boolean = false,
    @Json(name = "transactions") val transactions: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateAccountResponseDto(
    @Json(name = "success") val success: Boolean,
    @Json(name = "message") val message: String? = null,
    @Json(name = "account") val account: AccountDto? = null
)
