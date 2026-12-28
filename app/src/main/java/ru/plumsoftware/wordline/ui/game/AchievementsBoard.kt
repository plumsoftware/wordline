package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.AchievementSpec

// Source rectangles in the original 1536 × 1024 artwork. Only decorative regions are drawn.
private enum class AwardArt(val x: Int, val y: Int, val w: Int, val h: Int) {
    Cup(1032, 75, 504, 230),
    Star(1050, 403, 124, 122),
    Book(1061, 543, 99, 114),
    Bulb(1061, 673, 103, 120),
    Compass(1061, 807, 103, 119),
    Flowers(1032, 938, 504, 86)
}

private val featured = listOf("ACH01", "ACH04", "ACH07", "ACH12")

private val AchievementSpec.caption: String get() = when (id) {
    "ACH04" -> "Знаток слов"
    "ACH12" -> "Путешественник"
    else -> title
}

private val AchievementSpec.medal: AwardArt get() = when (id) {
    "ACH04", "ACH05", "ACH06", "ACH16", "ACH17", "ACH21" -> AwardArt.Book
    "ACH07", "ACH18", "ACH19" -> AwardArt.Bulb
    "ACH03", "ACH12", "ACH14", "ACH15", "ACH28", "ACH29" -> AwardArt.Compass
    else -> AwardArt.Star
}

@Composable
internal fun AchievementsBoard(
    all: List<AchievementSpec>, claims: Set<String>, busy: Boolean, highContrast: Boolean,
    back: () -> Unit, claim: (String) -> Unit,
) {
    val atlas = gameBitmap(R.drawable.achievement_art_atlas)
    val rows = remember(all, claims) {
        all.sortedWith(compareBy<AchievementSpec> {
            // Keep uncollected rewards within reach even for late milestones.
            if (it.progress >= it.target && "achievement:${it.id}" !in claims) 0 else 1
        }.thenBy { featured.indexOf(it.id).takeIf { rank -> rank >= 0 } ?: featured.size })
    }
    val got = rows.count { "achievement:${it.id}" in claims }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize()) {
            SeaBackdrop(highContrast, shop = false)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                // All positions use the 401 × 809 design. Keep the back button outside the scroll area.
                val u = maxWidth / 401
                val top = maxOf(u * 56, 48.dp)
                val footer = (maxHeight - top - u * 682).coerceIn(0.dp, u * 72)
                val available = (maxHeight - top - footer).coerceAtLeast(0.dp)
                val visibleRows = ((available - u * 262) / (u * 105)).toInt()
                val listHeight = if (visibleRows >= 4) u * (262 + visibleRows * 105) else available
                LazyColumn(Modifier.padding(top = top).fillMaxWidth().height(listHeight)) {
                    item(key = "cup") {
                        Box(Modifier.fillMaxWidth().height(u * 255)) {
                            if (!highContrast) {
                                AwardImage(atlas, AwardArt.Cup, Modifier.fillMaxWidth().height(u * 190))
                            } else {
                                GameArt(R.drawable.redesign_ic_trophy,
                                    Modifier.align(Alignment.TopCenter).size(u * 184))
                            }
                            AwardPaper(Modifier.align(Alignment.BottomCenter).offset(y = -u * 11)
                                .size(u * 352, u * 59), u * 30) {
                                AwardProgress(got, rows.size, true, u, Modifier.size(u * 310, u * 38))
                            }
                        }
                    }
                    items(rows, key = { it.id }) { item ->
                        AwardRow(item, atlas, "achievement:${item.id}" in claims, u,
                            first = item.id == rows.first().id, busy = busy,
                            details = { selected = item.id }, claim = { claim(item.id) })
                    }
                }
                if (!highContrast && footer > 0.dp) {
                    AwardImage(atlas, AwardArt.Flowers, Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth().height(minOf(footer, u * 68)))
                }
                RoundBackButton(Modifier.offset(u * 11, u * 4).size(maxOf(48.dp, u * 48)), u * 46, back)
                AwardPaper(Modifier.offset(u * 79, u * 4).size(u * 262, u * 50), u * 26) {
                    WorldTitle("Достижения", Modifier.fillMaxSize().padding(horizontal = u * 11), u * 30)
                }
            }
        }
        rows.firstOrNull { it.id == selected }?.let { item ->
            val claimed = "achievement:${item.id}" in claims
            RedesignDialog(item.caption, dismiss = { selected = null }) {
                ReferenceText(item.requirement, size = 18f)
                AwardProgress(item.progress, item.target, false, 1.dp, Modifier.fillMaxWidth().height(34.dp))
                if (!claimed && item.progress >= item.target) {
                    RedesignButton("Забрать +${item.reward}", enabled = !busy) {
                        claim(item.id)
                        selected = null
                    }
                } else {
                    ReferenceText(if (claimed) "Награда получена" else "Награда: ${item.reward} монет", size = 18f)
                }
            }
        }
    }
}

@Composable
private fun AwardImage(atlas: ImageBitmap?, art: AwardArt, modifier: Modifier) {
    if (atlas == null) return
    val sprite = remember(atlas, art) {
        BitmapPainter(atlas, IntOffset(art.x, art.y), IntSize(art.w, art.h))
    }
    Image(sprite, null, modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = when (art) {
                AwardArt.Cup, AwardArt.Flowers -> Brush.verticalGradient(
                    0f to Color.Transparent, .09f to Color.Black, 1f to Color.Black)
                else -> Brush.radialGradient(.82f to Color.Black, 1f to Color.Transparent,
                    radius = size.height * .57f)
            }
            drawRect(fade, blendMode = BlendMode.DstIn)
        }, contentScale = ContentScale.FillBounds)
}

@Composable
private fun AwardPaper(modifier: Modifier, radius: Dp, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(radius)
    Box(modifier.shadow(5.dp, shape).background(Color(0xFFD49D65), shape).padding(bottom = radius * .1f)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFF1DC), Color(0xFFFAE3C4), Color(0xFFFFEBD1))), shape)
        .border(radius * .068f, Color(0xFFFFF9EF), shape),
        contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun AwardRow(
    item: AchievementSpec, atlas: ImageBitmap?, claimed: Boolean, u: Dp, first: Boolean,
    busy: Boolean, details: () -> Unit, claim: () -> Unit,
) {
    val ready = !claimed && item.progress >= item.target
    val height = if (first) 107 else 100
    val art = item.medal
    Box(Modifier.fillMaxWidth().height(u * (height + 5))) {
        AwardPaper(Modifier.align(Alignment.TopCenter).size(u * 381, u * height)
            .clickable(role = Role.Button, onClickLabel = "Условия достижения", onClick = details), u * 27) {
            AwardImage(atlas, art, Modifier.align(Alignment.CenterStart)
                .offset(x = u * (if (art == AwardArt.Star) 5 else 13))
                .size(u * (if (art == AwardArt.Star) 99 else 83), u * (height - 7)))
            val w = if (ready) 181 else 214
            Column(Modifier.align(Alignment.CenterStart).offset(x = u * 106).width(u * w),
                verticalArrangement = Arrangement.spacedBy(u * 7)) {
                Box(Modifier.fillMaxWidth().padding(start = u * 5).height(u * 35),
                    contentAlignment = Alignment.CenterStart) {
                    BasicText(item.caption, maxLines = 1,
                        style = TextStyle(fontFamily = Redesign.homeFont, fontWeight = FontWeight.Black,
                            color = Color(0xFF041D16)),
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = (26 * u.value).coerceAtLeast(8f).sp))
                }
                AwardProgress(item.progress, item.target, false, u, Modifier.fillMaxWidth().height(u * 33))
            }
            val end = Modifier.align(Alignment.CenterEnd)
            when {
                ready -> PlaySurface(end.padding(end = u * 7).size(u * 78, maxOf(48.dp, u * 47)),
                    u * 24, Redesign.yellow, enabled = !busy, description = "Забрать ${item.reward} монет",
                    onClick = claim) {
                    ReferenceText("+${item.reward}", Modifier.fillMaxSize().padding(u * 5), 22 * u.value, maxLines = 1)
                }
                claimed -> ReferenceCheck(end.padding(end = u * 10).size(u * 44)
                    .semantics { contentDescription = "Награда получена" })
                else -> Canvas(end.padding(end = u * 19).size(u * 16, u * 26)) {
                    val chevron = Path().apply {
                        moveTo(size.width * .15f, size.height * .12f)
                        lineTo(size.width * .8f, size.height * .5f)
                        lineTo(size.width * .15f, size.height * .88f)
                    }
                    drawPath(chevron, Color(0xFF032D21), style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = size.width * .36f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

@Composable
private fun AwardProgress(value: Int, total: Int, summary: Boolean, u: Dp, modifier: Modifier) {
    val current = value.coerceIn(0, total)
    val fraction = current.toFloat() / total.coerceAtLeast(1)
    val label = if (summary) "$current из $total" else "$current/$total"
    val pill = RoundedCornerShape(50)
    val fill = if (fraction == 1f) listOf(Color(0xFF80D932), Color(0xFF139511), Color(0xFF005707))
        else listOf(Color(0xFF39DAC7), Color(0xFF009E91), Color(0xFF005B55))
    Box(modifier.shadow(u * 2, pill).background(Color(0xFFFFF8E7), pill).padding(u * 3)
        .clip(pill).background(Brush.verticalGradient(listOf(Color(0xFFB88C5D), Color(0xFFEAC9A5), Color(0xFFF9E5CC))))
        .clearAndSetSemantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        }) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Brush.verticalGradient(fill), pill)
            .border(u, Color(0x66004E39), pill))
        val light = summary || fraction >= .42f
        val fontSize = (if (summary) 26 else 22) * u.value
        if (light) {
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                .18f to Color.Transparent, .41f to Color(0x77002B1B),
                .59f to Color(0x77002B1B), .82f to Color.Transparent)))
            ReferenceText(label, Modifier.fillMaxSize().offset(y = u), fontSize, Color(0xAA002515), maxLines = 1)
        }
        ReferenceText(label, Modifier.fillMaxSize(), fontSize,
            if (light) Color.White else Color(0xFF04251B), maxLines = 1)
    }
}
