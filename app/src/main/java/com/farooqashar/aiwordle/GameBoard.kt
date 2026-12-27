package com.farooqashar.aiwordle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val FLIP_DURATION = 340
private const val FLIP_STAGGER = 65
internal const val REVEAL_TOTAL = FLIP_DURATION + FLIP_STAGGER * (WORD_LENGTH - 1) + 35L
private val TileShape = RoundedCornerShape(9.dp)
private val KeyShape = RoundedCornerShape(8.dp)

private val LetterState.fill: Color get() = when (this) {
    LetterState.CORRECT -> Green
    LetterState.PRESENT -> Amber
    LetterState.ABSENT -> Slate
}

private val LetterState.description: String get() = when (this) {
    LetterState.CORRECT -> "Correct spot"
    LetterState.PRESENT -> "Wrong spot"
    LetterState.ABSENT -> "Not in word"
}

@Composable
internal fun WordGrid(
    round: Round,
    scored: List<List<LetterState>>,
    revealing: Int?,
    shakeOffset: Animatable<Float, *>,
    compact: Boolean
) {
    val gap = if (compact) 5.dp else 7.dp
    Column(
        Modifier.widthIn(max = if (compact) 256.dp else 312.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        repeat(MAX_GUESSES) { row ->
            val active = row == round.guesses.size && round.status == GameStatus.PLAYING
            val word = round.guesses.getOrNull(row) ?: if (active) round.draft else ""
            Row(
                Modifier.fillMaxWidth().then(if (active) Modifier.shake(shakeOffset) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                repeat(WORD_LENGTH) { column ->
                    WordTile(
                        letter = word.getOrNull(column),
                        state = scored.getOrNull(row)?.get(column),
                        revealing = row == revealing,
                        active = active,
                        row = row,
                        column = column,
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WordTile(
    letter: Char?, state: LetterState?, revealing: Boolean, active: Boolean,
    row: Int, column: Int, modifier: Modifier
) {
    val flip = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(revealing) {
        if (revealing) {
            flip.snapTo(0f)
            delay(column * FLIP_STAGGER.toLong())
            flip.animateTo(180f, tween(FLIP_DURATION))
        }
    }
    LaunchedEffect(letter, active) {
        if (active && letter != null) {
            pop.snapTo(.92f)
            pop.animateTo(1f, keyframes {
                durationMillis = 125
                1.08f at 55
            })
        } else {
            pop.snapTo(1f)
        }
    }
    val angle = if (revealing) flip.value else 0f
    val shown = if (!revealing || angle >= 90f) state else null
    val fill = shown?.fill ?: if (active) Panel else Backdrop
    val border = if (shown != null) fill else if (letter != null) Violet else if (active) Color(0xFF6A5F90) else Outline
    Box(
        modifier.graphicsLayer {
            rotationX = if (angle >= 90f) angle - 180f else angle
            scaleX = pop.value
            scaleY = pop.value
            cameraDistance = 12f * density
        }.clip(TileShape).background(fill).border(1.dp, border, TileShape).semantics {
            contentDescription = "Row ${row + 1}, tile ${column + 1}: ${letter ?: "empty"}"
            if (shown != null) stateDescription = shown.description
        },
        contentAlignment = Alignment.Center
    ) {
        Text(letter?.toString().orEmpty(), style = MaterialTheme.typography.headlineSmall,
            color = if (shown == LetterState.CORRECT || shown == LetterState.PRESENT) Ink else Paper,
            fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun Keyboard(states: Map<Char, LetterState>, enabled: Boolean, onKey: (String) -> Unit) {
    val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    Column(
        Modifier.widthIn(max = 470.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        rows.forEachIndexed { index, row ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (index == 1) 13.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (index == 2) Key("ENTER", null, enabled, Modifier.weight(1.55f), onKey)
                row.forEach { letter ->
                    Key(letter.toString(), states[letter], enabled, Modifier.weight(1f), onKey)
                }
                if (index == 2) Key("⌫", null, enabled, Modifier.weight(1.3f), onKey)
            }
        }
    }
}

@Composable
private fun Key(
    label: String, state: LetterState?, enabled: Boolean, modifier: Modifier,
    onKey: (String) -> Unit
) {
    val action = label.length > 1 || label == "⌫"
    Box(
        modifier.height(48.dp).clip(KeyShape)
            .background(state?.fill ?: if (action) VioletPanel else Raised)
            .clickable(enabled = enabled, role = Role.Button) { onKey(label) }
            .semantics {
                if (label == "⌫") contentDescription = "Backspace"
                if (state != null) stateDescription = state.description
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = if (label == "ENTER") 10.sp else if (label == "⌫") 20.sp else 15.sp,
            fontWeight = FontWeight.Bold, color = when (state) {
                LetterState.CORRECT, LetterState.PRESENT -> Ink
                else -> if (action) Violet else Paper
            }, maxLines = 1)
    }
}

@Composable
internal fun ExampleTiles(guess: String, answer: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        WordleEvaluator.evaluate(answer, guess).forEachIndexed { index, state ->
            WordTile(guess[index], state, revealing = false, active = false,
                row = 0, column = index, modifier = Modifier.height(38.dp).aspectRatio(1f))
        }
    }
}
