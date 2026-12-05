package com.example.dailytrack_mobile.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/** Each account's currency, for entry forms deep in the tree (provided by MainScreen). */
val LocalAccountCurrencies = staticCompositionLocalOf<Map<String, String>> { emptyMap() }

/** The currency [account] holds; rupees when it isn't known. */
@Composable
fun accountCurrency(account: String?): String =
    account?.let { LocalAccountCurrencies.current[it] } ?: Currencies.HOME

/**
 * Accounts can hold another currency (a USD account beside the rupee ones);
 * mirrors the server's currencies.py. A transaction on one is entered in its
 * currency and stored in rupees too, so budgets and analytics stay in rupees
 * while the account's balance, minimum and card budget stay in its own.
 */
object Currencies {
    const val HOME = "INR"

    /** The offered currencies, rupees first, with how each is written before an amount. */
    val symbols: Map<String, String> = linkedMapOf(
        "INR" to "₹", "USD" to "$", "EUR" to "€", "GBP" to "£", "AED" to "AED ", "SGD" to "S$",
        "AUD" to "A$", "CAD" to "C$", "NZD" to "NZ$", "JPY" to "¥", "CHF" to "CHF ", "HKD" to "HK$",
        "SAR" to "SAR ", "QAR" to "QAR ", "KWD" to "KWD ", "BHD" to "BHD ", "MYR" to "RM ", "THB" to "฿"
    )

    val names: Map<String, String> = mapOf(
        "INR" to "Indian rupee", "USD" to "US dollar", "EUR" to "Euro", "GBP" to "British pound",
        "AED" to "UAE dirham", "SGD" to "Singapore dollar", "AUD" to "Australian dollar",
        "CAD" to "Canadian dollar", "NZD" to "New Zealand dollar", "JPY" to "Japanese yen",
        "CHF" to "Swiss franc", "HKD" to "Hong Kong dollar", "SAR" to "Saudi riyal",
        "QAR" to "Qatari riyal", "KWD" to "Kuwaiti dinar", "BHD" to "Bahraini dinar", "MYR" to "Malaysian ringgit", "THB" to "Thai baht"
    )

    fun symbol(code: String?): String = symbols[code ?: HOME] ?: "${code ?: HOME} "

    fun isForeign(code: String?): Boolean = code != null && code != HOME
}

/**
 * "₹12,34,567.00", "$1,250.50", "-AED 40.00": an amount in its currency, grouped
 * the Indian way like the totals beside it and the web app.
 */
fun formatMoney(amount: Double, currency: String?, decimals: Int = 2): String {
    val digits = indianNumber(abs(amount), decimals)
    val sign = if (amount < 0 && digits.any { it in '1'..'9' }) "-" else ""
    return "$sign${Currencies.symbol(currency)}$digits"
}

/** What the accounts in one currency hold together, in that currency. */
data class CurrencyTotal(val currency: String, val amount: Double)

/**
 * Balances added up per currency, each in its own, like clocks for two cities:
 * the Bahrain accounts' BHD beside the Indian accounts' rupees. Rupees first,
 * then the rest by code. [balances] are (currency, balance) pairs.
 */
fun totalsByCurrency(balances: List<Pair<String?, Double>>): List<CurrencyTotal> =
    balances
        .groupBy({ it.first?.takeIf { code -> code.isNotBlank() } ?: Currencies.HOME }, { it.second })
        .map { (code, amounts) ->
            CurrencyTotal(code, BigDecimal.valueOf(amounts.sum()).setScale(2, RoundingMode.HALF_UP).toDouble())
        }
        .sortedWith(compareBy<CurrencyTotal> { it.currency != Currencies.HOME }.thenBy { it.currency })

/** Whether [totals] need showing one per currency rather than as one rupee figure. */
fun splitsByCurrency(totals: List<CurrencyTotal>): Boolean =
    totals.size > 1 || totals.any { Currencies.isForeign(it.currency) }

/**
 * "≈ ₹1,04,321": what a foreign account's [amount] comes to in rupees at today's
 * rate, shown under it like a second clock. Null for rupee accounts and without a rate.
 */
fun rupeeEquivalent(amount: Double, currency: String?, inrRate: Double?): String? {
    if (!Currencies.isForeign(currency) || inrRate == null) return null
    return "≈ " + formatMoney(toRupees(amount, inrRate), Currencies.HOME, 0)
}

/**
 * [amount] of an account's currency in rupees at [inrRate] (rupees per unit),
 * rounded to the paisa exactly as the server rounds balance_inr, so totals on
 * the phone and the web come out the same. As-is without a rate (the web does
 * the same).
 */
fun toRupees(amount: Double, inrRate: Double?): Double {
    if (inrRate == null) return amount
    val product = amount * inrRate
    if (!product.isFinite()) return product
    return BigDecimal(product).setScale(2, RoundingMode.HALF_EVEN).toDouble()
}
