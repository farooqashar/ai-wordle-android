package com.farooqashar.aiwordle

import com.farooqashar.aiwordle.LetterState.ABSENT
import com.farooqashar.aiwordle.LetterState.CORRECT
import com.farooqashar.aiwordle.LetterState.PRESENT
import org.junit.Assert.assertEquals
import org.junit.Test

class WordleEvaluatorTest {
    @Test fun exactMatch() {
        assertEquals(List(5) { CORRECT }, WordleEvaluator.evaluate("TOKEN", "TOKEN"))
    }

    @Test fun duplicateLettersUseOnlyUnmatchedAnswerLetters() {
        assertEquals(listOf(CORRECT, CORRECT, ABSENT, PRESENT, PRESENT), WordleEvaluator.evaluate("CACHE", "CATCH"))
        assertEquals(listOf(CORRECT, ABSENT, PRESENT, ABSENT, CORRECT), WordleEvaluator.evaluate("LLAMA", "LULLA"))
    }

    @Test fun allAbsent() {
        assertEquals(List(5) { ABSENT }, WordleEvaluator.evaluate("TOKEN", "DAILY"))
    }

    @Test fun mixed() {
        assertEquals(listOf(PRESENT, CORRECT, PRESENT, CORRECT, ABSENT), WordleEvaluator.evaluate("TOKEN", "NOTED"))
    }
}
