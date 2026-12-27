package com.farooqashar.aiwordle

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundTest {
    private val answer = "TOKEN"
    private val valid = setOf(answer, "MODEL")

    @Test fun rejectsEmptyIncompleteAndUnknownGuessesWithoutSpendingATry() {
        assertEquals(Submission.Rejected("Enter five letters"), Round().submit(answer, valid))
        assertEquals(Submission.Rejected("Enter five letters"), Round(draft = "MOD").submit(answer, valid))
        assertEquals(Submission.Rejected("Word not in the list"), Round(draft = "ZZZZZ").submit(answer, valid))
    }

    @Test fun winningAndLosingStopTheRoundAndShareNoAnswer() {
        val win = (Round(draft = answer).submit(answer, valid) as Submission.Accepted).round
        assertEquals(GameStatus.WON, win.status)
        assertEquals(Submission.Ignored, win.submit(answer, valid))
        assertEquals("AI Wordle #10 1/6\n\n🟩🟩🟩🟩🟩", win.share(answer, "#10"))
        val loss = (Round(List(5) { "MODEL" }, "MODEL").submit(answer, valid) as Submission.Accepted).round
        assertEquals(GameStatus.LOST, loss.status)
        assertTrue(loss.share(answer, "#10").startsWith("AI Wordle #10 X/6"))
        assertFalse(loss.share(answer, "#10").contains(answer))
    }

    @Test fun dailyStatsTrackConsecutiveWinsAndResetAfterASkipOrLoss() {
        val day = LocalDate.of(2026, 1, 1)
        val win = Round(listOf("MODEL", answer), status = GameStatus.WON)
        val loss = Round(List(6) { "MODEL" }, status = GameStatus.LOST)
        val initial = DailyStats()
        assertEquals(0, initial.winPercent)
        assertEquals(initial, initial.record(day, Round()))
        val twoWins = initial.record(day, win).record(day.plusDays(1), win)
        assertEquals(2, twoWins.currentStreak)
        assertEquals(2, twoWins.guessDistribution[1])
        assertEquals(2, twoWins.onDate(day.plusDays(2)).currentStreak)
        assertEquals(0, twoWins.onDate(day.plusDays(3)).currentStreak)
        assertEquals(1, twoWins.record(day.plusDays(3), win).currentStreak)
        val afterLoss = twoWins.record(day.plusDays(2), loss)
        assertEquals(66, afterLoss.winPercent)
        assertEquals(0, afterLoss.currentStreak)
        assertEquals(2, afterLoss.maxStreak)
    }
}
