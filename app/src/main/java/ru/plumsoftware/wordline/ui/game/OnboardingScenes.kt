package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*

/** Shared entrance shell; shrinking the art leaves every action reachable on short screens. */
@Composable
internal fun EntryStage(highContrast: Boolean = false, contentReserve: Dp = 500.dp, content: @Composable ColumnScope.(Dp) -> Unit) {
    Box(Modifier.fillMaxSize().background(if (highContrast) Brush.verticalGradient(listOf(Color.White, Color.White))
        else Brush.verticalGradient(listOf(Color(0xFF007D98), Color(0xFF00A2AF), Color(0xFF007F89))))) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
            val fontScale = LocalDensity.current.fontScale
            val heroHeight = (maxHeight - contentReserve * fontScale.coerceAtLeast(1f)).coerceIn(120.dp, 280.dp)
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                content(heroHeight)
            }
        }
    }
}

/** Open composition: the destination and a letter gesture lead directly into the first lesson. */
@Composable
fun WelcomeScreen(busy: Boolean, onStart: () -> Unit, onSkip: () -> Unit, onPrivacy: () -> Unit = {},
                  highContrast: Boolean = false) {
    val foreground = if (highContrast) Redesign.ink else Redesign.onGreen
    Box(Modifier.fillMaxSize().background(if (highContrast) Brush.verticalGradient(listOf(Color.White, Color.White))
        else Brush.verticalGradient(listOf(Color(0xFF006E87), Color(0xFF0098A1), Color(0xFF006D78))))) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val heroHeight = (maxHeight - 512.dp * fontScale).coerceIn(120.dp, 280.dp)
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onSkip, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Пропустить", color = foreground, fontSize = 15.sp)
                    }
                }
                Text("Соединяй буквы.\nОткрывай миры.", Modifier.fillMaxWidth().semantics { heading() },
                    color = foreground, fontSize = 30.sp, lineHeight = 36.sp,
                    fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Image(painterResource(R.drawable.redesign_hero_cozy_bay), null,
                    Modifier.fillMaxWidth().height(heroHeight), contentScale = ContentScale.Fit)
                WelcomeWordGesture(Modifier.fillMaxWidth().height(92.dp))
                RedesignButton("Начать", Modifier.fillMaxWidth().heightIn(min = 60.dp), enabled = !busy, onClick = onStart)
                TextButton(onClick = onPrivacy, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Конфиденциальность", color = foreground, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** A decorative example only; onboarding actions and real tutorial progress stay in their existing callbacks. */
@Composable
private fun WelcomeWordGesture(modifier: Modifier) {
    BoxWithConstraints(modifier.clearAndSetSemantics {
        contentDescription = "Пример соединения букв: Л, И, С, Т — слово ЛИСТ"
    }) {
        val disc = minOf(maxWidth / 5, 52.dp)
        Canvas(Modifier.fillMaxSize()) {
            val points = (0..3).map { index ->
                Offset(size.width * ((index + .5f) / 4f), size.height * if (index % 2 == 0) .66f else .34f)
            }
            points.zipWithNext().forEach { (start, end) ->
                drawLine(Color(0x55003F45), start + Offset(0f, 3.dp.toPx()), end + Offset(0f, 3.dp.toPx()),
                    strokeWidth = 9.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Redesign.selected, start, end, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        "ЛИСТ".forEachIndexed { index, letter ->
            val y = maxHeight * if (index % 2 == 0) .66f else .34f
            PlaySurface(Modifier.offset(x = maxWidth * ((index + .5f) / 4f) - disc / 2, y = y - disc / 2)
                .size(disc).border(2.dp, Redesign.selected, CircleShape), disc / 2) {
                ReferenceText(letter.toString(), Modifier.fillMaxSize(), 29f)
            }
        }
    }
}

/** The live tutorial reuses the canonical gameplay layout; its guide never supplies answers to the engine. */
@Composable
internal fun TutorialScene(
    state: AppState, level: Level, session: Session, enabled: Boolean, inputEpoch: Int,
    online: Boolean, back: () -> Unit, bonus: () -> Unit, submit: (String) -> Unit,
    shuffle: () -> Unit, dragging: (Boolean) -> Unit, hint: (Hint) -> Unit,
    quickHint: () -> Unit, understood: () -> Unit, adVisible: Boolean = false,
) {
    val word = level.slots.first().word
    val guide = remember(level, session.solved) {
        if (session.solved.isNotEmpty()) emptyList() else {
            val available = level.letters.indices.toMutableList()
            word.mapNotNull { letter ->
                available.firstOrNull { level.letters[it] == letter }?.also { available.remove(it) }
            }
        }
    }
    val tapInput = state.settings.tapInput || rememberTouchExplorationEnabled()
    PlayScene(state, level, session, enabled, inputEpoch, online,
        onBack = back, onBonus = bonus, onSubmit = submit, onShuffle = shuffle,
        onDragging = dragging, onHint = hint, onQuickHint = quickHint, adVisible = adVisible,
        tutorialWord = word, tutorialGuide = guide, tutorialTapInput = tapInput, onTutorialDismiss = understood)
}

@Composable
internal fun TutorialCoach(
    word: String, selection: String, dragging: Boolean, tapInput: Boolean, solved: Boolean,
    feedback: String, modifier: Modifier, dismiss: () -> Unit,
) {
    PlaySurface(modifier, 22.dp) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ReferenceText(when {
                    solved -> "Отлично! Продолжай"
                    selection.isNotEmpty() && dragging -> "Отпусти палец"
                    selection.isNotEmpty() -> "Нажми «Проверить»"
                    tapInput -> "Нажимай буквы по порядку"
                    else -> "Соедини буквы"
                }, Modifier.fillMaxWidth(), 19f)
                ReferenceText(when {
                    solved -> "Найди остальные слова в кроссворде"
                    feedback.isNotBlank() -> feedback
                    selection.isNotEmpty() -> selection
                    else -> word.toList().joinToString(" → ")
                }, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, 16f)
            }
            ReferenceBack(Modifier.size(48.dp), dismiss, R.drawable.game_ic_close, "Скрыть подсказку обучения")
        }
    }
}

@Preview(name = "Redesign — приветствие", widthDp = 360, heightDp = 720)
@Composable
private fun WelcomePreview() {
    GameTheme(false) { WelcomeScreen(false, {}, {}, {}) }
}
