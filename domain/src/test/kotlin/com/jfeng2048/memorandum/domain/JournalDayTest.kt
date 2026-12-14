package com.jfeng2048.memorandum.domain

import com.jfeng2048.memorandum.domain.repository.JournalDay
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class JournalDayTest {
    @Test fun calendarBoundaries() {
        assertFalse(JournalDay.valid(20260229))
        assertTrue(JournalDay.valid(20280229))
        assertEquals(20270101, JournalDay.add(20261231, Calendar.DAY_OF_MONTH, 1))
        assertEquals(20290228, JournalDay.add(20280229, Calendar.YEAR, 1))
    }
}
