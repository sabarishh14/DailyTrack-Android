package com.example.dailytrack_mobile

import com.example.dailytrack_mobile.data.remote.dto.AccountDto
import com.example.dailytrack_mobile.presentation.util.formatMoney
import com.example.dailytrack_mobile.presentation.util.CurrencyTotal
import com.example.dailytrack_mobile.presentation.util.rupeeEquivalent
import com.example.dailytrack_mobile.presentation.util.splitsByCurrency
import com.example.dailytrack_mobile.presentation.util.totalsByCurrency
import com.example.dailytrack_mobile.presentation.util.toRupees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Totals with an account in another currency must match the web's (balance_inr from the server). */
class CurrencyTotalsTest {

    @Test
    fun `a foreign balance turns into rupees at the full rate, to the paisa`() {
        // The server's balance_inr: round(12345.67 * 83.4567, 2).
        assertEquals(1030328.88, toRupees(12345.67, 83.4567), 0.0)
        // A rate rounded to 83.46 used to put it ₹40.74 apart.
        assertEquals(40.74, toRupees(12345.67, 83.46) - toRupees(12345.67, 83.4567), 0.001)
    }

    @Test
    fun `rupees and unknown rates stay as they are`() {
        assertEquals(5000.0, toRupees(5000.0, 1.0), 0.0)
        assertEquals(90.0, toRupees(90.0, null), 0.0)
    }

    @Test
    fun `an account's rupees use the same conversion`() {
        val wise = AccountDto(account = "WISE", balance = 12345.67, realBalance = null, balanceTracked = true,
            currency = "USD", inrRate = 83.4567)
        assertEquals(toRupees(12345.67, 83.4567), wise.toRupees(12345.67), 0.0)
    }

    @Test
    fun `amounts are grouped the Indian way in every currency, like the web`() {
        assertEquals("₹12,34,567.89", formatMoney(1234567.89, "INR"))
        assertEquals("$1,23,456.50", formatMoney(123456.5, "USD"))
        assertEquals("-AED 40.00", formatMoney(-40.0, "AED"))
        assertEquals("₹1,500", formatMoney(1500.4, "INR", 0))
        assertEquals("₹0", formatMoney(-0.4, "INR", 0))
    }

    @Test
    fun `a foreign account shows its rupees beside its own amount`() {
        assertEquals("≈ ₹10,30,329", rupeeEquivalent(12345.67, "USD", 83.4567))
        assertEquals("≈ -₹4,173", rupeeEquivalent(-50.0, "USD", 83.4567))
        assertNull(rupeeEquivalent(5000.0, "INR", 1.0))
        assertNull(rupeeEquivalent(100.0, "USD", null))
    }

    @Test
    fun `the total is one figure per currency, rupees first`() {
        val totals = totalsByCurrency(listOf("BHD" to 30.0, "INR" to 60000.0, "BHD" to 22.0, "INR" to 40000.0, null to 0.1))
        assertEquals(listOf(CurrencyTotal("INR", 100000.1), CurrencyTotal("BHD", 52.0)), totals)
        assertTrue(splitsByCurrency(totals))
    }

    @Test
    fun `only rupee accounts keep the single total`() {
        assertFalse(splitsByCurrency(totalsByCurrency(listOf("INR" to 5.0, "INR" to 7.0))))
        assertTrue(splitsByCurrency(totalsByCurrency(listOf("BHD" to 5.0))))
    }
}
