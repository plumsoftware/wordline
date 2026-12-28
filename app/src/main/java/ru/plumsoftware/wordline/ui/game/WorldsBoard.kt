package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R

@Composable
internal fun SeaBackdrop(highContrast: Boolean, shop: Boolean) {
    if (highContrast) {
        Box(Modifier.fillMaxSize().background(Color.White))
        return
    }
    val sea = gameBitmap(R.drawable.home_cozy_bay_sea)
    Canvas(Modifier.fillMaxSize().background(Color(0xFF008B96))) {
        if (sea == null) return@Canvas
        // Keep the horizon near the first card and the flowers behind the tabs.
        val horizon = minOf(size.width * (if (shop) .22f else .26f) + 24.dp.toPx(), size.height * .25f).toInt()
        val shore = (sea.height * .208f).toInt()
        val width = size.width.toInt()
        drawImage(sea, srcSize = IntSize(sea.width, shore), dstSize = IntSize(width, horizon))
        drawImage(sea, srcOffset = IntOffset(0, shore), srcSize = IntSize(sea.width, sea.height - shore),
            dstOffset = IntOffset(0, horizon), dstSize = IntSize(width, size.height.toInt() - horizon))
    }
}

@Composable
internal fun WorldsList(coins: Long, content: LazyListScope.(Dp) -> Unit) {
    val hub = LocalHubNavigation.current
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))) {
            // Measurements in the 374-wide reference, including the space for the lighthouse.
            val unit = maxWidth / 374f
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(
                horizontal = unit * 11, vertical = unit * 5),
                verticalArrangement = Arrangement.spacedBy(unit * 9)) {
                item(key = "header") {
                    Box(Modifier.fillMaxWidth().height(unit * 85)) {
                        RoundBackButton(Modifier.offset(x = unit * 2).size(maxOf(48.dp, unit * 48)),
                            unit * 43) { hub.go("home") }
                        PlaySurface(Modifier.offset(unit * 68, unit * 2).size(unit * 173, unit * 46), unit * 24) {
                            WorldTitle("Миры", Modifier.fillMaxSize().padding(horizontal = unit * 9), unit * 31)
                        }
                        Box(Modifier.align(Alignment.TopEnd).size(unit * 96, maxOf(48.dp, unit * 48))
                            .semantics(mergeDescendants = true) { contentDescription = "$coins монет. Магазин" }
                            .headerPress(light = true) { hub.go("wallet") }, contentAlignment = Alignment.CenterEnd) {
                            PlaySurface(Modifier.size(unit * 90, unit * 34), unit * 18, Redesign.green) {
                                ReferenceText(coinLabel(coins), Modifier.fillMaxSize().padding(start = unit * 31, end = unit * 5),
                                    (unit * 23).value, Redesign.onGreen, maxLines = 1)
                            }
                            Image(painterResource(R.drawable.redesign_ic_coin), null,
                                Modifier.align(Alignment.CenterStart).size(unit * 44))
                        }
                    }
                }
                content(unit)
            }
        }
    }
}

@Composable
internal fun WorldCard(
    art: WorldArt, unit: Dp, won: Int, total: Int, requiredLevel: Int?,
    replay: Boolean, enabled: Boolean, onPlay: () -> Unit, onSelect: (() -> Unit)?,
) {
    val open = requiredLevel == null
    val height = unit * (if (open) 170 else 141)
    val radius = unit * 33
    val shape = RoundedCornerShape(radius)
    Column(Modifier.fillMaxWidth().shadow(4.dp, shape, clip = false)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFF6E5), Color(0xFFF9E3C5), Color(0xFFFFEBCD))), shape)
        .border(unit * 2, Color(0xFFFFFCF1), shape)) {
        Box(Modifier.fillMaxWidth().height(height)) {
            WorldPicture(art, open, unit, Modifier.fillMaxSize().padding(unit * 6))
            WorldTitle(art.title.replaceFirst(" ", "\n"),
                Modifier.align(Alignment.TopEnd).padding(end = unit * 8, top = unit * 7)
                    .size(unit * 137, unit * (if (open) 62 else 54)), unit * 26)
            if (requiredLevel != null) {
                PlaySurface(Modifier.align(Alignment.BottomEnd).offset(-unit * 9, -unit * 20)
                    .size(unit * 143, unit * 47), unit * 21) {
                    Row(Modifier.fillMaxSize().padding(horizontal = unit * 8),
                        verticalAlignment = Alignment.CenterVertically) {
                        GoldLock(Modifier.size(unit * 25, unit * 30))
                        ReferenceText("Откроется\nна уровне $requiredLevel",
                            Modifier.weight(1f).fillMaxHeight().padding(start = unit * 5),
                            (unit * 16).value, Color(0xFF071F17), align = TextAlign.Start, maxLines = 2)
                    }
                }
            } else {
                TitleProgress(won, total, Modifier.align(Alignment.TopEnd).offset(-unit * 13, unit * 77)
                    .size(unit * 113, unit * 30))
                GoldPlayButton(if (replay) "Повторить" else "Продолжить", null,
                    Modifier.align(Alignment.BottomEnd).offset(y = -unit * 10)
                        .size(unit * 168, maxOf(48.dp, unit * 48)), enabled, onPlay)
            }
        }
        if (onSelect != null) {
            androidx.compose.material3.TextButton(onClick = onSelect, enabled = enabled,
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                ReferenceText("Выбрать оформление", size = 16f)
            }
        }
    }
}

@Composable
private fun WorldPicture(art: WorldArt, open: Boolean, unit: Dp, modifier: Modifier) {
    val bay = art.hero == R.drawable.redesign_hero_cozy_bay
    val landscape = gameBitmap(if (bay) R.drawable.home_cozy_bay_sea else art.background)
    val island = if (art.hero != art.background) gameBitmap(art.hero) else null
    Box(modifier) {
        Box(Modifier.fillMaxHeight().width(unit * 207)
            .clip(RoundedCornerShape(topStart = unit * 28, bottomStart = unit * 28))
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(.83f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn)
            }) {
            if (landscape != null) Image(landscape, null, Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, alignment = if (bay) Alignment.TopCenter else Alignment.Center)
            if (island != null && !open) {
                Image(island, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        if (island != null && open) {
            // Let the first lighthouse extend into the gap below the header.
            val rise = if (bay) 42 else 8
            Box(Modifier.width(unit * 218).fillMaxHeight().wrapContentHeight(Alignment.Bottom, unbounded = true)) {
                Image(island, null, Modifier.fillMaxWidth().height(unit * (158 + rise))
                    .drawWithContent {
                        clipRect(bottom = size.height * .966f) {
                            this@drawWithContent.drawContent()
                        }
                    }, contentScale = ContentScale.FillBounds)
            }
        }
        if (!open) {
            Box(Modifier.align(Alignment.CenterStart).offset(unit * 89, unit * 5).size(unit * 50)
                .background(Color(0x880E1717), CircleShape).semantics { contentDescription = "Мир закрыт" },
                contentAlignment = Alignment.Center) {
                GoldLock(Modifier.size(unit * 33, unit * 39))
            }
        }
    }
}

@Composable
private fun GoldLock(modifier: Modifier) {
    Image(painterResource(R.drawable.world_gold_lock), null, modifier)
}

@Composable
internal fun WorldTitle(title: String, modifier: Modifier, fontSize: Dp) {
    val multiline = '\n' in title
    Box(modifier.semantics { heading() }) {
        ReferenceText(title, Modifier.fillMaxSize().padding(horizontal = fontSize * .58f),
            fontSize.value, Color(0xFF03251B), maxLines = if (multiline) 2 else 1)
        repeat(2) { side ->
            val right = side == 1
            Canvas(Modifier.align(if (right) Alignment.CenterEnd else Alignment.CenterStart)
                .offset(y = fontSize * if (multiline) .37f else .05f)
                .size(fontSize * .81f).graphicsLayer { scaleX = if (right) -1f else 1f }) {
                val w = size.width
                val end = Offset(w * .92f, w * .94f)
                drawLine(Color(0xFF385510), Offset(w * .39f, w * .32f), end, w * .08f, StrokeCap.Round)
                fun leaf(base: Offset, angle: Float) {
                    rotate(angle, base) {
                        val path = Path().apply {
                            moveTo(base.x, base.y)
                            relativeCubicTo(-.26f*w, -.16f*w, -.2f*w, -.55f*w, 0f, -.67f*w)
                            relativeCubicTo(.2f*w, .14f*w, .22f*w, .48f*w, 0f, .67f*w)
                        }
                        drawPath(path, Brush.horizontalGradient(listOf(Color(0xFF264D09),
                            Color(0xFF9AC420), Color(0xFF386607)), base.x - w*.16f, base.x + w*.16f))
                        drawLine(Color(0xFF426A0B), base, base.copy(y = base.y - w*.48f), w*.035f)
                    }
                }
                leaf(Offset(w*.63f, w*.67f), -20f)
                leaf(Offset(w*.76f, w*.84f), -69f)
            }
        }
    }
}
