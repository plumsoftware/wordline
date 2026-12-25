package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*
import java.text.NumberFormat
import java.util.Locale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn

internal val PlayInk = Redesign.ink
internal val PlayPaper = Redesign.cream
internal val PlayMint = listOf(Color(0xFFB9FFD1), Color(0xFF86EDB1))

/** Native surfaces: artwork never contains a label, a price, or a touch target. */
@Composable
internal fun PlaySurface(
    modifier: Modifier = Modifier, radius: Dp = 16.dp,
    colors: List<Color> = PlayPaper, enabled: Boolean = true,
    description: String? = null, onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier.shadow(3.dp, shape).clip(shape).background(Brush.verticalGradient(colors))
        .border(1.dp, Color(0xFFFFFCEB), shape)
        .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
        .then(if (description != null) Modifier.semantics(mergeDescendants = true) { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center, content = content)
}

/** One foreground composition for every world, level, mode and connection state. */
@Composable
internal fun PlayScene(
    state: AppState, level: Level, session: Session, enabled: Boolean, inputEpoch: Int,
    online: Boolean, onBack: () -> Unit, onBonus: () -> Unit,
    onSubmit: (String) -> Unit, onShuffle: () -> Unit,
    onDragging: (Boolean) -> Unit, onHint: (Hint) -> Unit, onQuickHint: () -> Unit, adVisible: Boolean = false,
    tutorialWord: String? = null, tutorialGuide: List<Int> = emptyList(), tutorialTapInput: Boolean = false,
    onTutorialDismiss: (() -> Unit)? = null,
) {
    var selection by remember(session.id, inputEpoch, session.order) { mutableStateOf("") }
    var dragging by remember(session.id, inputEpoch) { mutableStateOf(false) }
    var feedback by remember(session.id) { mutableStateOf("") }
    val hub = LocalHubNavigation.current
    LaunchedEffect(state.feedback) {
        feedback = state.feedback
        if (feedback.isNotEmpty()) { delay(2200); feedback = "" }
    }
    Box(Modifier.fillMaxSize()) {
        WorldBackdrop(state, Modifier.fillMaxSize(), index = ((session.levelId - 1) / 100).coerceIn(0, 9))
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val fontScale = LocalDensity.current.fontScale
            val large = fontScale > 1.3f
            val sceneHeight = if (large) maxOf(maxHeight, (820 * fontScale).dp) else maxOf(maxHeight, 640.dp)
            BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).height(sceneHeight)) {
                val h = maxHeight
                val w = maxWidth
                fun zone(y: Float, height: Float, width: Float = 1f) = Modifier
                    .align(Alignment.TopCenter).offset(y = h * y).width(w * width).height(h * height)
                Row(zone(.005f, .075f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaySurface(Modifier.width(58.dp).heightIn(min = 48.dp), 18.dp, onClick = onBack, description = "Пауза") {
                        Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painterResource(R.drawable.redesign_ic_pause), null, Modifier.size(24.dp))
                            ReferenceText("Пауза", size = 12f)
                        }
                    }
                    PlaySurface(Modifier.weight(1f).heightIn(min = 40.dp), 24.dp) {
                        ReferenceText(when {
                            session.mode == Mode.DAILY -> "Кроссворд дня"
                            session.mode == Mode.TUTORIAL -> "Обучение"
                            session.mode == Mode.FREE -> "Свободная игра"
                            else -> "Уровень ${level.id}"
                        }, Modifier.padding(horizontal = 8.dp, vertical = 6.dp), 19f)
                    }
                    RedesignCoins(state.snapshot?.profile?.coins ?: 0, onClick = { hub.go("wallet") })
                }
                RedesignProgress(session.solved.size, level.slots.size, zone(.083f, .03f, .56f))
                PlaySurface(zone(.119f, .353f, .9f), 24.dp) {
                    ReferenceBoard(level, session, selection, state.settings.largeLetters,
                        Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 22.dp), minimumTile = (36 * maxOf(1f, fontScale)).dp)
                }
                if (tutorialWord != null && onTutorialDismiss != null) {
                    TutorialCoach(tutorialWord, selection, dragging, tutorialTapInput, session.solved.isNotEmpty(), feedback,
                        zone(.453f, .098f, .9f), onTutorialDismiss)
                } else {
                val pool = level.bonusPool.size
                val complete = pool > 0 && session.bonus.size >= pool
                val goal = if (complete) pool else minOf(5, pool)
                val count = if (complete || pool < 5) session.bonus.size else session.bonus.size % 5
                PlaySurface(zone(.453f, .052f, .68f), 26.dp, enabled = enabled && !dragging, onClick = onBonus) {
                    Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(painterResource(R.drawable.redesign_ic_extra_words), null, Modifier.size(28.dp))
                        ReferenceText("Доп. слова  $count/$goal", Modifier.weight(1f), 18f, maxLines = 1)
                    }
                }
                // The slot exists even when empty: no input-driven movement of the board or wheel.
                Box(zone(.511f, .04f, .75f), contentAlignment = Alignment.Center) {
                    if (selection.isNotEmpty()) PlaySurface(Modifier.fillMaxHeight().widthIn(min = 100.dp), 24.dp, colors = Redesign.green) {
                        ReferenceText(selection, Modifier.padding(horizontal = 14.dp), 23f, Redesign.onGreen, maxLines = 1)
                    } else if (feedback.isNotBlank() || session.mode == Mode.TUTORIAL) ReferenceText(feedback.ifBlank { "Соединяй буквы и находи слова" },
                        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, 15f,
                        if (state.settings.highContrast) Redesign.ink else Redesign.onGreen)
                }
                }
                Box(zone(.556f, .324f), contentAlignment = Alignment.Center) {
                    val wheel = minOf(w * .7f, h * .324f, 290.dp)
                    LetterWheel(level, session, state.settings.tapInput, state.settings.largeLetters, enabled, inputEpoch,
                        onSubmit, onShuffle, { dragging = it; onDragging(it) }, Modifier.size(wheel),
                        onSelectionChange = { selection = it }, guide = tutorialGuide)
                }
                Row(zone(.902f, .085f).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Triple("Буква", R.drawable.redesign_ic_hint_letter, Hint.LETTER),
                        Triple("Цель", R.drawable.redesign_ic_hint_target, Hint.LETTER)).forEach { (label, icon, hint) ->
                        PlaySurface(Modifier.weight(1f).fillMaxHeight(), 23.dp, enabled = enabled && !dragging,
                            description = "$label. Выбор клетки. ${if(session.replay || session.mode == Mode.TUTORIAL && !session.tutorialLetterUsed) 0 else state.economy.letter} монет",
                            onClick = { if(label == "Буква") onQuickHint() else onHint(hint) }) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(icon), null, Modifier.size(37.dp))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ReferenceText(label, size = 20f)
                                    ReferenceText(if (session.replay || session.mode == Mode.TUTORIAL && !session.tutorialLetterUsed) "Бесплатно" else "${state.economy.letter} монет", size = 12f)
                                }
                            }
                        }
                    }
                }
                if (!online) Text("Без сети · игра доступна", Modifier.align(Alignment.BottomCenter),
                    color = if (state.settings.highContrast) Redesign.ink else Redesign.onGreen, fontSize = 10.sp)
            }
        }
    }
}
