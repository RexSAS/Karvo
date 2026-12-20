package com.karvo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ChristmasTest {
    @Test fun from8DecemberTo6January() {
        val days = listOf("2026-12-07", "2026-12-08", "2026-12-31", "2027-01-01", "2027-01-06", "2027-01-07", "2027-07-10")
        assertEquals(listOf(false, true, true, true, true, false, false), days.map { isChristmas(LocalDate.parse(it)) })
    }
}
