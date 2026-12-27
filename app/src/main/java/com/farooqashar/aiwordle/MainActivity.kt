package com.farooqashar.aiwordle

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal val Backdrop = Color(0xFF0F1117)
internal val Panel = Color(0xFF191C26)
internal val Raised = Color(0xFF232735)
internal val Outline = Color(0xFF3C4357)
internal val Muted = Color(0xFFA8AFC2)
internal val Violet = Color(0xFFC2B4FF)
internal val VioletPanel = Color(0xFF2B2350)
internal val Ink = Color(0xFF0F1715)
internal val Paper = Color(0xFFF5F5FA)
internal val Green = Color(0xFF2E9E5B)
internal val Amber = Color(0xFFC9A227)
internal val Slate = Color(0xFF3A3F4B)

private val Colors = darkColorScheme(
    primary = Violet, onPrimary = Backdrop, secondary = Green, onSecondary = Ink,
    background = Backdrop, onBackground = Paper, surface = Panel, onSurface = Paper,
    surfaceVariant = Raised, onSurfaceVariant = Muted, outline = Outline
)

private enum class Overlay { RESULT, STATS, GLOSSARY, HELP }
private enum class ToolIcon(val label: String) { STATS("Stats"), GLOSSARY("Glossary"), HELP("How to Play") }

class MainActivity : ComponentActivity() {
    private val game by viewModels<GameViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = Colors) {
                Surface(modifier = Modifier.fillMaxSize(), color = Backdrop) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        WordleApp(game) { text ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            startActivity(Intent.createChooser(intent, "Share your result"))
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        game.refreshDate()
    }
}

@Composable
private fun WordleApp(game: GameViewModel, share: (String) -> Unit) {
    val round = game.round
    val answer = game.answer
    val mode = game.mode
    val roundKey = "$mode:${game.date}:${answer.word}"
    var overlay by key(roundKey) {
        rememberSaveable { mutableStateOf(if (round.status == GameStatus.PLAYING) null else Overlay.RESULT) }
    }
    val activeOverlay = overlay.takeUnless { it == Overlay.RESULT && round.status == GameStatus.PLAYING }
    var revealing by remember(roundKey) { mutableStateOf<Int?>(null) }
    var feedback by remember(roundKey) { mutableStateOf<String?>(null) }
    var shake by remember(roundKey) { mutableIntStateOf(0) }
    val shakeOffset = remember(roundKey) { Animatable(0f) }
    val focus = remember { FocusRequester() }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = ZonedDateTime.now()
            now = current
            game.refreshDate(current.toLocalDate())
            delay(1000L - current.nano / 1_000_000)
        }
    }
    LaunchedEffect(activeOverlay) {
        if (activeOverlay == null) focus.requestFocus()
    }
    LaunchedEffect(revealing) {
        if (revealing != null) {
            delay(REVEAL_TOTAL)
            revealing = null
            if (game.round.status != GameStatus.PLAYING) overlay = Overlay.RESULT
        }
    }
    LaunchedEffect(shake) {
        if (shake > 0) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(0f, keyframes {
                durationMillis = 300
                -9f at 45
                8f at 100
                -6f at 155
                4f at 220
            })
            delay(1350)
            feedback = null
        }
    }

    fun handleKey(key: String) {
        if (revealing != null || game.round.status != GameStatus.PLAYING) return
        when (key) {
            "ENTER" -> when (val submitted = game.submit()) {
                is Submission.Rejected -> {
                    feedback = submitted.message
                    shake++
                }
                is Submission.Accepted -> {
                    feedback = null
                    revealing = submitted.round.guesses.lastIndex
                }
                Submission.Ignored -> Unit
            }
            "⌫" -> {
                feedback = null
                game.backspace()
            }
            else -> {
                feedback = null
                game.type(key.single())
            }
        }
    }

    val scored = remember(round.guesses, answer.word) {
        round.guesses.map { WordleEvaluator.evaluate(answer.word, it) }
    }
    val bestStates = remember(scored, round.guesses, revealing) {
        buildMap<Char, LetterState> {
            for (row in scored.indices) {
                if (row == revealing) continue
                round.guesses[row].forEachIndexed { index, letter ->
                    val next = scored[row][index]
                    if (next.ordinal > (get(letter)?.ordinal ?: -1)) put(letter, next)
                }
            }
        }
    }
    val canType = revealing == null && round.status == GameStatus.PLAYING

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 680.dp
        val compact = maxHeight < 750.dp
        val viewport = maxHeight
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 900.dp else 520.dp)
                .fillMaxWidth()
                .focusRequester(focus)
                .onPreviewKeyEvent { event ->
                    val key = event.nativeKeyEvent
                    if (activeOverlay != null || !canType || key.action != KeyEvent.ACTION_DOWN ||
                        key.isCtrlPressed || key.isAltPressed || key.isMetaPressed
                    ) return@onPreviewKeyEvent false
                    val value = when (key.keyCode) {
                        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER"
                        KeyEvent.KEYCODE_DEL -> "⌫"
                        in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
                            ('A' + (key.keyCode - KeyEvent.KEYCODE_A)).toString()
                        else -> return@onPreviewKeyEvent false
                    }
                    if (key.repeatCount == 0 || value == "⌫") handleKey(value)
                    true
                }
                .focusable()
                .verticalScroll(scroll)
                .heightIn(min = viewport)
                .padding(horizontal = if (wide) 28.dp else 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TitleBar { icon ->
                overlay = when (icon) {
                    ToolIcon.STATS -> Overlay.STATS
                    ToolIcon.GLOSSARY -> Overlay.GLOSSARY
                    ToolIcon.HELP -> Overlay.HELP
                }
            }
            Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
            ModeTabs(mode) { if (revealing == null) game.selectMode(it) }
            Spacer(Modifier.height(if (compact) 9.dp else 15.dp))

            val header: @Composable () -> Unit = {
                RoundHeader(
                    mode, game.dailyNumber, round, feedback, compact,
                    onResult = { overlay = Overlay.RESULT },
                    resultReady = revealing == null
                )
            }
            val board: @Composable () -> Unit = {
                WordGrid(round, scored, revealing, shakeOffset, compact)
            }
            val keyboard: @Composable () -> Unit = {
                Keyboard(bestStates, canType, ::handleKey)
                Spacer(Modifier.height(8.dp))
                Text(if (mode == GameMode.DAILY) "NEW PUZZLE EVERY DAY" else "UNTIMED · NO IMPACT ON DAILY STATS",
                    style = MaterialTheme.typography.labelSmall, color = Muted, letterSpacing = 1.5.sp)
            }
            if (wide && compact) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        header()
                        board()
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { keyboard() }
                }
            } else {
                header()
                board()
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
                keyboard()
            }
        }
    }

    val dismiss = { overlay = null }
    when (activeOverlay) {
        Overlay.RESULT -> ResultDialog(
            answer, round, mode, game.dailyNumber, game.stats, game.date, now, dismiss,
            onShare = { share(round.share(answer.word, if (mode == GameMode.DAILY) "#${game.dailyNumber}" else "Practice")) },
            onNext = {
                dismiss()
                if (mode == GameMode.DAILY) game.selectMode(GameMode.PRACTICE) else game.newPractice()
            }
        )
        Overlay.STATS -> StatsDialog(game.stats, dismiss)
        Overlay.GLOSSARY -> GlossaryDialog(game.glossary, dismiss)
        Overlay.HELP -> HelpDialog(dismiss)
        null -> Unit
    }
}

@Composable
private fun TitleBar(onTool: (ToolIcon) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(34.dp).background(VioletPanel, RoundedCornerShape(10.dp)).padding(7.dp)) {
            val s = size.width * .42f
            drawRoundRect(Violet, size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx()))
            drawRoundRect(Green, Offset(size.width - s, 0f), Size(s, s), CornerRadius(2.dp.toPx()))
            drawRoundRect(Amber, Offset(0f, size.height - s), Size(s, s), CornerRadius(2.dp.toPx()))
            drawRoundRect(Violet, Offset(size.width - s, size.height - s), Size(s, s),
                CornerRadius(2.dp.toPx()), style = Stroke(1.dp.toPx()))
        }
        Spacer(Modifier.width(9.dp))
        Text("AI Wordle", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold, maxLines = 1)
        ToolIcon.entries.forEach { icon ->
            IconButton(onClick = { onTool(icon) },
                modifier = Modifier.size(48.dp).semantics { contentDescription = icon.label }) {
                Canvas(Modifier.size(21.dp)) {
                    val unit = size.width / 24
                    fun segment(x1: Int, y1: Int, x2: Int, y2: Int, stroke: Float = 1.8f) =
                        drawLine(Muted, Offset(x1 * unit, y1 * unit), Offset(x2 * unit, y2 * unit),
                            stroke * unit, StrokeCap.Round)
                    when (icon) {
                        ToolIcon.STATS -> {
                            segment(4, 20, 20, 20)
                            segment(6, 15, 6, 11, 2.5f)
                            segment(12, 15, 12, 5, 2.5f)
                            segment(18, 15, 18, 8, 2.5f)
                        }
                        ToolIcon.GLOSSARY -> {
                            drawRoundRect(Muted, Offset(4 * unit, 3 * unit), Size(16 * unit, 18 * unit),
                                CornerRadius(2 * unit), style = Stroke(1.8f * unit))
                            segment(8, 3, 8, 21)
                            segment(12, 8, 16, 8)
                            segment(12, 12, 16, 12)
                        }
                        ToolIcon.HELP -> {
                            drawCircle(Muted, 9 * unit, style = Stroke(1.8f * unit))
                            drawArc(Muted, 180f, 220f, false,
                                topLeft = Offset(9 * unit, 6.7f * unit), size = Size(6 * unit, 6 * unit),
                                style = Stroke(1.6f * unit, cap = StrokeCap.Round))
                            segment(12, 12, 12, 13)
                            drawCircle(Muted, unit, Offset(12 * unit, 16.7f * unit))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTabs(mode: GameMode, select: (GameMode) -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(shape).background(Panel)
            .border(1.dp, Outline, shape).selectableGroup().padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        GameMode.entries.forEach { option ->
            val chosen = option == mode
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (chosen) VioletPanel else Panel)
                    .selectable(selected = chosen, onClick = { select(option) }, role = Role.Tab),
                contentAlignment = Alignment.Center
            ) {
                Text(if (option == GameMode.DAILY) "Daily" else "Practice",
                    color = if (chosen) Violet else Muted, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RoundHeader(
    mode: GameMode, number: Long, round: Round, feedback: String?, compact: Boolean,
    onResult: () -> Unit, resultReady: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (mode == GameMode.DAILY) "DAILY CHALLENGE" else "TRAINING ROOM",
            color = Violet, letterSpacing = 2.5.sp, style = MaterialTheme.typography.labelSmall)
        Text(if (mode == GameMode.DAILY) "Daily #$number" else "Practice round",
            style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold)
        AnimatedVisibility(round.status == GameStatus.PLAYING || !resultReady) {
            Text("Guess the 5-letter AI or tech term", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (round.status != GameStatus.PLAYING && resultReady) {
            Button(onClick = onResult, modifier = Modifier.heightIn(min = 48.dp)) { Text("View result") }
        } else {
            Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                Text(feedback ?: "${round.guesses.size} / $MAX_GUESSES guesses used",
                    Modifier.semantics { if (feedback != null) liveRegion = LiveRegionMode.Polite },
                    color = if (feedback != null) Color(0xFFFFC095) else Muted,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
    }
}

internal fun Modifier.shake(offset: Animatable<Float, *>) =
    offset { IntOffset(offset.value.dp.toPx().roundToInt(), 0) }
