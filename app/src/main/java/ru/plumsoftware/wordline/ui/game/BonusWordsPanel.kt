package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*

private val BonusInk = Color(0xFF031F12)

internal data class BonusProgress(val count: Int, val goal: Int)

internal fun bonusProgress(found: Int, pool: Int): BonusProgress {
    if (found >= pool) return BonusProgress(pool, pool)
    val start = found / 5 * 5
    return BonusProgress(found - start, minOf(5, pool - start))
}

private val JarPanelShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val r = w * .12f
    moveTo(0f, r * 1.5f)
    cubicTo(0f, r * .23f, r * .28f, 0f, w / 2, 0f)
    cubicTo(w - r * .28f, 0f, w, r * .23f, w, r * 1.5f)
    lineTo(w, h - r)
    quadraticTo(w, h, w - r, h)
    lineTo(r, h)
    quadraticTo(0f, h, 0f, h - r)
    close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BonusWordsPanel(
    state: AppState, level: Level, session: Session, dismiss: () -> Unit,
    selectHint: ((Hint) -> Unit)? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = minOf(maxWidth, 506.dp)
        val u = width / 506
        val height = minOf(maxHeight * .96f, u * 670)
        ModalBottomSheet(
            onDismissRequest = dismiss, sheetMaxWidth = width,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent, scrimColor = Color.Black.copy(alpha = .55f),
            shape = RectangleShape, dragHandle = null,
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
            val art = ImageBitmap.imageResource(R.drawable.pause_art_atlas)
            CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
                Box(Modifier.fillMaxWidth().height(height)) {
                    Box(Modifier.padding(start = u * 13, end = u * 16, top = u * 29, bottom = u * 27)
                        .fillMaxSize().shadow(u * 7, JarPanelShape).background(Color(0xFFB88148), JarPanelShape)
                        .padding(bottom = u * 4).clip(JarPanelShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFFFFEED7), Color(0xFFF9DEBB))))
                        .gameGrain().border(u * 3, Brush.verticalGradient(listOf(Color.White,
                            Color(0xFFEDC595))), JarPanelShape)) {
                        Column(Modifier.fillMaxSize().padding(bottom = u * 23),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                JarHeader(art, u)
                                BonusContents(state, level, session, art, u, selectHint)
                            }
                            Spacer(Modifier.height(u * 10))
                            GameContinueButton(Modifier.size(u * 386, u * 90), u, dismiss, labelSize = 49)
                        }
                    }
                    val touch = maxOf(48.dp, u * 60)
                    Box(Modifier.align(Alignment.TopEnd).padding(end = u * 33).size(touch)
                        .semantics { contentDescription = "Закрыть" }.headerPress(onClick = dismiss),
                        contentAlignment = Alignment.TopEnd) {
                        GamePaper(Modifier.size(u * 59, u * 60), u * 30, u) {
                            GameDialogArt(art, 417, 327, 31, 32, Modifier.size(u * 31, u * 32))
                        }
                    }
                    BonusFlowers(art, u, Modifier.align(Alignment.BottomStart).padding(bottom = u * 25))
                    BonusFlowers(art, u, Modifier.align(Alignment.BottomEnd).padding(bottom = u * 25)
                        .graphicsLayer { scaleX = -1f })
                }
            }
        }
    }
}

@Composable
private fun JarHeader(art: ImageBitmap, u: Dp) {
    val title = "Дополнительные слова"
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    Box(Modifier.size(u * 477, u * 236)) {
        GameDialogArt(art, 549, 435, 44, 49, Modifier.offset(u * 20, u * 52).size(u * 44, u * 49))
        GameDialogArt(art, 942, 435, 46, 49, Modifier.offset(u * 413, u * 52).size(u * 46, u * 49))
        GameDialogArt(art, 611, 457, 317, 160, Modifier.offset(u * 82, u * 74).size(u * 317, u * 160))
        Canvas(Modifier.offset(u * 63, u * 26).size(u * 362, u * 53)
            .semantics { heading(); contentDescription = title }) {
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = face
                color = BonusInk.toArgb()
                textSize = size.height * .61f
                textScaleX = size.width * .99f / measureText(title)
            }
            val arc = android.graphics.Path().apply {
                moveTo(0f, size.height * .88f)
                quadTo(size.width / 2, size.height * .23f, size.width, size.height * .88f)
            }
            drawContext.canvas.nativeCanvas.drawTextOnPath(title, arc, 1f, 0f, ink)
        }
    }
}

@Composable
private fun BonusFlowers(art: ImageBitmap, u: Dp, modifier: Modifier) {
    val outline = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, .29f*h)
            lineTo(.26f*w, .39f*h)
            quadraticTo(.15f*w, .18f*h, .27f*w, 0f)
            quadraticTo(.5f*w, .1f*h, .49f*w, .29f*h)
            lineTo(.69f*w, .22f*h)
            lineTo(.64f*w, .47f*h)
            lineTo(.89f*w, .45f*h)
            lineTo(.72f*w, .64f*h)
            quadraticTo(w, .7f*h, w, h)
            lineTo(.48f*w, .92f*h)
            quadraticTo(.06f*w, h, .09f*w, .63f*h)
            close()
        }
    }
    GameDialogArt(art, 524, 901, 71, 98, modifier.padding(start = u * 8).size(u * 71, u * 98).clip(outline))
}

@Composable
private fun BonusContents(
    state: AppState, level: Level, session: Session, art: ImageBitmap, u: Dp,
    selectHint: ((Hint) -> Unit)?,
) {
    val pool = level.bonusPool.size
    val found = session.bonus.size
    val complete = pool > 0 && found >= pool
    val practice = session.replay || session.mode == Mode.TUTORIAL
    // A fifth word and the last word of the level can award two chests together.
    val (count, goal) = bonusProgress(found, pool)
    val remaining = goal - count
    val next = found + remaining
    val reward = state.economy.chest * (if (next == pool && pool % 5 == 0) 2 else 1)
    val words = remember(session.bonus) { session.bonus.sorted().chunked(3) }
    var selected by remember(session.id) { mutableStateOf<String?>(null) }

    if (goal > 0) BonusMeter(count, goal, u)
    Spacer(Modifier.height(u * 12))
    if (words.isEmpty()) {
        ReferenceText(if (pool == 0) "В этом уровне нет дополнительных слов"
            else "Находи слова, которых нет в кроссворде",
            Modifier.size(u * 410, u * 61), 23 * u.value, BonusInk, maxLines = 2)
    }
    words.forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(u * 8))
        Row(horizontalArrangement = Arrangement.spacedBy(u * 8)) {
            row.forEach { word ->
                val active = word == selected
                GamePaper(Modifier.size(u * 140, u * 61).semantics { this.selected = active }
                    .headerPress(light = true) { selected = if (active) null else word },
                    u * 30, u) {
                    val pill = RoundedCornerShape(50)
                    ReferenceText(word, Modifier.fillMaxSize().padding(u * 5)
                        .background(Brush.verticalGradient(listOf(Color(0xFF087445), Color(0xFF003B26))), pill)
                        .border(u * 2, if (active) Color(0xFFFFCF14) else Color(0xFF00532B), pill)
                        .padding(horizontal = u * 9), 32 * u.value, Color(0xFFFFF1D9), maxLines = 1)
                }
            }
        }
        selected?.takeIf { it in row }?.let { word ->
            val definition = state.campaign?.dictionary?.get(word)?.definition
            if (!definition.isNullOrBlank()) {
                ReferenceText(definition, Modifier.width(u * 408).padding(vertical = u * 10),
                    21 * u.value, BonusInk)
            }
        }
    }
    Spacer(Modifier.height(u * 10))
    val progress = when {
        pool == 0 -> ""
        complete -> "Все слова найдены!"
        remaining == 1 -> "Найди ещё 1 слово"
        remaining in 2..4 -> "Найди ещё $remaining слова"
        else -> "Найди ещё $remaining слов"
    }
    if (pool > 0) {
        Row(Modifier.size(u * 386, u * 44), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(u * 12)) {
            val line = Modifier.size(u * 50, u * 3).background(BonusInk, RoundedCornerShape(50))
            Spacer(line)
            ReferenceText(progress, Modifier.weight(1f), 30 * u.value, BonusInk, maxLines = 1)
            Spacer(line)
        }
        Spacer(Modifier.height(u * 8))
        if (practice) {
            ReferenceText("Тренировка без монет", Modifier.size(u * 390, u * 67), 26 * u.value, BonusInk)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(u * 17)) {
                GameDialogArt(art, 601, 805, 35, 61, Modifier.size(u * 35, u * 61))
                GamePaper(Modifier.size(u * 230, u * 67), u * 34, u) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(u * 12)) {
                        GameDialogArt(art, 693, 805, 62, 61, Modifier.size(u * 62, u * 61))
                        ReferenceText(if (complete) "+$reward" else reward.toString(),
                            Modifier.widthIn(max = u * 130), 47 * u.value, BonusInk, maxLines = 1)
                    }
                }
                GameDialogArt(art, 895, 805, 39, 61, Modifier.size(u * 39, u * 61))
            }
        }
    }
    Spacer(Modifier.height(u * 15))
    if (!practice && pool > 0) {
        ReferenceText(if (complete) "Награда зачислена" else "Монеты начисляются автоматически",
            Modifier.width(u * 403), 20 * u.value, BonusInk)
    }
    if (selectHint != null && session.mode != Mode.TUTORIAL) {
        Row(Modifier.padding(vertical = u * 14), horizontalArrangement = Arrangement.spacedBy(u * 10)) {
            for ((label, hint) in listOf("Слово" to Hint.WORD, "Значение" to Hint.CLUE)) {
                GamePaper(Modifier.width(u * 194).height(maxOf(48.dp, u * 60))
                    .headerPress(enabled = !state.busy) { selectHint(hint) }, u * 30, u) {
                    ReferenceText(label, size = 25 * u.value, color = BonusInk)
                }
            }
        }
    }
}

@Composable
private fun BonusMeter(count: Int, goal: Int, u: Dp) {
    val pill = RoundedCornerShape(50)
    GamePaper(Modifier.size(u * 367, u * 46).progressSemantics(count.toFloat() / goal), u * 23, u) {
        Box(Modifier.fillMaxSize().padding(horizontal = u * 8, vertical = u * 5)
            .clip(pill).background(Brush.verticalGradient(listOf(Color(0xFFC9925E),
                Color(0xFFF3D1AA), Color(0xFFEAC39B))))) {
            if (count > 0) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat() / goal)
                    .background(Brush.verticalGradient(listOf(Color(0xFF3BEB86), Color(0xFF00A954),
                        Color(0xFF006535))), pill).border(u * 1.5f, Color(0xFF007044), pill))
            }
        }
        ReferenceText("$count из $goal", Modifier.fillMaxSize(), 28 * u.value,
            if (count * 2 >= goal) Color.White else BonusInk, maxLines = 1)
    }
}
