package com.farooqashar.aiwordle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

@Composable
internal fun ResultDialog(
    answer: VocabularyEntry, round: Round, mode: GameMode, number: Long, stats: DailyStats,
    dailyDate: LocalDate, now: ZonedDateTime, dismiss: () -> Unit, onShare: () -> Unit, onNext: () -> Unit
) {
    val won = round.status == GameStatus.WON
    val label = if (mode == GameMode.DAILY) "DAILY #$number · COMPLETE" else "PRACTICE · COMPLETE"
    WordleDialog(label, if (won) "Solved in ${round.guesses.size}/6!" else "Out of tries — ${answer.word}", dismiss) {
        Surface(color = Raised, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Vocabulary(answer, featured = true)
            }
        }
        StatsContent(stats, showContext = mode == GameMode.PRACTICE)
        if (mode == GameMode.DAILY) {
            Row(
                Modifier.fillMaxWidth().background(Raised, RoundedCornerShape(10.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Next daily puzzle", color = Muted, style = MaterialTheme.typography.labelMedium)
                val midnight = maxOf(dailyDate, now.toLocalDate()).plusDays(1).atStartOfDay(now.zone)
                val seconds = Duration.between(now, midnight).seconds.coerceAtLeast(0)
                Text(
                    String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60),
                    color = Violet, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShare, modifier = Modifier.weight(.8f)) { Text("Share") }
            Button(onClick = onNext, modifier = Modifier.weight(1.3f)) {
                Text(if (mode == GameMode.DAILY) "Play Practice" else "Next Word")
            }
        }
    }
}

@Composable
internal fun StatsDialog(stats: DailyStats, dismiss: () -> Unit) {
    WordleDialog("YOUR RECORD", "Daily stats", dismiss) {
        StatsContent(stats, showContext = true)
    }
}

@Composable
private fun StatsContent(stats: DailyStats, showContext: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showContext) {
            Text("Only completed Daily puzzles count.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        val metrics = listOf(
            stats.played.toString() to "Played", "${stats.winPercent}%" to "Win %",
            stats.currentStreak.toString() to "Current streak", stats.maxStreak.toString() to "Max streak"
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            metrics.forEach { (value, label) ->
                Column(
                    Modifier.weight(1f).background(Raised, RoundedCornerShape(10.dp))
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = Muted, textAlign = TextAlign.Center)
                }
            }
        }
        Text("Guess distribution", style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        val max = stats.guessDistribution.maxOrNull()?.coerceAtLeast(1) ?: 1
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            stats.guessDistribution.forEachIndexed { index, count ->
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        contentDescription = "${index + 1} guesses: $count wins"
                    }, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((index + 1).toString(), Modifier.width(18.dp), style = MaterialTheme.typography.labelSmall, color = Muted)
                    Box(
                        Modifier.weight(1f).background(Raised, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            Modifier.fillMaxWidth((count.toFloat() / max).coerceAtLeast(.088f))
                                .height(16.dp).background(if (count == 0) Outline else Green, RoundedCornerShape(4.dp))
                                .padding(end = 6.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(count.toString(), color = if (count == 0) Paper else Ink,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlossaryDialog(words: List<VocabularyEntry>, dismiss: () -> Unit) {
    WordleDialog("FIELD NOTES", "Glossary", dismiss) {
        if (words.isEmpty()) {
            Text("No words learned yet", style = MaterialTheme.typography.titleMedium, color = Violet)
            Text("Finish a Daily or Practice round to unlock its word and plain-English definition.", color = Muted)
        } else {
            Text("${words.size} unlocked", color = Violet, style = MaterialTheme.typography.labelLarge)
            words.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = Outline)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { Vocabulary(entry, featured = false) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Vocabulary(entry: VocabularyEntry, featured: Boolean) {
    Text(entry.word, style = if (featured) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        letterSpacing = 2.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.semantics { heading() })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Badge(entry.topicLabel, portfolio = false)
        if (entry.fromPortfolio) Badge("From AI Vocabulary", portfolio = true)
    }
    Text(entry.means, style = MaterialTheme.typography.bodyMedium)
    Text("Example: ${entry.example}", color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Badge(text: String, portfolio: Boolean) {
    Text(text, Modifier.background(if (portfolio) VioletPanel else Backdrop, RoundedCornerShape(50))
        .padding(horizontal = 9.dp, vertical = 4.dp), color = if (portfolio) Violet else Muted,
        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun HelpDialog(dismiss: () -> Unit) {
    WordleDialog("THE RULES", "How to Play", dismiss) {
        Text("Guess the five-letter AI or tech term in six tries. Type with the on-screen keys or a physical keyboard, then press Enter.")
        ExampleTiles(guess = "SLATE", answer = "SCALE")
        Rule(Green, "Correct spot", "The letter is right where it belongs.")
        Rule(Amber, "Wrong spot", "The letter is in the word, but belongs elsewhere.")
        Rule(Slate, "Not in the word", "The letter is absent or you guessed it too many times.")
        HorizontalDivider(color = Outline)
        Text("The Daily puzzle resets at local midnight. Practice as much as you want without changing your Daily stats. Finish any round to learn its term in the Glossary.", color = Muted)
        Button(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text("Got it") }
    }
}

@Composable
private fun Rule(color: androidx.compose.ui.graphics.Color, title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.width(10.dp).height(27.dp).background(color, RoundedCornerShape(4.dp)))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun WordleDialog(
    eyebrow: String, title: String, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit
) {
    val displayHeight = LocalConfiguration.current.screenHeightDp.dp
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(horizontal = 18.dp, vertical = 16.dp).widthIn(max = 470.dp)
                .fillMaxWidth().heightIn(max = displayHeight * .92f),
            color = Panel, shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Outline)
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(eyebrow, Modifier.weight(1f), color = Violet, style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = dismiss, modifier = Modifier.semantics { contentDescription = "Close" }) {
                        Text("×", style = MaterialTheme.typography.headlineSmall, color = Muted)
                    }
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.semantics { heading() })
                    content()
                }
            }
        }
    }
}
