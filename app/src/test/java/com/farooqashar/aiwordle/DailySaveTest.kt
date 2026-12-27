package com.farooqashar.aiwordle

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class DailySaveTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val win = Round(listOf("STACK", "EVALS"), status = GameStatus.WON)

    @Test fun movingBackOrReturningToTheSavedDatePreservesDraftAndGuesses() {
        val inProgress = Round(listOf("STACK"), draft = "MO")
        val save = Save(today).recordDailyRound(inProgress)
        assertNull(save.lastCompletedDate)
        assertSame(save, save.advanceTo(today.minusDays(1)))
        assertSame(save, save.advanceTo(today))
        val tomorrow = save.advanceTo(today.plusDays(1))
        assertEquals(today.plusDays(1), tomorrow.date)
        assertEquals(Round(), tomorrow.round)
    }

    @Test fun aCompletedDayIsCountedOnceEvenIfTheClockMovesBackAndTheRoundIsResubmitted() {
        val completed = Save(today).recordDailyRound(win)
        assertEquals(today, completed.lastCompletedDate)
        assertSame(completed, completed.advanceTo(today.minusDays(1)))
        val replay = completed.copy(round = Round()).recordDailyRound(win)
        assertEquals(completed, replay)
        assertEquals(1, replay.stats.played)
        assertEquals(1, replay.stats.guessDistribution[1])
        val tomorrow = replay.advanceTo(today.plusDays(1)).recordDailyRound(win)
        assertEquals(2, tomorrow.stats.played)
        assertEquals(2, tomorrow.stats.currentStreak)
        assertEquals(today.plusDays(1), tomorrow.lastCompletedDate)
    }

    @Test fun aLossMarksTheDateCompletedWithoutCountingAWin() {
        val loss = Round(List(MAX_GUESSES) { "STACK" }, status = GameStatus.LOST)
        val completed = Save(today).recordDailyRound(loss)
        assertEquals(today, completed.lastCompletedDate)
        assertEquals(1, completed.stats.played)
        assertEquals(0, completed.stats.won)
    }
}
