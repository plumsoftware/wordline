package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R

private enum class FreeDifficulty(val title: String, val letters: IntRange, val caption: String) {
    Easy("Лёгкая", 3..4, "3–4 буквы"),
    Medium("Средняя", 5..6, "5–6 букв"),
    Hard("Сложная", 7..7, "7 букв"),
}

private val FreeInk = Color(0xFF031C11)

@Composable
internal fun FreePlayScreen(state: AppState, play: (Int, Int) -> Unit, back: () -> Unit) {
    val hub = LocalHubNavigation.current
    val completed = state.snapshot?.completions?.keys.orEmpty()
    val available = remember(state.campaign, completed) {
        val sizes = state.campaign?.levels.orEmpty().filter { it.id in completed }.map { it.letters.size }.toSet()
        FreeDifficulty.entries.filter { option -> sizes.any { it in option.letters } }
    }
    var choice by rememberSaveable { mutableStateOf<FreeDifficulty?>(null) }
    val selected = choice?.takeIf { it in available }
        ?: FreeDifficulty.Medium.takeIf { it in available } ?: available.firstOrNull()
    val coins = state.snapshot?.profile?.coins ?: 0L
    val art = gameBitmap(R.drawable.settings_art_atlas)
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            SeaBackdrop(state.settings.highContrast, shop = false)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val u = minOf(maxWidth / 507, 1.15.dp, maxOf(0.65.dp, maxHeight / 920))
                val width = u * 507
                val height = maxOf(maxHeight, u * 920)
                val hero = (height - u * 620).coerceIn(u * 300, u * 404)
                val spare = (height - u * 1024).coerceAtLeast(0.dp)
                val cards = hero
                val start = cards + u * 451 + spare * .35f
                Box(Modifier.align(Alignment.TopCenter).width(width).fillMaxHeight()
                    .verticalScroll(rememberScrollState()).height(height)) {
                    FreeHeader(art, u, hero, coins, back) { hub.go("wallet") }
                    Column(Modifier.offset(y = cards).fillMaxWidth().selectableGroup(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(u * 7)) {
                        FreeDifficulty.entries.forEach { option ->
                            DifficultyCard(art, option, option == selected, option in available, u) {
                                choice = option
                            }
                        }
                    }
                    TimerCaption(u, Modifier.offset(y = start - u * 78).fillMaxWidth().height(u * 64))
                    FreeStartButton(u, Modifier.offset(y = start).fillMaxWidth().height(u * 114),
                        selected != null && !state.busy) {
                        selected?.letters?.let { play(it.first, it.last) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeHeader(
    art: ImageBitmap?, u: Dp, height: Dp, coins: Long, back: () -> Unit, shop: () -> Unit,
) {
    val title = "Свободная игра"
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    Box(Modifier.fillMaxWidth().height(height)) {
        Canvas(Modifier.matchParentSize().semantics { heading(); contentDescription = title }) {
            val sx = size.width / 507f
            val sy = (size.height - 180 * sx) / 224f
            scale(sx, sx, Offset.Zero) {
                // Keep the sea visible around the plaque, including behind the live controls.
                val plaque = Path().apply {
                    moveTo(51f, 136f)
                    quadraticTo(50f, 108f, 74f, 112f)
                    quadraticTo(88f, 72f, 148f, 72f)
                    lineTo(178f, 51f)
                    lineTo(174f, 47f)
                    quadraticTo(194f, 31f, 226f, 37f)
                    lineTo(219f, 17f)
                    quadraticTo(239f, 16f, 251f, 24f)
                    quadraticTo(274f, 11f, 291f, 25f)
                    lineTo(316f, 22f)
                    lineTo(307f, 37f)
                    quadraticTo(326f, 36f, 339f, 49f)
                    quadraticTo(357f, 57f, 363f, 74f)
                    quadraticTo(422f, 74f, 441f, 113f)
                    cubicTo(478f, 119f, 459f, 182f, 402f, 170f)
                    cubicTo(326f, 147f, 185f, 148f, 108f, 170f)
                    quadraticTo(57f, 179f, 51f, 136f)
                    close()
                }
                val opening = Path().apply {
                    addRoundRect(RoundRect(99f, 84f, 419f, 140f, CornerRadius(10f)))
                }
                drawPath(plaque, Brush.verticalGradient(listOf(Color(0xFFFFEED7), Color(0xFFF9E0C1)), 84f, 140f))
                if (art != null) {
                    clipPath(plaque) {
                        clipPath(opening, ClipOp.Difference) {
                            drawImage(art, srcOffset = IntOffset.Zero, srcSize = IntSize(507, 180),
                                dstSize = IntSize(507, 180))
                        }
                    }
                }
                val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = face
                    color = FreeInk.toArgb()
                    textSize = 46f
                    textScaleX = 318f / measureText(title)
                }
                val arc = android.graphics.Path().apply {
                    moveTo(100f, 136f)
                    quadTo(259f, 107f, 420f, 136f)
                }
                drawContext.canvas.nativeCanvas.drawTextOnPath(title, arc, 0f, 0f, ink)
            }
            if (art != null) {
                // Use the entire stone base at the edges without importing the first difficulty card.
                translate(top = 180 * sx) {
                    scale(sx, sy, Offset.Zero) {
                        val book = Path().apply {
                            moveTo(1f, 245f)
                            lineTo(19f, 211f)
                            quadraticTo(24f, 181f, 58f, 174f)
                            lineTo(29f, 166f)
                            lineTo(45f, 128f)
                            lineTo(16f, 128f)
                            quadraticTo(23f, 101f, 60f, 102f)
                            lineTo(40f, 70f)
                            lineTo(76f, 70f)
                            lineTo(68f, 51f)
                            lineTo(94f, 65f)
                            lineTo(92f, 42f)
                            lineTo(116f, 15f)
                            quadraticTo(190f, -7f, 235f, 21f)
                            quadraticTo(237f, 2f, 247f, 2f)
                            lineTo(295f, 2f)
                            lineTo(310f, 14f)
                            lineTo(400f, 19f)
                            lineTo(429f, 84f)
                            quadraticTo(443f, 58f, 461f, 103f)
                            quadraticTo(490f, 100f, 482f, 136f)
                            lineTo(496f, 174f)
                            lineTo(480f, 173f)
                            lineTo(498f, 234f)
                            lineTo(478f, 253f)
                            quadraticTo(467f, 224f, 441f, 224f)
                            lineTo(64f, 224f)
                            quadraticTo(33f, 224f, 26f, 260f)
                            lineTo(1f, 267f)
                            close()
                        }
                        clipPath(book) {
                            drawImage(art, srcOffset = IntOffset(0, 180), srcSize = IntSize(507, 268),
                                dstSize = IntSize(507, 268))
                        }
                    }
                }
            }
        }
        val touch = maxOf(48.dp, u * 70)
        RoundBackButton(Modifier.offset(u * 57 - touch / 2, u * 47 - touch / 2).size(touch), u * 66, back)
        Box(Modifier.offset(u * 362, u * 15).size(u * 134, u * 52)
            .semantics { contentDescription = "$coins монет. Магазин" }
            .headerPress(light = true, onClick = shop)) {
            val pill = RoundedCornerShape(50)
            ReferenceText(coinLabel(coins), Modifier.align(Alignment.CenterEnd).size(u * 126, u * 48)
                .shadow(u * 4, pill).background(Brush.verticalGradient(Redesign.green), pill)
                .border(u * 2, Color(0xFFFFF2D5), pill).padding(start = u * 47, end = u * 9),
                32 * u.value, Redesign.onGreen, maxLines = 1)
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(u * 52))
        }
    }
}

@Composable
private fun DifficultyCard(
    art: ImageBitmap?, option: FreeDifficulty, active: Boolean, enabled: Boolean, u: Dp, choose: () -> Unit,
) {
    val shape = RoundedCornerShape(u * 42)
    val source = remember { MutableInteractionSource() }
    val colors = if (active) listOf(Color(0xFFFFFBC9), Color(0xFFFFF28F), Color(0xFFFFE25D))
        else listOf(Color(0xFFFFF1DF), Color(0xFFF9E2C3))
    Box(Modifier.size(u * 460, u * 115).playPressScale(source, enabled)
        .shadow(if (active) u * 10 else u * 6, shape)
        .then(if (active) Modifier.drawBehind {
            val edge = size.height / 115
            for (i in 8 downTo 1) {
                val d = i * edge
                drawRoundRect(Color(0x44FFCE00), Offset(-d, -d),
                    Size(size.width + 2*d, size.height + 2*d), CornerRadius(42*edge + d))
            }
        } else Modifier)
        .clip(shape).background(if (active) Color(0xFFFFB300) else Color(0xFFBD874D))
        .selectable(selected = active, enabled = enabled, role = Role.RadioButton,
            interactionSource = source, indication = LocalIndication.current, onClick = choose)
        .padding(bottom = u * 4).background(Brush.verticalGradient(colors), shape)
        .border(u * 3, Brush.verticalGradient(listOf(Color.White,
            if (active) Color.White else Color(0xFFFFEED5))), shape)) {
        val n = option.ordinal + 1
        val diameter = u * (58 - (n - 1) * 7)
        Row(Modifier.offset(x = u * 11).width(u * 137).fillMaxHeight(),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(n) {
                if (art != null) {
                    GameDialogArt(art, 77, 432, 56, 56, Modifier.size(diameter).clip(StarShape))
                } else ReferenceText("★", Modifier.size(diameter), diameter.value, Color(0xFFFFB500))
            }
        }
        Column(Modifier.offset(x = u * 152).width(u * 218).fillMaxHeight(),
            verticalArrangement = Arrangement.Center) {
            ReferenceText(option.title, Modifier.height(u * 46), 42 * u.value, FreeInk, maxLines = 1)
            ReferenceText(option.caption, Modifier.padding(start = u * 4).height(u * 34),
                30 * u.value, FreeInk, maxLines = 1)
            if (!enabled) {
                ReferenceText("Сначала пройди такой уровень", Modifier.height(u * 22),
                    16 * u.value, FreeInk, maxLines = 1)
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = u * 19).size(u * 64),
            contentAlignment = Alignment.Center) {
            when {
                !enabled -> Image(painterResource(R.drawable.redesign_ic_lock), null, Modifier.size(u * 50))
                active && art != null -> GameDialogArt(art, 401, 551, 64, 64,
                    Modifier.size(u * 64).shadow(u * 4, CircleShape))
                active -> ReferenceCheck(Modifier.size(u * 60))
                art != null -> GameDialogArt(art, 403, 433, 54, 54,
                    Modifier.size(u * 54).shadow(u * 3, CircleShape))
                else -> Spacer(Modifier.size(u * 50).border(u * 3, Color(0xFFB88C58), CircleShape))
            }
        }
    }
}

private val StarShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    val d = size.width / 56f
    moveTo(23*d, 6*d)
    quadraticTo(28*d, 0f, 33*d, 6*d)
    lineTo(39*d, 16*d)
    lineTo(51*d, 18*d)
    quadraticTo(56*d, 22*d, 52*d, 28*d)
    lineTo(45*d, 35*d)
    lineTo(46*d, 47*d)
    quadraticTo(44*d, 55*d, 37*d, 51*d)
    lineTo(28*d, 47*d)
    lineTo(18*d, 52*d)
    quadraticTo(8*d, 54*d, 10*d, 44*d)
    lineTo(11*d, 35*d)
    lineTo(3*d, 27*d)
    quadraticTo(0f, 20*d, 6*d, 18*d)
    lineTo(17*d, 16*d)
    close()
}

@Composable
private fun TimerCaption(u: Dp, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        val line = Modifier.size(u * 54, u * 5).shadow(u * 3, CircleShape)
            .background(Color(0xFFFFF1DA), CircleShape)
        Spacer(line)
        Spacer(Modifier.width(u * 22))
        Canvas(Modifier.size(u * 56, u * 64)) {
            scale(size.width / 56, size.height / 64, Offset.Zero) {
                val cream = Color(0xFFFFF1DA)
                val centerPoint = Offset(28f, 35f)
                drawCircle(cream, 21f, centerPoint, style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                drawLine(cream, Offset(28f, 7f), Offset(28f, 13f), 6f)
                drawLine(cream, Offset(23f, 6f), Offset(33f, 6f), 6f, StrokeCap.Round)
                drawLine(cream, Offset(9f, 55f), Offset(48f, 15f), 6f, StrokeCap.Round)
                drawCircle(cream, 5f, centerPoint)
            }
        }
        Spacer(Modifier.width(u * 14))
        Box(Modifier.size(u * 192, u * 51)) {
            ReferenceText("Без таймера", Modifier.offset(y = u * 3).fillMaxSize().clearAndSetSemantics {}, 33 * u.value,
                Color(0xFF00303A), maxLines = 1)
            ReferenceText("Без таймера", Modifier.fillMaxSize(), 33 * u.value, Color(0xFFFFF3DC), maxLines = 1)
        }
        Spacer(Modifier.width(u * 16))
        Spacer(line)
    }
}

@Composable
private fun FreeStartButton(u: Dp, modifier: Modifier, enabled: Boolean, start: () -> Unit) {
    Box(modifier.alpha(if (enabled) 1f else .62f), contentAlignment = Alignment.Center) {
        Box(Modifier.size(u * 397, u * 114)
            .headerPress(enabled = enabled, onClick = start)
            .goldPlayArtwork(), contentAlignment = Alignment.Center) {
            ReferenceText("Начать игру", Modifier.width(u * 311), 56 * u.value, FreeInk, maxLines = 1)
        }
    }
}
