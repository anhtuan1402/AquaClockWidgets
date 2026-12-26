package com.aqua.clockwidgets

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class LunarTest {
    @Test fun everyDayRoundTrips() {
        var d = LocalDate.of(1900,1,1)
        while (d.year <= 2100) {
            val m = VietCalendar.lunar(d)
            assertEquals(d, VietCalendar.gregorian(m.year,m.month,m.day,m.leap))
            assertTrue(m.length in 29..30 && m.full in 13..18)
            assertTrue(VietCalendar.term(d).isNotEmpty())
            d = d.plusDays(1)
        }
    }
    @Test fun tetAndLeapMonths() {
        for (s in listOf("1900-01-31","1968-01-29","1985-01-21","2007-02-17","2023-01-22",
            "2024-02-10","2025-01-29","2026-02-17","2027-02-06","2030-02-02")) {
            val d = LocalDate.parse(s)
            assertEquals(d, VietCalendar.gregorian(d.year,1,1))
            assertEquals("Giao thừa",VietCalendar.holiday(d.minusDays(1)))
        }
        assertEquals(LocalDate.parse("2023-03-22"), VietCalendar.gregorian(2023,2,1,true))
        assertEquals(LocalDate.parse("2025-07-25"), VietCalendar.gregorian(2025,6,1,true))
        assertNull(VietCalendar.gregorian(2024,1,1,true))
        assertEquals("Giáp Thìn",VietCalendar.lunar(LocalDate.parse("2024-02-10")).yearName)
    }
}
