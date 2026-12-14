package com.jfeng2048.memorandum.domain

import com.jfeng2048.memorandum.domain.usecase.DailyPrompt
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class DailyPromptTest {
    @Test fun stableForOneDayAndChangesAcrossLeapYearBoundary() {
        val date = Calendar.getInstance().apply { set(2024, Calendar.DECEMBER, 31, 1, 0) }
        val day = DailyPrompt.day(date)
        date.add(Calendar.HOUR_OF_DAY, 19)
        assertEquals(day, DailyPrompt.day(date))
        date.add(Calendar.DAY_OF_YEAR, 1)
        assertEquals(day + 1, DailyPrompt.day(date))
        assertNotEquals(DailyPrompt.question(day), DailyPrompt.question(day + 1))
    }
}
