package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*

private val HintInk = Color(0xFF002D1E)
private val HintCream = listOf(Color(0xFFFFF9E9), Color(0xFFFFECD2), Color(0xFFF9DEBA))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HintSheet(
    back: () -> Unit, content: @Composable ColumnScope.(Dp, Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = minOf(maxWidth * (486f / 510f), 500.dp)
        val u = width / 486
        val limit = maxHeight * .94f
        val shape = RoundedCornerShape(topStart = u * 55, topEnd = u * 55)
        ModalBottomSheet(
            onDismissRequest = back, sheetMaxWidth = width, shape = shape, dragHandle = null,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HintCream.first(), scrimColor = Color(0xA6001D26),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            val view = LocalView.current
            SideEffect {
                (view.parent as? DialogWindowProvider)?.window?.let { window ->
                    window.setDimAmount(0f)
                    WindowCompat.getInsetsController(window, view).apply {
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
            CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
                Column(Modifier.fillMaxWidth().heightIn(max = limit)
                    .background(Brush.verticalGradient(HintCream))
                    .border(u * 4, Color(0xFFFFFBEF), shape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.padding(top = u * 15).size(u * 64, u * 6)
                        .background(Color(0xFFDEB985), RoundedCornerShape(50)))
                    content(u, limit - u * 21)
                }
            }
        }
    }
}

@Composable
internal fun HintOfferSheet(
    kind: Hint, price: Long, enabled: Boolean, showVideo: Boolean, canWatch: Boolean, received: Boolean,
    videoReason: String?, pay: () -> Unit, watch: () -> Unit, dismiss: () -> Unit,
) {
    HintSheet(dismiss) { u, _ ->
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val (title, detail) = when (kind) {
                Hint.LETTER -> "Открыть букву?" to "Игра откроет одну букву на поле"
                Hint.WORD -> "Открыть слово?" to "Выбери слово, чтобы открыть его целиком"
                Hint.CLUE -> "Нужен намёк?" to "Выбери слово, чтобы узнать его значение"
            }
            Spacer(Modifier.height(u * 13))
            HintTitle(title, u)
            HintIllustration(kind, u)
            ReferenceText(detail, Modifier.width(u * 444).height(u * 52), 24 * u.value,
                HintInk, maxLines = 1)
            Spacer(Modifier.height(u * 12))
            HintButton(if (price == 0L) "Бесплатно" else "$price монет", u,
                enabled = enabled, coin = price > 0, click = pay)
            if (showVideo) {
                Spacer(Modifier.height(u * 12))
                HintButton(if (received) "Подсказка получена" else "Посмотреть рекламу", u,
                    enabled = canWatch, video = true, click = watch)
                if (!received && videoReason != null) {
                    ReferenceText(videoReason, Modifier.width(u * 418).padding(top = u * 10),
                        19 * u.value, HintInk, maxLines = 2)
                }
            }
            HintCancel(u, dismiss)
        }
    }
}

@Composable
internal fun InsufficientPanel(
    balance: Long, price: Long, dismiss: () -> Unit, shop: () -> Unit,
    video: (() -> Unit)?, videoEnabled: Boolean, videoReceived: Boolean, videoReason: String?,
) {
    val missing = (price - balance).coerceAtLeast(0L)
    val reason = videoReason?.takeIf { video != null && !videoReceived }
    val extra = (if (video != null) 94 else 0) + (if (reason != null) 54 else 0)
    CenteredGameDialog(dismiss) {
        // The third panel in mockup 06 uses a 448 × 410 card on a 504-wide stage.
        val u = minOf(maxWidth / 504, 1.dp)
        val height = u * (449 + extra)
        val shift = minOf(u * 19, ((maxHeight - height) / 2).coerceAtLeast(0.dp))
        CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
            Box(Modifier.align(Alignment.Center).offset(y = shift).width(u * 448)
                .verticalScroll(rememberScrollState()).height(height)
                .pointerInput(Unit) { detectTapGestures { } }) {
                GamePaper(Modifier.offset(y = u * 39).size(u * 448, u * (410 + extra)),
                    u * 51, u, textured = true) {}
                Flashes(Modifier.offset(u * 134, u * 18).size(u * 35, u * 50))
                Flashes(Modifier.offset(u * 279, u * 18).size(u * 35, u * 50)
                    .graphicsLayer { scaleX = -1f })
                Image(painterResource(R.drawable.redesign_ic_coin), null,
                    Modifier.align(Alignment.TopCenter).size(u * 92))
                GamePaper(Modifier.align(Alignment.TopEnd).padding(top = u * 5, end = u * 6)
                    .size(u * 66).semantics { contentDescription = "Закрыть" }
                    .headerPress(onClick = dismiss), u * 33, u) {
                    Image(painterResource(R.drawable.game_ic_close), null, Modifier.size(u * 32),
                        colorFilter = ColorFilter.tint(HintInk))
                }
                ReferenceText("Недостаточно монет", Modifier.align(Alignment.TopCenter)
                    .offset(y = u * 87).size(u * 408, u * 57).semantics { heading() },
                    40 * u.value, HintInk, maxLines = 1)
                ReferenceText("Нужно ещё $missing", Modifier.offset(y = u * 144).fillMaxWidth().height(u * 39),
                    30 * u.value, HintInk, maxLines = 1)
                ReferenceText("Стоимость $price  ·  Баланс $balance", Modifier.align(Alignment.TopCenter)
                    .offset(y = u * 183).size(u * 394, u * 34), 23 * u.value, HintInk, maxLines = 1)
                Box(Modifier.align(Alignment.TopCenter).offset(y = u * 234)) {
                    HintButton("В магазин", u, enabled = true, width = 394, height = u * 90, click = shop)
                }
                if (video != null) {
                    Box(Modifier.align(Alignment.TopCenter).offset(y = u * 338)) {
                        HintButton(if (videoReceived) "Подсказка получена" else "Подсказка за видео",
                            u, enabled = videoEnabled, video = true, width = 394, height = u * 80, click = video)
                    }
                    if (reason != null) {
                        ReferenceText(reason, Modifier.align(Alignment.TopCenter)
                            .offset(y = u * 422).size(u * 392, u * 52), 19 * u.value, HintInk, maxLines = 2)
                    }
                }
                GamePaper(Modifier.align(Alignment.TopCenter).offset(y = u * (338 + extra))
                    .size(u * 374, u * 80).headerPress(onClick = dismiss), u * 40, u) {
                    ReferenceText("Отмена", size = 40 * u.value, color = HintInk, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun HintTitle(text: String, u: Dp) {
    ReferenceText(text, Modifier.width(u * 440).height(u * 64).semantics { heading() },
        43 * u.value, HintInk, maxLines = 1)
}

@Composable
private fun HintIllustration(kind: Hint, u: Dp) {
    Box(Modifier.size(u * 310, u * 161), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val unit = size.width / 310
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB900), Color(0x00FFDC39)),
                radius = 110 * unit), radius = 110 * unit)
            for (side in listOf(-1, 1)) for (i in -1..1) {
                val at = center + Offset(side * (108 - 12 * kotlin.math.abs(i)) * unit, i * 43 * unit)
                rotate(i * side * 31f, at) {
                    val a = at - Offset(11 * unit, 0f)
                    val b = at + Offset(11 * unit, 0f)
                    drawLine(Color(0xFFFFFBDD), a, b, 12 * unit, StrokeCap.Round)
                    drawLine(Brush.verticalGradient(listOf(Color(0xFFFFF78B), Color(0xFFFFCF00),
                        Color(0xFFED8400)), at.y - 5 * unit, at.y + 5 * unit),
                        a, b, 10 * unit, StrokeCap.Round)
                }
            }
        }
        val letter = kind == Hint.LETTER
        Image(painterResource(if (letter) R.drawable.item_lightbulb else R.drawable.item_open_book),
            null, Modifier.size(u * (if (letter) 160 else 146)))
    }
}

@Composable
private fun HintButton(
    label: String, u: Dp, enabled: Boolean, video: Boolean = false, coin: Boolean = false,
    click: () -> Unit, width: Int = 418, height: Dp = maxOf(48.dp, u * 83),
) {
    val pill = RoundedCornerShape(50)
    val colors = if (video) listOf(Color(0xFF5BD858), Color(0xFF0DAD42), Color(0xFF007439))
        else listOf(Color(0xFFFFF888), Color(0xFFFFE115), Color(0xFFFFBE00))
    Box(Modifier.width(u * width).height(height)
        .alpha(if (enabled) 1f else .55f)
        .headerPress(light = video, enabled = enabled, onClick = click)
        .shadow(u * 6, pill).background(if (video) Color(0xFF005E33) else Color(0xFFB97400), pill)
        .padding(bottom = u * 5).background(Brush.verticalGradient(colors), pill)
        .border(u * 2, Color(0xFFFFFBE9), pill), contentAlignment = Alignment.Center) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = u * 4).size(u * (width - 38), u * 13)
            .background(Brush.verticalGradient(listOf(Color(0x68FFFFFF), Color.Transparent)), pill))
        Row(Modifier.fillMaxHeight().padding(horizontal = u * 23), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
            if (video) {
                Canvas(Modifier.size(u * 51, u * 37).background(Brush.verticalGradient(HintCream),
                    RoundedCornerShape(u * 11))) {
                    val triangle = Path().apply {
                        moveTo(size.width * .39f, size.height * .22f)
                        lineTo(size.width * .71f, size.height * .5f)
                        lineTo(size.width * .39f, size.height * .78f)
                        close()
                    }
                    drawPath(triangle, Color(0xFF00773D))
                }
                Spacer(Modifier.width(u * 10))
            } else if (coin) {
                Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(u * 62))
                Spacer(Modifier.width(u * 8))
            }
            ReferenceText(label, Modifier.weight(1f, fill = false).fillMaxHeight(),
                (if (video) 28 else 37) * u.value, if (video) Color.White else HintInk, maxLines = 1)
        }
    }
}

@Composable
private fun HintCancel(u: Dp, dismiss: () -> Unit) {
    Spacer(Modifier.height(u * 18))
    val pill = RoundedCornerShape(50)
    ReferenceText("Отмена", Modifier.width(u * 318).height(maxOf(48.dp, u * 65))
        .headerPress(onClick = dismiss).shadow(u * 7, pill).background(Brush.verticalGradient(HintCream), pill)
        .border(u * 2, Color(0xFFFFFBE9), pill), 29 * u.value, HintInk, maxLines = 1)
    Spacer(Modifier.height(u * 50))
}

@Composable
internal fun HintChoiceSheet(
    level: Level, session: Session, kind: Hint, visible: Set<String>, target: String?,
    quick: Boolean, price: Long, forVideo: Boolean, enabled: Boolean,
    select: (String?) -> Unit, accept: () -> Unit, back: () -> Unit, dismiss: () -> Unit,
) {
    val letter = kind == Hint.LETTER
    val action = when {
        forVideo -> "Посмотреть рекламу"
        kind == Hint.CLUE -> "Получить намёк"
        else -> "Открыть"
    }
    HintSheet(back) { u, limit ->
        val paid = !forVideo && price > 0
        val label = if (paid) "$action за $price" else action
        if (quick) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(u * 13))
                HintTitle(if (forVideo) "Подсказка за видео" else "Открыть букву?", u)
                HintIllustration(kind, u)
                ReferenceText(if (forVideo) "Посмотри видео, чтобы открыть букву" else "Игра откроет одну букву на поле",
                    Modifier.width(u * 444).height(u * 52),
                    24 * u.value, HintInk, maxLines = 1)
                Spacer(Modifier.height(u * 12))
                HintButton(label, u, enabled, forVideo, paid, accept)
                HintCancel(u, dismiss)
            }
        } else {
            val slots = remember(level, session.solved) { level.slots.filterNot { it.id in session.solved } }
            var crossing by remember(level) { mutableStateOf<Cell?>(null) }
            val candidates = crossing?.let { cell -> slots.filter { cell in it.cells } } ?: slots
            val selected = slots.find { it.id == target }?.cells.orEmpty()
            val listScroll = rememberScrollState()
            LaunchedEffect(target) {
                if (target != null && !letter) listScroll.animateScrollTo(0)
            }
            LaunchedEffect(crossing) {
                if (crossing != null) listScroll.scrollTo(listScroll.maxValue)
                else listScroll.scrollTo(0)
            }
            val compact = limit < u * 580
            Column(Modifier.fillMaxWidth().height(minOf(limit, u * (if (letter) 654 else 860))),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(u * 10))
                HintTitle(if (letter) "Выбери клетку" else "Выбери слово", u)
                Column(Modifier.width(u * 426).weight(1f).verticalScroll(listScroll),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    HintGrid(level, visible, u,
                        highlighted = { cell -> cell.key == target || cell in selected || cell == crossing },
                        selectable = { cell ->
                            if (letter) cell.key !in visible else slots.any { cell in it.cells }
                        },
                        choose = { cell ->
                            if (letter) select(cell.key)
                            else {
                                val matches = slots.filter { cell in it.cells }
                                crossing = if (matches.size > 1 && crossing != cell) cell else null
                                select(matches.singleOrNull()?.id)
                            }
                        })
                    if (!letter) {
                        if (crossing != null) {
                            ReferenceText("Все слова", Modifier.fillMaxWidth().height(48.dp)
                                .headerPress { crossing = null; select(null) }, 24 * u.value, Color(0xFF00784C))
                        }
                        candidates.forEach { slot ->
                            HintWordRow(slot, visible, slot.id == target, u) {
                                select(slot.id)
                                crossing = null
                            }
                        }
                    }
                }
                Spacer(Modifier.height(u * 12))
                HintButton(label, u, enabled, forVideo, paid, accept)
                if (compact) {
                    ReferenceText("Отмена", Modifier.width(u * 318).height(48.dp)
                        .headerPress(onClick = dismiss), 26 * u.value, HintInk)
                } else HintCancel(u, dismiss)
            }
        }
    }
}

private val HintGold = listOf(Color(0xFFFFF68E), Color(0xFFFFC213))
private val HintGreen = listOf(Color(0xFF008C60), Color(0xFF004538))

@Composable
private fun HintGrid(
    level: Level, visible: Set<String>, u: Dp, highlighted: (Cell) -> Boolean,
    selectable: (Cell) -> Boolean, choose: (Cell) -> Unit,
) {
    val cells = remember(level) { level.cells }
    val step = minOf(u * 62, u * 414 / level.columns, u * 336 / level.rows).coerceAtLeast(32.dp)
    val shape = RoundedCornerShape(step * .18f)
    Box(Modifier.padding(vertical = u * 14).horizontalScroll(rememberScrollState())) {
        Box(Modifier.size(step * level.columns, step * level.rows)) {
            cells.forEach { (cell, ch) ->
                val known = cell.key in visible
                val active = highlighted(cell)
                val colors = when {
                    active -> HintGold
                    known -> HintGreen
                    else -> HintCream
                }
                val edge = when {
                    active -> Color(0xFFE18D00)
                    known -> Color(0xFF003B2D)
                    else -> Color(0xFFC89864)
                }
                val symbol = if (known) ch.toString() else ""
                ReferenceText(symbol, Modifier.offset(step * cell.column, step * cell.row)
                    .size(step).padding(u * 2).shadow(if (active) u * 5 else u * 2, shape)
                    .clip(shape).background(Brush.verticalGradient(colors))
                    .border(if (active) u * 3 else u * 1.5f, edge, shape)
                    .semantics {
                        contentDescription = "Ряд ${cell.row + 1}, столбец ${cell.column + 1}"
                        selected = active
                    }.clickable(enabled = selectable(cell)) { choose(cell) },
                    step.value * .64f, if (known && !active) Color.White else HintInk, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HintWordRow(slot: Slot, visible: Set<String>, active: Boolean, u: Dp, click: () -> Unit) {
    val shape = RoundedCornerShape(u * 23)
    val horizontal = slot.direction == Direction.ACROSS
    val direction = if (horizontal) "По горизонтали" else "По вертикали"
    val mask = slot.cells.mapIndexed { index, cell ->
        if (cell.key in visible) slot.word[index].toString() else "•"
    }.joinToString(" ")
    Row(Modifier.padding(vertical = u * 5).width(u * 416).height(maxOf(48.dp, u * 66))
        .semantics { selected = active; contentDescription = "Ряд ${slot.row + 1}, столбец ${slot.column + 1}" }
        .headerPress(onClick = click).shadow(u * 3, shape)
        .background(Brush.verticalGradient(if (active) HintGold else HintCream), shape)
        .border(u * 2, if (active) Color(0xFFF7A000) else Color.White, shape)
        .padding(horizontal = u * 12), verticalAlignment = Alignment.CenterVertically) {
        ReferenceText(if (horizontal) "→" else "↓", Modifier.width(u * 36), 31 * u.value, HintInk)
        ReferenceText(direction, Modifier.weight(1f), 20 * u.value, HintInk, maxLines = 1)
        ReferenceText(mask, Modifier.weight(1f), 26 * u.value, HintInk, maxLines = 1)
        ReferenceText(if (active) "✓" else "", Modifier.width(u * 28), 25 * u.value, HintInk)
    }
}
