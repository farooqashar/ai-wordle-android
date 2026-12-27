package com.farooqashar.aiwordle

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

private class GameStore(private val preferences: SharedPreferences) {
    fun load(today: LocalDate): Save {
        val raw = preferences.getString("game", null) ?: return Save(today)
        return runCatching {
            val json = JSONObject(raw)
            val round = json.getJSONObject("round")
            val stats = json.getJSONObject("stats")
            val distribution = stats.getJSONArray("guessDistribution")
            val date = LocalDate.parse(json.getString("date"))
            val status = GameStatus.valueOf(round.getString("status"))
            val lastWonDate = stats.optString("lastWonDate").takeIf(String::isNotEmpty)?.let(LocalDate::parse)
            val lastCompletedDate = json.optString("lastCompletedDate").takeIf(String::isNotEmpty)
                ?.let(LocalDate::parse) ?: if (status == GameStatus.PLAYING) lastWonDate else date
            Save(
                date = date,
                round = Round(
                    guesses = round.getJSONArray("guesses").strings(),
                    draft = round.getString("draft"),
                    status = status
                ),
                stats = DailyStats(
                    played = stats.getInt("played"),
                    won = stats.getInt("won"),
                    currentStreak = stats.getInt("currentStreak"),
                    maxStreak = stats.getInt("maxStreak"),
                    lastWonDate = lastWonDate,
                    guessDistribution = List(MAX_GUESSES) { distribution.getInt(it) }
                ),
                unlocked = json.getJSONArray("unlocked").strings().toSet(),
                lastCompletedDate = lastCompletedDate
            )
        }.getOrElse { Save(today) }
    }

    fun save(save: Save) {
        val (date, round, stats, unlocked) = save
        val json = JSONObject()
            .put("date", date.toString())
            .put("lastCompletedDate", save.lastCompletedDate?.toString().orEmpty())
            .put("round", JSONObject()
                .put("guesses", JSONArray(round.guesses))
                .put("draft", round.draft)
                .put("status", round.status.name))
            .put("stats", JSONObject()
                .put("played", stats.played)
                .put("won", stats.won)
                .put("currentStreak", stats.currentStreak)
                .put("maxStreak", stats.maxStreak)
                .put("lastWonDate", stats.lastWonDate?.toString().orEmpty())
                .put("guessDistribution", JSONArray(stats.guessDistribution)))
            .put("unlocked", JSONArray(unlocked))
        preferences.edit().putString("game", json.toString()).apply()
    }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val bank = application.assets.let { assets ->
        val words = assets.open("words.json").bufferedReader().use { it.readText() }
        assets.open("valid_guesses.txt").bufferedReader().use { WordBank.parse(words, it.lineSequence()) }
    }
    private val selector = DailyWordSelector(bank.entries)
    private val store = GameStore(application.getSharedPreferences("ai_wordle", 0))

    private var saved by mutableStateOf(store.load(LocalDate.now()))
    private var practice by mutableStateOf(Round())
    private var practiceAnswer by mutableStateOf<VocabularyEntry?>(null)
    private val practiceBag = mutableListOf<VocabularyEntry>()
    private var lastPractice: VocabularyEntry? = null

    var mode by mutableStateOf(GameMode.DAILY)
        private set

    val date: LocalDate get() = saved.date
    val dailyNumber: Long get() = selector.number(date)
    val stats: DailyStats get() = saved.stats
    val round: Round get() = if (mode == GameMode.DAILY) saved.round else practice
    val answer: VocabularyEntry get() = if (mode == GameMode.DAILY) selector.answer(date) else checkNotNull(practiceAnswer)
    val glossary: List<VocabularyEntry> get() {
        val hiddenWord = selector.answer(date).word.takeIf { saved.round.status == GameStatus.PLAYING }
        return bank.entries.filter { it.word in saved.unlocked && it.word != hiddenWord }.sortedBy { it.word }
    }

    init {
        refreshDate()
    }

    fun refreshDate(today: LocalDate = LocalDate.now()) {
        val next = saved.advanceTo(today)
        if (next !== saved) updateSaved(next)
    }

    fun selectMode(next: GameMode) {
        refreshDate()
        if (next == GameMode.PRACTICE && practiceAnswer == null) newPractice()
        mode = next
    }

    fun newPractice() {
        refreshDate()
        val dailyAnswer = selector.answer(date)
        if (practiceBag.none { it != dailyAnswer }) {
            practiceBag.clear()
            practiceBag.addAll(bank.entries.shuffled())
        }
        val candidates = practiceBag.filter { it != dailyAnswer }
        val next = candidates.firstOrNull { it != lastPractice } ?: candidates.first()
        practiceBag.remove(next)
        lastPractice = next
        practiceAnswer = next
        practice = Round()
    }

    fun type(letter: Char) {
        refreshDate()
        if (round.status == GameStatus.PLAYING && round.draft.length < WORD_LENGTH && letter in 'A'..'Z') {
            setRound(round.copy(draft = round.draft + letter))
        }
    }

    fun backspace() {
        refreshDate()
        if (round.status == GameStatus.PLAYING && round.draft.isNotEmpty()) {
            setRound(round.copy(draft = round.draft.dropLast(1)))
        }
    }

    fun submit(): Submission {
        refreshDate()
        val submission = round.submit(answer.word, bank.validGuesses)
        if (submission is Submission.Accepted) {
            val next = submission.round
            val finished = next.status != GameStatus.PLAYING
            val unlocked = if (finished) saved.unlocked + answer.word else saved.unlocked
            if (mode == GameMode.DAILY) {
                updateSaved(saved.recordDailyRound(next).copy(unlocked = unlocked))
            } else {
                practice = next
                if (unlocked != saved.unlocked) updateSaved(saved.copy(unlocked = unlocked))
            }
        }
        return submission
    }

    private fun setRound(next: Round) {
        if (mode == GameMode.DAILY) updateSaved(saved.copy(round = next)) else practice = next
    }

    private fun updateSaved(next: Save) {
        saved = next
        store.save(next)
    }
}
