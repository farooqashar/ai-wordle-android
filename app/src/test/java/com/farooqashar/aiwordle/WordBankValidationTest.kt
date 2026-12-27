package com.farooqashar.aiwordle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun bundledWordBank(): WordBank {
    fun resource(name: String) = checkNotNull(WordBank::class.java.getResourceAsStream("/$name"))
    val words = resource("words.json").bufferedReader().use { it.readText() }
    return resource("valid_guesses.txt").bufferedReader().use { WordBank.parse(words, it.lineSequence()) }
}

class WordBankValidationTest {
    private val bank = bundledWordBank()
    private val portfolio = setOf("MODEL", "TOKEN", "EVALS", "HTTPS", "CACHE", "OAUTH", "GENAI", "AIAAS")
    private val shape = Regex("[A-Z]{5}")

    @Test fun allEntriesAreUniqueFiveLetterWordsWithDefinitions() {
        assertTrue(bank.entries.size >= 68)
        assertEquals(bank.entries.size, bank.entries.map { it.word }.toSet().size)
        assertTrue(bank.entries.all {
            shape.matches(it.word) && it.topic.isNotBlank() && it.means.isNotBlank() && it.example.isNotBlank()
        })
    }

    @Test fun exactPortfolioAnswersAreMarked() {
        assertEquals(portfolio, bank.entries.filter { it.fromPortfolio }.map { it.word }.toSet())
    }

    @Test fun validGuessesContainAllAnswersAndCommonWords() {
        assertTrue(bank.validGuesses.all(shape::matches))
        assertTrue(bank.validGuesses.containsAll(bank.entries.map { it.word }))
        assertTrue(bank.validGuesses.containsAll(setOf("AUDIO", "CRANE", "SLATE", "STARE")))
    }
}
