package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*
import kotlinx.coroutines.delay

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
    val world = ((session.levelId - 1) / 100).coerceIn(0, 9)
    val title = when (session.mode) {
        Mode.DAILY -> "Кроссворд дня"
        Mode.TUTORIAL -> "Обучение"
        Mode.FREE -> "Свободная игра"
        else -> "Уровень ${level.id}"
    }
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            GameplayBackdrop(world, state.settings.highContrast)
            BoxWithConstraints(Modifier.widthIn(max = 600.dp).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val font = LocalDensity.current.fontScale
                val height = maxOf(maxHeight, if (font > 1.15f) (820 * font).dp else 620.dp)
                val width = minOf(maxWidth, height * .64f)
                val u = minOf(width / 512, height / 1024)
                val layout = ReferenceLayout(width, height, 1024f, 512f)
                Box(Modifier.align(Alignment.TopCenter).width(width).fillMaxHeight()
                    .verticalScroll(rememberScrollState()).height(height)) {
                    with(layout) {
                        val board = frame(32, 104, 447, 372)
                        GamePaper(board, u * 40, u, textured = true) {}
                        if (!state.settings.highContrast) BoardFoliage(world)
                        ReferenceBoard(level, session, selection, state.settings.largeLetters,
                            board.padding(horizontal = width * .037f)
                                .padding(top = height * .028f, bottom = height * .038f + u * 4),
                            minimumTile = if (font > 1.15f) (34 * font).dp else 24.dp)
                        GameplayHeader(title, state.snapshot?.profile?.coins ?: 0L, u,
                            session.solved.size, level.slots.size, onBack) { hub.go("wallet") }
                        if (tutorialWord != null && onTutorialDismiss != null) {
                            TutorialCoach(tutorialWord, selection, dragging, tutorialTapInput,
                                session.solved.isNotEmpty(), feedback, frame(20, 444, 472, 104), onTutorialDismiss)
                        } else {
                            val pool = level.bonusPool.size
                            if (pool > 0) {
                                val (count, goal) = bonusProgress(session.bonus.size, pool)
                                GamePaper(frame(99, 448, 309, 53).headerPress(enabled = enabled && !dragging,
                                    onClick = onBonus), u * 27, u) {
                                    Row(Modifier.fillMaxSize().padding(horizontal = u * 19),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Icon(painterResource(R.drawable.game_ic_book), null,
                                            Modifier.size(u * 43), tint = PlayInk)
                                        ReferenceText("Доп. слова  $count/$goal", Modifier.weight(1f).fillMaxHeight(),
                                            26 * u.value, maxLines = 1)
                                    }
                                }
                            }
                            val message = selection.ifEmpty { feedback }
                            if (message.isNotBlank()) {
                                Box(frame(24, 507, 464, 43), contentAlignment = Alignment.Center) {
                                    PlaySurface(Modifier.fillMaxHeight().widthIn(min = u * 115)
                                        .semantics { liveRegion = LiveRegionMode.Polite }, u * 24,
                                        colors = listOf(Color(0xFF198743), Color(0xFF004620))) {
                                        ReferenceText(message, Modifier.padding(horizontal = u * 18),
                                            (if (selection.isEmpty()) 21 else 32) * u.value,
                                            Redesign.onGreen, maxLines = 1)
                                    }
                                }
                            }
                        }
                        Box(frame(0, 552, 512, 324), contentAlignment = Alignment.Center) {
                            val wheel = minOf(width * (325f / 512), height * (324f / 1024))
                                .coerceAtLeast(minOf(180.dp, width))
                            LetterWheel(level, session, state.settings.tapInput, state.settings.largeLetters,
                                enabled, inputEpoch, onSubmit, onShuffle, { dragging = it; onDragging(it) },
                                Modifier.size(wheel), onSelectionChange = { selection = it }, guide = tutorialGuide)
                        }
                        Row(frame(22, 910, 470, 90), horizontalArrangement = Arrangement.spacedBy(u * 12)) {
                            ShopHint.entries.forEach { hint ->
                                if (hint.available(session)) {
                                    val price = hint.price(state.economy, session)
                                    val cost = if (price == 0L) "Бесплатно" else "$price монет"
                                    val action = if (hint == ShopHint.Letter) onQuickHint else ({ onHint(hint.kind) })
                                    GamePaper(Modifier.weight(1f).fillMaxHeight()
                                        .semantics { contentDescription = "${hint.description}. $cost" }
                                        .headerPress(enabled = enabled && !dragging, onClick = action), u * 31, u) {
                                        Row(Modifier.fillMaxSize().padding(horizontal = u * 17),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Image(painterResource(if (hint == ShopHint.Letter) R.drawable.item_lightbulb else hint.icon),
                                                null, Modifier.size(u * 76))
                                            ReferenceText(hint.title, Modifier.weight(1f).fillMaxHeight(),
                                                34 * u.value, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        if (!online) ReferenceText("Без сети · игра доступна", frame(0, 1002, 512, 22)
                            .background(Color(0x99002C27)), 14 * u.value, Color.White, maxLines = 1)
                    }
                }
            }
        }
    }
}
