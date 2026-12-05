package com.example.dailytrack_mobile.presentation.util

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * [value] with Indian grouping: the last three digits, then lakhs and crores in
 * twos — 12,34,567.89 rather than 1,234,567.89. (Java's DecimalFormat can only
 * group evenly, so it can't write these.)
 *
 * Rounded to [decimals] places, half up. Trailing zeros past [minDecimals] are
 * dropped, so a quantity reads "12.5" and a whole one "12"; by default every
 * place is kept, as money wants ("₹1,500.50").
 */
fun indianNumber(value: Double, decimals: Int = 0, minDecimals: Int = decimals): String {
    if (!value.isFinite()) return "—"
    val rounded = BigDecimal.valueOf(abs(value)).setScale(decimals, RoundingMode.HALF_UP)
    val plain = rounded.toPlainString()
    val dot = plain.indexOf('.')
    val whole = if (dot < 0) plain else plain.substring(0, dot)
    var fraction = if (dot < 0) "" else plain.substring(dot + 1)
    while (fraction.length > minDecimals && fraction.endsWith('0')) fraction = fraction.dropLast(1)
    // No "-0" for something that rounds away to nothing.
    val sign = if (value < 0 && rounded.signum() != 0) "-" else ""
    return sign + groupIndian(whole) + if (fraction.isEmpty()) "" else ".$fraction"
}

private fun groupIndian(digits: String): String {
    if (digits.length <= 3) return digits
    val lakhsAndUp = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    return "$lakhsAndUp,${digits.takeLast(3)}"
}
