package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import kotlin.random.Random

@Composable
internal fun GameplayBackdrop(world: Int, highContrast: Boolean) {
    if (highContrast) {
        Box(Modifier.fillMaxSize().background(Color.White))
        return
    }
    val image = gameBitmap(Redesign.world(world).background)
    Canvas(Modifier.fillMaxSize().background(Color(0xFF52B9DC))) {
        if (image == null) return@Canvas
        // Keep the landscape landmarks below the board and the edge foliage in view.
        val w = size.width.toInt()
        val h = size.height.toInt()
        // Only stretch the strip behind the crossword; preserve the scale of the top branches.
        val horizon = when (world) {
            0 -> 306 // Lighthouse
            1 -> 426 // Garden roof
            2 -> 306 // Mountain ridge
            else -> 512
        }
        val cap = image.height * 114 / 1024
        val src = image.height * horizon / 1024
        val top = h * 114 / 1024
        val dst = h / 2
        fun band(from: Int, to: Int, start: Int, end: Int) {
            drawImage(image, srcOffset = IntOffset(0, from), srcSize = IntSize(image.width, to - from),
                dstOffset = IntOffset(0, start), dstSize = IntSize(w, end - start))
        }
        band(0, cap, 0, top)
        band(cap, src, top, dst)
        band(src, image.height, dst, h)
    }
}

// Cache the fine grain as a single path so dragging never regenerates the texture.
internal fun Modifier.gameGrain() = drawWithCache {
    val random = Random(23)
    val unit = size.width / 400f
    val strokes = Path()
    repeat(2200) {
        val x = random.nextFloat() * size.width
        val y = random.nextFloat() * size.height
        val dx = (random.nextFloat() - .5f) * 17 * unit
        val dy = (random.nextFloat() - .5f) * 17 * unit
        strokes.moveTo(x, y)
        strokes.quadraticTo(x + dx, y, x + dx, y + dy)
    }
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = unit * .85f)
    onDrawBehind {
        drawPath(strokes, Color(0x0F663B10), style = stroke)
        translate(top = unit) { drawPath(strokes, Color(0x23FFFFFF), style = stroke) }
    }
}

@Composable
internal fun GamePaper(
    modifier: Modifier, radius: Dp, u: Dp, textured: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val tones = if (textured) listOf(Color(0xFFFFEBD2), Color(0xFFF9E0C1))
        else listOf(Color(0xFFFFF1DC), Color(0xFFFBE4C6), Color(0xFFF8D9B3))
    Box(modifier.shadow(u * 5, shape).background(Color(0xFFB88148), shape)
        .padding(bottom = u * 4).clip(shape).background(Brush.verticalGradient(tones))
        .then(if (textured) Modifier.gameGrain() else Modifier)
        .border(u * 2, Brush.verticalGradient(listOf(Color.White, Color(0x55FFE2BA))), shape),
        contentAlignment = Alignment.Center, content = content)
}

@Composable
internal fun ReferenceLayout.GameplayHeader(
    title: String, coins: Long, u: Dp, solved: Int, total: Int, pause: () -> Unit, wallet: () -> Unit,
) {
    GamePaper(frame(22, 10, 93, 74).headerPress(onClick = pause), u * 25, u) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.height(u * 30), horizontalArrangement = Arrangement.spacedBy(u * 8)) {
                repeat(2) { Box(Modifier.width(u * 9).fillMaxHeight().background(PlayInk, RoundedCornerShape(u * 3))) }
            }
            ReferenceText("Пауза", Modifier.height(u * 25), 18 * u.value, maxLines = 1)
        }
    }
    GamePaper(frame(151, 11, 212, 52), u * 25, u) {
        ReferenceText(title, Modifier.fillMaxSize().padding(horizontal = u * 10).semantics { heading() },
            30 * u.value, maxLines = 1)
    }
    GamePaper(frame(384, 17, 112, 50).semantics { contentDescription = "$coins монет. Магазин" }
        .headerPress(onClick = wallet), u * 25, u) {
        Row(Modifier.fillMaxSize().padding(start = u * 5, end = u * 10),
            verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(u * 43))
            ReferenceText(coinLabel(coins), Modifier.weight(1f).fillMaxHeight(), 28 * u.value, maxLines = 1)
        }
    }
    val fraction = (solved.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val pill = RoundedCornerShape(50)
    GamePaper(frame(125, 76, 265, 37), u * 20, u) {
        Box(Modifier.fillMaxSize().padding(horizontal = u * 8, vertical = u * 6).clip(pill)
            .background(Brush.verticalGradient(listOf(Color(0xFFBD945F), Color(0xFFF8DCBA), Color(0xFFDBB993))))
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction)
                .background(Brush.verticalGradient(listOf(Color(0xFF3FC456), Color(0xFF00833D), Color(0xFF00592D))), pill))
        }
        ReferenceText("$solved/$total", Modifier.fillMaxSize(), 22 * u.value,
            if (fraction >= .5f) Color.White else PlayInk, maxLines = 1)
    }
}
