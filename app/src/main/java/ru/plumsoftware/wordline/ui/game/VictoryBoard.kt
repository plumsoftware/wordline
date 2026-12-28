package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.Mode
import ru.plumsoftware.wordline.game.Session

@Composable
internal fun VictoryBoard(
    session: Session, extra: Long?, unavailable: String?, enabled: Boolean,
    next: () -> Unit, home: () -> Unit, video: () -> Unit,
) {
    val art = gameBitmap(R.drawable.victory_art_atlas)
    val rewarded = !session.replay && session.mode != Mode.TUTORIAL && session.mode != Mode.FREE
    val total = session.reward + (extra ?: 0L)
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize().background(Color(0xFF008697)), contentAlignment = Alignment.TopCenter) {
            VictorySea(art)
            BoxWithConstraints(Modifier.widthIn(max = 600.dp).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val w = minOf(maxWidth, maxHeight * .66f).coerceAtLeast(minOf(300.dp, maxWidth))
                val h = maxOf(maxHeight, w * 1.65f)
                val u = minOf(w / 507, h / 1024)
                val layout = ReferenceLayout(w, h, 1024f, 507f)
                Box(Modifier.align(Alignment.TopCenter).width(w).fillMaxHeight()
                    .verticalScroll(rememberScrollState()).height(h)) {
                    with(layout) {
                        VictoryIsland(art, frame(0, 0, 507, 611))
                        if (rewarded) {
                            VictoryPayout(art, total, u)
                            val reason = if (session.reward == 0L) "Нет монет для удвоения" else unavailable
                            DoubleRewardButton(extra, session.reward, reason, enabled, video, u)
                        } else {
                            Box(frame(110, 612, 287, 82), contentAlignment = Alignment.Center) {
                                StarRating(session.stars)
                            }
                            GamePaper(frame(31, 698, 439, 85), u * 41, u) {
                                val label = when (session.mode) {
                                    Mode.TUTORIAL -> "Обучение завершено"
                                    Mode.FREE -> "Тренировка без наград"
                                    else -> "Повтор без награды"
                                }
                                ReferenceText(label, Modifier.fillMaxSize().padding(horizontal = u * 20),
                                    31 * u.value, maxLines = 1)
                            }
                        }
                        VictoryRays(15, 806, 435, 76)
                        val gold = RoundedCornerShape(50)
                        Box(frame(56, 795, 389, 99).headerPress(enabled = enabled, onClick = next)
                            .shadow(u * 6, gold).background(Color(0xFFBE7300), gold).padding(bottom = u * 5)
                            .background(Brush.verticalGradient(0f to Color(0xFFFFFDC7), .1f to Color(0xFFFFED36),
                                .3f to Color(0xFFFFDD00), .92f to Color(0xFFFFC900), 1f to Color(0xFFFFB200)), gold)
                            .border(u * 3, Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD200))), gold)) {
                            val daily = session.mode == Mode.DAILY
                            ReferenceText(if (daily) "К заданиям дня" else "Дальше",
                                Modifier.fillMaxSize().padding(horizontal = u * 25),
                                (if (daily) 44 else 64) * u.value, Color(0xFF08200C), maxLines = 1)
                        }
                        GamePaper(frame(34, 907, 434, 87).headerPress(onClick = home), u * 34, u) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(u * 17)) {
                                HomeGlyph(Modifier.size(u * 50))
                                ReferenceText("На главную", Modifier.width(u * 219), 39 * u.value,
                                    Color(0xFF061F10), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VictorySea(art: ImageBitmap?) {
    if (art == null) return
    // Mirror an unobstructed strip of water under the live controls.
    val water = remember(art) {
        val slice = android.graphics.Bitmap.createBitmap(art.asAndroidBitmap(), 0, 611, 82, 83)
        ShaderBrush(ImageShader(slice.asImageBitmap(), TileMode.Mirror, TileMode.Mirror))
    }
    Canvas(Modifier.fillMaxSize()) {
        val factor = size.width / 507f
        scale(factor, factor, Offset.Zero) { drawRect(water, size = Size(507f, size.height / factor)) }
    }
}

@Composable
private fun VictoryIsland(art: ImageBitmap?, modifier: Modifier) {
    val resources = LocalContext.current.resources
    val typeface = remember(resources) { resources.getFont(R.font.nunito_black) }
    val title = "Уровень пройден!"
    val hero = modifier.clearAndSetSemantics { heading(); contentDescription = title }
    if (art == null) {
        Box(hero, contentAlignment = Alignment.Center) { TitleCard(title, Modifier.fillMaxWidth(.8f).height(78.dp)) }
        return
    }
    // Draw only the scenery and ornamental frame. The heading is typeset separately.
    Canvas(hero) {
        scale(size.width / 507f, size.height / 611f, Offset.Zero) {
            val opening = Path().apply {
                addRoundRect(RoundRect(108f, 95f, 405f, 222f, CornerRadius(14f)))
            }
            drawPath(opening, Brush.verticalGradient(listOf(Color(0xFFFFEDD6), Color(0xFFFAE3C6)), 95f, 222f))
            clipPath(opening, ClipOp.Difference) {
                drawImage(art, srcOffset = IntOffset.Zero, srcSize = IntSize(507, 611),
                    dstOffset = IntOffset.Zero, dstSize = IntSize(507, 611))
            }
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                color = 0xff03260e.toInt()
                textSize = 64f
            }
            fun line(value: String, width: Float, y: Float) {
                ink.textScaleX = 1f
                ink.textScaleX = width / ink.measureText(value)
                val curve = android.graphics.Path().apply {
                    moveTo(255f - width / 2, y)
                    quadTo(255f, y - 10f, 255f + width / 2, y)
                }
                drawContext.canvas.nativeCanvas.drawTextOnPath(value, curve, 0f, 0f, ink)
            }
            line("Уровень", 240f, 148f)
            line("пройден!", 290f, 210f)
        }
    }
}

@Composable
private fun ReferenceLayout.VictoryPayout(art: ImageBitmap?, total: Long, u: Dp) {
    VictoryRays(88, 622, 293, 63)
    GamePaper(frame(137, 612, 227, 82), u * 41, u) {
        Row(Modifier.fillMaxSize().padding(horizontal = u * 22),
            verticalAlignment = Alignment.CenterVertically) {
            if (art != null) {
                val coin = remember(art) { BitmapPainter(art, IntOffset(168, 620), IntSize(65, 65)) }
                Image(coin, null, Modifier.size(u * 65).clip(RoundedCornerShape(50)), contentScale = ContentScale.Fit)
            }
            ReferenceText("+$total", Modifier.weight(1f).fillMaxHeight(), 51 * u.value,
                Color(0xFF062C19), maxLines = 1)
        }
    }
}

@Composable
private fun ReferenceLayout.VictoryRays(left: Int, top: Int, span: Int, height: Int) {
    Flashes(frame(left, top, 36, height))
    Flashes(frame(left + span, top, 36, height).graphicsLayer { scaleX = -1f })
}

@Composable
private fun ReferenceLayout.DoubleRewardButton(
    extra: Long?, amount: Long, reason: String?, enabled: Boolean, video: () -> Unit, u: Dp,
) {
    val available = extra == null && reason == null
    val label = when {
        extra == amount -> "Награда удвоена"
        extra != null -> "Бонус получен"
        else -> "Удвоить за видео"
    }
    val action = when {
        available -> Modifier.headerPress(enabled = enabled, onClick = video)
        extra != null -> Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
        else -> Modifier.semantics(mergeDescendants = true) { disabled() }
    }
    GamePaper(frame(31, 698, 439, 85).then(action), u * 41, u) {
        Row(Modifier.fillMaxSize().padding(horizontal = u * 22), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(if (extra == null) R.drawable.redesign_ic_play else R.drawable.redesign_ic_check),
                null, Modifier.size(u * 57).alpha(if (reason == null) 1f else .45f))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                ReferenceText(label, Modifier.fillMaxWidth().height(u * (if (reason == null) 59 else 39)),
                    (if (reason == null) 37 else 29) * u.value, maxLines = 1)
                if (reason != null) ReferenceText(reason, Modifier.fillMaxWidth().height(u * 29),
                    19 * u.value, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HomeGlyph(modifier: Modifier) {
    Canvas(modifier) {
        scale(size.width / 50f, size.height / 50f, Offset.Zero) {
            val house = Path().apply {
                moveTo(2f, 22f)
                lineTo(22f, 3f)
                quadraticTo(25f, 0f, 28f, 3f)
                lineTo(48f, 22f)
                quadraticTo(52f, 28f, 43f, 28f)
                lineTo(43f, 45f)
                quadraticTo(43f, 49f, 39f, 49f)
                lineTo(31f, 49f)
                lineTo(31f, 31f)
                lineTo(19f, 31f)
                lineTo(19f, 49f)
                lineTo(11f, 49f)
                quadraticTo(7f, 49f, 7f, 45f)
                lineTo(7f, 28f)
                quadraticTo(-2f, 28f, 2f, 22f)
                close()
            }
            drawPath(house, Brush.verticalGradient(listOf(Color(0xFF032619), Color(0xFF06552D)), 0f, 50f))
        }
    }
}
