package com.farooqashar.aiwordle

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailyWordSelectorTest {
    private val words = bundledWordBank().entries
    private val selector = DailyWordSelector(words)

    @Test fun sameDayIsStableRegardlessOfInputOrder() {
        val day = LocalDate.of(2026, 12, 27)
        assertEquals(selector.answer(day), DailyWordSelector(words.reversed()).answer(day))
        assertEquals(selector.number(day) + 1, selector.number(day.plusDays(1)))
        assertEquals(1L, selector.number(DailyWordSelector.FIRST_DAY))
    }

    @Test fun eachCycleUsesAllEntriesOnce() {
        val start = DailyWordSelector.FIRST_DAY
        val answers = words.indices.map { selector.answer(start.plusDays(it.toLong())) }
        assertEquals(words.toSet(), answers.toSet())
        assertNotEquals(answers.first(), answers.last())
        assertEquals(answers.first(), selector.answer(start.plusDays(words.size.toLong())))
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyWordBankIsRejected() {
        DailyWordSelector(emptyList())
    }
}
