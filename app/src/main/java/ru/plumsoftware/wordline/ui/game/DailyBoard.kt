package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.TaskSpec

private val LocalDailyAtlas = staticCompositionLocalOf<State<ImageBitmap?>?> { null }

// Transparent decorations only. Labels, counters and hit targets are Compose elements.
@Composable
internal fun DailyArt(index: Int, modifier: Modifier) {
    val atlas = LocalDailyAtlas.current
    val bitmap = if (atlas == null) gameBitmap(R.drawable.daily_decor) else atlas.value
    if (bitmap == null) {
        Box(modifier)
        return
    }
    val sprite = remember(bitmap, index) {
        val w = bitmap.width / 3
        val h = bitmap.height / 3
        BitmapPainter(bitmap, IntOffset(index % 3 * w, index / 3 * h), IntSize(w, h))
    }
    Image(sprite, null, modifier, contentScale = ContentScale.Fit)
}

private val ivory = listOf(Color(0xFFFFF5E6), Color(0xFFF9E5CB), Color(0xFFFDEBD1))
private val sun = listOf(Color(0xFFFFF894), Color(0xFFFFE007), Color(0xFFFFD000), Color(0xFFE7A000))

@Composable
internal fun DailyBoard(
    state: AppState, back: () -> Unit, current: Int, claimed: Boolean, active: Boolean, done: Boolean,
    missions: List<TaskSpec>, claimGift: () -> Unit, play: () -> Unit,
    action: (TaskSpec) -> Unit,
) {
    val snapshot = requireNotNull(state.snapshot)
    val world = snapshot.world
    val rewards = state.economy.gifts
    val hub = LocalHubNavigation.current
    val atlas = rememberUpdatedState(gameBitmap(R.drawable.daily_decor))
    if (!claimed) gameBitmap(R.drawable.reward_ribbon_gift)
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont, LocalDailyAtlas provides atlas) {
        Box(Modifier.fillMaxSize()) {
            WorldBackdrop(state, Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }, index = 0, home = true)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val width = maxWidth
                val height = maxOf(maxHeight, width * 1.82f, 600.dp)
                val grid = ReferenceLayout(width, height, 1130f, 566f)
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Box(Modifier.width(width).height(height)) {
                        with(grid) {
                            DailyHeader(back, snapshot.profile?.coins ?: 0L) { hub.go("wallet") }
                            PlaySurface(frame(20,164,527,435), 38.dp * scale, ivory) {}
                            ReferenceText("Ежедневная награда", frame(111,173,343,51), 33*scale, maxLines = 1)
                            Flashes(frame(60,176,42,52))
                            Flashes(frame(464,176,42,52).graphicsLayer { scaleX = -1f })
                            for (day in 0..6) {
                                val tile = if (day == 6) frame(390,238,143,207)
                                    else frame(36 + day % 3 * 117,238 + day / 3 * 108,110,101)
                                GiftTile(tile, day, rewards.getOrNull(day) ?: 0L, day == current && !claimed,
                                    day < current || day == current && claimed)
                            }
                            PlaySurface(frame(171,452,199,55), 30.dp * scale, ivory) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.fillMaxHeight().aspectRatio(1f))
                                    ReferenceText(rewards[current].toString(), Modifier.padding(horizontal = 8.dp), 43*scale, maxLines = 1)
                                }
                            }
                            DailyArt(1, frame(12,511,91,92).rotate(42f))
                            DailyArt(1, frame(463,511,91,92).rotate(-42f))
                            PlaySurface(frame(77,508,411,77), 42.dp * scale, if (claimed) Redesign.green else sun,
                                enabled = !state.busy && !claimed, onClick = if (claimed) null else claimGift) {
                                ReferenceText(if (claimed) "Получено" else "Забрать", Modifier.fillMaxSize(),
                                    48*scale, if (claimed) Redesign.onGreen else PlayInk, maxLines = 1)
                            }

                            PlaySurface(frame(20,612,527,469), 38.dp * scale, ivory) {}
                            DailyArt(2, frame(36,620,50,50))
                            DailyArt(2, frame(481,620,50,50).graphicsLayer { scaleX = -1f })
                            ReferenceText("Ежедневные задания", frame(89,615,388,52), 34*scale, maxLines = 1)
                            missions.forEachIndexed { index, task ->
                                val got = "task:${world.effectiveDate}:${task.id}" in world.claims
                                MissionRow(673 + index * 98, task, got, state.busy) { action(task) }
                            }
                            PlaySurface(frame(31,972,506,99), 26.dp * scale, ivory) {}
                            DailyArt(7, frame(38,964,113,113))
                            ReferenceText("Кроссворд\nдня", frame(154,980,181,74), 29*scale,
                                align = TextAlign.Left, maxLines = 2)
                            if (done) ReferenceCheck(frame(472,994,52,52).semantics { contentDescription = "Пройдено" })
                            else PlaySurface(frame(342,988,178,67), 34.dp * scale, sun,
                                enabled = !state.busy, onClick = play) {
                                ReferenceText(if (active) "Продолжить" else "Играть",
                                    Modifier.fillMaxSize().padding(horizontal = 5.dp), 33*scale, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceLayout.DailyHeader(back: () -> Unit, coins: Long, shop: () -> Unit) {
    TitleCard("Задания дня", frame(82,40,406,117), 53*scale)
    DailyArt(0, frame(193,-55,184,184))
    val diameter = 56.dp * scale
    val target = maxOf(48.dp, diameter)
    RoundBackButton(Modifier.offset(x = 60.dp * scale - target / 2f,
        y = (36.dp * scale - target / 2f).coerceAtLeast(0.dp)).size(target), diameter, back)
    Box(frame(418, 7, 129, 55).semantics { contentDescription = "$coins монет. Магазин" }
        .headerPress(light = true, onClick = shop)) {
        PlaySurface(Modifier.align(Alignment.CenterEnd).fillMaxWidth(123f / 129f).fillMaxHeight(.8f),
            24.dp * scale, Redesign.green) {
            ReferenceText(coinLabel(coins), Modifier.fillMaxSize().padding(start = 44.dp*scale, end = 6.dp*scale),
                31*scale, Redesign.onGreen, maxLines = 1)
        }
        Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.fillMaxHeight().aspectRatio(1f))
    }
}

@Composable
internal fun RoundBackButton(modifier: Modifier, diameter: androidx.compose.ui.unit.Dp, back: () -> Unit) {
    Box(modifier.semantics { contentDescription = "Назад" }
        .headerPress(onClick = back), contentAlignment = Alignment.Center) {
        Box(Modifier.size(diameter).shadow(5.dp, CircleShape)
            .background(Color(0xFFD8A366), CircleShape).padding(bottom = diameter * .065f)
            .background(Brush.verticalGradient(ivory), CircleShape)
            .border(diameter * .04f, Color(0xFFFFF8E8), CircleShape),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(diameter * .44f)) {
                val arrow = Path().apply {
                    moveTo(size.width * .9f, size.height * .5f)
                    lineTo(size.width * .12f, size.height * .5f)
                    moveTo(size.width * .49f, size.height * .12f)
                    lineTo(size.width * .1f, size.height * .5f)
                    lineTo(size.width * .49f, size.height * .88f)
                }
                drawPath(arrow, Color(0xFF032D21), style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = size.width * .21f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
internal fun Flashes(modifier: Modifier) {
    Canvas(modifier) {
        for (i in -1..1) {
            val a = Offset(size.width * (if (i == 0) .14f else .52f), size.height * (.5f + i*.38f))
            val b = Offset(a.x + size.width * .35f, size.height * (.54f + i*.23f))
            drawLine(Color(0xFFE09200), a, b, size.width * .26f, StrokeCap.Round)
            drawLine(Color(0xFFFFDD00), a, b, size.width * .19f, StrokeCap.Round)
        }
    }
}

@Composable
private fun ReferenceLayout.GiftTile(modifier: Modifier, day: Int, reward: Long, today: Boolean, got: Boolean) {
    val status = when { got -> "Получено"; today -> "Сегодня"; else -> "Впереди" }
    val shape = RoundedCornerShape(22.dp * scale)
    val colors = when {
        today -> listOf(Color(0xFFFFFFBA), Color(0xFFFFDC00), Color(0xFFFFC504))
        day == 6 -> listOf(Color(0xFFFFF3D0), Color(0xFFFFD75A), Color(0xFFFFE598))
        else -> ivory
    }
    Box(modifier.shadow(if (today) 6.dp else 3.dp, shape).clip(shape)
        .background(Brush.verticalGradient(colors)).border(if (today) 2.dp else 1.dp, Color(0xFFFFFAE9), shape)
        .clearAndSetSemantics { contentDescription = "День ${day + 1}, $reward монет. $status" }) {
        if (today || day == 6) Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height * .6f)
            repeat(18) { i ->
                val angle = i * Math.PI / 9
                val dx = kotlin.math.cos(angle).toFloat()
                val dy = kotlin.math.sin(angle).toFloat()
                val path = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + (dx - dy*.09f)*size.width, center.y + (dy + dx*.09f)*size.width)
                    lineTo(center.x + (dx + dy*.09f)*size.width, center.y + (dy - dx*.09f)*size.width)
                    close()
                }
                drawPath(path, Brush.radialGradient(listOf(Color.White, Color.Transparent), center, size.width*.71f))
            }
        }
        ReferenceText("День ${day + 1}", Modifier.fillMaxWidth().padding(top = (if(day == 6) 10 else 5).dp*scale),
            (if (day == 6) 25 else 21)*scale, maxLines = 1)
        val sprite = when(day) { 6 -> 5; 3, 5 -> 4; else -> 3 }
        DailyArt(sprite, Modifier.align(Alignment.BottomCenter).fillMaxHeight(if (day == 6) .78f else .72f)
            .aspectRatio(1f).offset(y = (-5).dp*scale))
        if (got) ReferenceCheck(Modifier.align(Alignment.BottomEnd).padding(6.dp*scale).size(30.dp*scale))
    }
}

@Composable
private fun ReferenceLayout.MissionRow(y: Int, task: TaskSpec, got: Boolean, busy: Boolean, click: () -> Unit) {
    val ready = task.progress >= task.target
    val count = task.progress.coerceIn(0, task.target)
    val label = when (task.id) {
        "levels" -> if (task.target == 1) "Пройди\nкроссворд дня" else "Пройди\n${task.target} новых уровня"
        "words" -> "Найди\n${task.target} новых слов"
        else -> "Найди\nдоп. слово"
    }
    val description = when {
        got -> "Награда получена"
        ready -> "Забрать ${task.reward} монет"
        else -> "Играть"
    }
    PlaySurface(frame(31,y,506,92), 26.dp*scale, ivory, enabled = !busy,
        description = "${task.title}. $count из ${task.target}. $description", onClick = if (got) null else click) {}
    when (task.id) {
        "words" -> DailyArt(6, frame(40,y-4,105,100))
        else -> {
            DailyArt(2, frame(90,y+41,49,49).rotate(155f))
            Image(painterResource(if (task.id == "levels") R.drawable.redesign_ic_trophy else R.drawable.item_magnifier),
                null, frame(41,y-3,93,94))
        }
    }
    label.lines().forEachIndexed { index, line ->
        ReferenceText(line, frame(154,y+3+index*24,280,26).clearAndSetSemantics {},
            23*scale, align = TextAlign.Left, maxLines = 1)
    }
    val pill = RoundedCornerShape(50)
    PlaySurface(frame(204,y+55,257,29), 16.dp*scale, ivory) {
        Box(Modifier.fillMaxSize().padding(horizontal = 5.dp*scale, vertical = 4.dp*scale).clip(pill)
            .background(Brush.verticalGradient(listOf(Color(0xFFBE925F),Color(0xFFF9E6C7))))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat()/task.target).clip(pill)
                .background(Brush.verticalGradient(if (ready) listOf(Color(0xFF65D527),Color(0xFF047313)) else Redesign.teal)))
            ReferenceText("$count/${task.target}", Modifier.fillMaxSize().clearAndSetSemantics {}, 20*scale,
                if (ready) Redesign.onGreen else PlayInk, maxLines = 1)
        }
    }
    when {
        got -> ReferenceCheck(frame(475,y+21,48,48))
        ready -> PlaySurface(frame(448,y+9,82,42), 22.dp*scale, sun) {
            ReferenceText("+${task.reward}", Modifier.fillMaxSize().clearAndSetSemantics {}, 23*scale, maxLines = 1)
        }
        else -> Icon(painterResource(R.drawable.game_ic_chevron_right), null, frame(491,y+27,30,34), tint = PlayInk)
    }
}
