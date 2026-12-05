package com.example.dailytrack_mobile

import com.example.dailytrack_mobile.presentation.util.indianNumber
import org.junit.Assert.assertEquals
import org.junit.Test

class IndianNumbersTest {

    @Test
    fun `groups thousands then lakhs and crores in twos`() {
        assertEquals("0", indianNumber(0.0))
        assertEquals("999", indianNumber(999.0))
        assertEquals("1,000", indianNumber(1_000.0))
        assertEquals("12,345", indianNumber(12_345.0))
        assertEquals("1,23,456", indianNumber(1_23_456.0))
        assertEquals("12,34,567", indianNumber(12_34_567.0))
        assertEquals("1,23,45,678", indianNumber(1_23_45_678.0))
        assertEquals("12,34,56,78,901", indianNumber(12_34_56_78_901.0))
    }

    @Test
    fun `money keeps both places`() {
        assertEquals("12,34,567.89", indianNumber(1234567.89, 2))
        assertEquals("1,500.50", indianNumber(1500.5, 2))
        assertEquals("1,500.00", indianNumber(1500.0, 2))
    }

    @Test
    fun `rounds half up, carrying into the whole number`() {
        assertEquals("1,000.00", indianNumber(999.999, 2))
        assertEquals("0.13", indianNumber(0.125, 2))
        assertEquals("1,00,000", indianNumber(99_999.5))
    }

    @Test
    fun `quantities drop trailing zeros`() {
        assertEquals("12.5", indianNumber(12.5, 2, minDecimals = 0))
        assertEquals("12", indianNumber(12.0, 2, minDecimals = 0))
        assertEquals("1,234.123", indianNumber(1234.1234, 3, minDecimals = 0))
        assertEquals("15,000.0001", indianNumber(15000.0001, 4, minDecimals = 0))
    }

    @Test
    fun `negatives keep their sign, but nothing becomes -0`() {
        assertEquals("-12,34,567.89", indianNumber(-1234567.89, 2))
        assertEquals("0.00", indianNumber(-0.001, 2))
    }

    @Test
    fun `not a number is a dash rather than a crash`() {
        assertEquals("—", indianNumber(Double.NaN, 2))
        assertEquals("—", indianNumber(Double.POSITIVE_INFINITY))
    }
}
