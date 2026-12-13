package ru.dm1sh.xix.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUtilsTest {

    @Test fun hiddenBirthDateIsNotParsed() {
        assertEquals("", formatDate(formatBdate(null)))
        assertEquals("", formatDate(formatBdate("")))
    }

    @Test fun birthDateIsFormatted() {
        assertEquals("05.03", formatBdate("5.3"))
        assertTrue(formatDate(formatBdate("5.3")).startsWith("05 "))
        assertTrue(formatDate(formatBdate("5.3.1999")).endsWith(" 1999"))
    }
}
