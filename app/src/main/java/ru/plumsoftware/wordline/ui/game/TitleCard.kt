package ru.plumsoftware.wordline.ui.game

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R

private val arch = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, .62f * h)
    cubicTo(0f, .18f * h, .22f * w, 0f, .5f * w, 0f)
    cubicTo(.78f * w, 0f, w, .18f * h, w, .62f * h)
    cubicTo(w, .86f * h, w - .16f * h, h, w - .41f * h, h)
    lineTo(.41f * h, h)
    cubicTo(.16f * h, h, 0f, .86f * h, 0f, .62f * h)
    close()
}

@Composable
internal fun TitleCard(
    title: String, modifier: Modifier = Modifier, fontSize: Float = 30f,
    progress: Pair<Int, Int>? = null,
) {
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    val hasBar = progress != null
    Box(modifier.semantics(mergeDescendants = true) {
        heading()
        contentDescription = title
        if (progress != null) stateDescription = "${progress.first} из ${progress.second}"
    }) {
        Box(Modifier.fillMaxSize().padding(bottom = if (hasBar) 16.dp else 0.dp)
            .shadow(6.dp, arch).clip(arch)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFFFE6BE), Color(0xFFD09350))))
            .padding(top = 2.dp, start = 1.dp, end = 1.dp, bottom = 3.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF6E6), Color(0xFFFAE3C5), Color(0xFFFFEFD7))), arch)
            .border(1.dp, Color(0xFFFFF8E8), arch)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val unit = minOf(w * .106f, h * .46f)
                val inset = unit * 1.55f
                val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = face
                    color = 0xff063526.toInt()
                    textSize = minOf(fontSize.sp.toPx(), h * .57f)
                    textSize *= minOf(1f, (w - inset * 2) / measureText(title).coerceAtLeast(1f))
                }
                val textWidth = ink.measureText(title)
                // Follow the lettering, so short titles keep the same gentle end angles.
                val rise = minOf(textWidth * .034f, h * .11f)
                val baseline = h * (if (hasBar) .44f else .54f) - (ink.ascent() + ink.descent()) / 2
                val edgeY = baseline + rise * .65f
                val curve = Path().apply {
                    moveTo((w - textWidth) / 2, edgeY)
                    quadTo(w / 2, edgeY - 2f * rise, (w + textWidth) / 2, edgeY)
                }
                val start = (PathMeasure(curve, false).length - textWidth) / 2
                val leaf = Path().apply {
                    moveTo(0f, 0f)
                    cubicTo(-.22f, -.18f, -.18f, -.45f, 0f, -.65f)
                    cubicTo(.21f, -.47f, .2f, -.15f, 0f, 0f)
                }
                val green = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(-.15f, 0f, .15f, 0f, intArrayOf(
                        0xff315510.toInt(), 0xff86b936.toInt(), 0xff285911.toInt()
                    ), null, Shader.TileMode.CLAMP)
                }
                val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xff425b13.toInt()
                    strokeWidth = .045f
                    strokeCap = Paint.Cap.ROUND
                }
                onDrawBehind {
                    val canvas = drawContext.canvas.nativeCanvas
                    fun sprig(x: Float, direction: Float) {
                        canvas.save()
                        canvas.translate(x, h * .78f)
                        canvas.scale(unit * direction, unit)
                        canvas.drawLine(0f, 0f, -.54f, -.52f, stem)
                        fun blade(x: Float, y: Float, angle: Float) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.rotate(angle)
                            canvas.drawPath(leaf, green)
                            canvas.drawLine(0f, 0f, 0f, -.45f, stem)
                            canvas.restore()
                        }
                        blade(-.44f, -.41f, -23f)
                        blade(-.33f, -.29f, -75f)
                        blade(-.17f, -.15f, -12f)
                        blade(-.06f, -.05f, -88f)
                        canvas.restore()
                    }
                    sprig(inset - unit * .09f, 1f)
                    sprig(w - inset + unit * .09f, -1f)
                    canvas.drawTextOnPath(title, curve, start, 0f, ink)
                }
            })
        if (progress != null) {
            TitleProgress(progress.first, progress.second,
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(.75f).height(35.dp).clearAndSetSemantics {})
        }
    }
}

@Composable
internal fun TitleProgress(value: Int, total: Int, modifier: Modifier) {
    val fraction = (value.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val pill = RoundedCornerShape(50)
    val label = "$value из $total"
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        PlaySurface(modifier, 20.dp) {
            Box(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 5.dp).clip(pill)
                .background(Brush.verticalGradient(listOf(Color(0xFFB88C58), Color(0xFFEAC9A2), Color(0xFFFFE9CF))))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(pill)
                    .background(Brush.verticalGradient(listOf(Color(0xFF60E0CF), Color(0xFF00A69D),
                        Color(0xFF008682), Color(0xFF005E57)))))
                ReferenceText(label, Modifier.fillMaxSize(), 18f, maxLines = 1)
                if (fraction > 0f) ReferenceText(label, Modifier.fillMaxSize().clearAndSetSemantics {}
                    .drawWithContent {
                        clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() }
                    }, 18f, Redesign.onGreen, maxLines = 1)
            }
        }
    }
}
