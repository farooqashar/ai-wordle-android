package com.farooqashar.aiwordle

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Collections
import java.util.Random
import org.json.JSONArray

const val WORD_LENGTH = 5
const val MAX_GUESSES = 6

enum class LetterState(val symbol: String) {
    ABSENT("⬛"), PRESENT("🟨"), CORRECT("🟩")
}

object WordleEvaluator {
    fun evaluate(answer: String, guess: String): List<LetterState> {
        require(answer.length == WORD_LENGTH && guess.length == WORD_LENGTH)
        val remaining = mutableMapOf<Char, Int>()
        val result = MutableList(WORD_LENGTH) { LetterState.ABSENT }
        for (i in answer.indices) {
            if (answer[i] == guess[i]) {
                result[i] = LetterState.CORRECT
            } else {
                remaining[answer[i]] = remaining.getOrDefault(answer[i], 0) + 1
            }
        }
        for (i in guess.indices) {
            val count = remaining.getOrDefault(guess[i], 0)
            if (result[i] != LetterState.CORRECT && count > 0) {
                result[i] = LetterState.PRESENT
                remaining[guess[i]] = count - 1
            }
        }
        return result
    }
}

enum class GameMode { DAILY, PRACTICE }
enum class GameStatus { PLAYING, WON, LOST }

data class Round(
    val guesses: List<String> = emptyList(),
    val draft: String = "",
    val status: GameStatus = GameStatus.PLAYING
) {
    fun submit(answer: String, validGuesses: Set<String>): Submission {
        if (status != GameStatus.PLAYING) return Submission.Ignored
        if (draft.length < WORD_LENGTH) return Submission.Rejected("Enter five letters")
        if (draft !in validGuesses) return Submission.Rejected("Word not in the list")
        val nextGuesses = guesses + draft
        val nextStatus = when {
            draft == answer -> GameStatus.WON
            nextGuesses.size == MAX_GUESSES -> GameStatus.LOST
            else -> GameStatus.PLAYING
        }
        return Submission.Accepted(Round(nextGuesses, status = nextStatus))
    }

    fun share(answer: String, label: String): String {
        val result = if (status == GameStatus.WON) guesses.size.toString() else "X"
        return (listOf("AI Wordle $label $result/$MAX_GUESSES", "") + guesses.map { guess ->
            WordleEvaluator.evaluate(answer, guess).joinToString("") { it.symbol }
        }).joinToString("\n")
    }
}

sealed interface Submission {
    data object Ignored : Submission
    data class Rejected(val message: String) : Submission
    data class Accepted(val round: Round) : Submission
}

data class DailyStats(
    val played: Int = 0,
    val won: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val lastWonDate: LocalDate? = null,
    val guessDistribution: List<Int> = List(MAX_GUESSES) { 0 }
) {
    val winPercent: Int get() = if (played == 0) 0 else won * 100 / played

    fun onDate(date: LocalDate): DailyStats =
        if (lastWonDate != null && lastWonDate.isBefore(date.minusDays(1))) copy(currentStreak = 0) else this

    fun record(date: LocalDate, round: Round): DailyStats = when (round.status) {
        GameStatus.PLAYING -> this
        GameStatus.LOST -> copy(played = played + 1, currentStreak = 0)
        GameStatus.WON -> {
            val streak = if (lastWonDate == date.minusDays(1)) currentStreak + 1 else 1
            copy(
                played = played + 1,
                won = won + 1,
                currentStreak = streak,
                maxStreak = maxOf(streak, maxStreak),
                lastWonDate = date,
                guessDistribution = guessDistribution.mapIndexed { index, count ->
                    if (index == round.guesses.lastIndex) count + 1 else count
                }
            )
        }
    }
}

internal data class Save(
    val date: LocalDate,
    val round: Round = Round(),
    val stats: DailyStats = DailyStats(),
    val unlocked: Set<String> = emptySet(),
    val lastCompletedDate: LocalDate? = null
) {
    fun advanceTo(today: LocalDate): Save =
        if (today.isAfter(date)) copy(date = today, round = Round(), stats = stats.onDate(today)) else this

    fun recordDailyRound(next: Round): Save {
        if (next.status == GameStatus.PLAYING || lastCompletedDate?.isBefore(date) == false) {
            return copy(round = next)
        }
        return copy(round = next, stats = stats.record(date, next), lastCompletedDate = date)
    }
}

data class VocabularyEntry(
    val word: String,
    val topic: String,
    val means: String,
    val example: String,
    val fromPortfolio: Boolean
) {
    val topicLabel: String get() = when (topic) {
        "ai" -> "AI basics"
        "agents" -> "Agents"
        "building" -> "Using AI"
        "cloud" -> "Cloud"
        "web" -> "Internet"
        "code" -> "Code"
        "data" -> "Data & security"
        else -> topic
    }
}

class WordBank(val entries: List<VocabularyEntry>, val validGuesses: Set<String>) {
    companion object {
        fun parse(wordsJson: String, guesses: Sequence<String>): WordBank {
            val json = JSONArray(wordsJson)
            val entries = List(json.length()) { index ->
                val entry = json.getJSONObject(index)
                VocabularyEntry(
                    entry.getString("word"), entry.getString("topic"),
                    entry.getString("means"), entry.getString("example"),
                    entry.getBoolean("fromPortfolio")
                )
            }
            return WordBank(entries, guesses.filter(String::isNotBlank).toSet())
        }
    }
}

class DailyWordSelector(entries: List<VocabularyEntry>) {
    private val cycle = entries.sortedBy { it.word }.toMutableList().apply {
        require(isNotEmpty())
        Collections.shuffle(this, Random(3506L))
    }

    fun number(date: LocalDate): Long = ChronoUnit.DAYS.between(FIRST_DAY, date).coerceAtLeast(0) + 1

    fun answer(date: LocalDate): VocabularyEntry = cycle[((number(date) - 1) % cycle.size).toInt()]

    companion object {
        val FIRST_DAY: LocalDate = LocalDate.of(2025, 1, 1)
    }
}
