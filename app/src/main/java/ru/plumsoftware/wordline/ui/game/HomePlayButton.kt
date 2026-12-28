package ru.plumsoftware.wordline.ui.game

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import ru.plumsoftware.wordline.R

@Composable
internal fun HomePlayButton(level: Int, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    GoldPlayButton("Играть", "Уровень $level", modifier, enabled, onClick)
}

@Composable
internal fun GoldPlayButton(
    title: String, subtitle: String?, modifier: Modifier, enabled: Boolean, onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(modifier.playPressScale(source, enabled)
        .clickable(interactionSource = source, indication = null, enabled = enabled,
        role = Role.Button, onClick = onClick)
        .semantics { text = AnnotatedString(if (subtitle == null) title else "$title. $subtitle") }
        .goldPlayArtwork(title, subtitle))
}

@Composable
internal fun Modifier.goldPlayArtwork(title: String? = null, subtitle: String? = null): Modifier {
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    return this.drawWithCache {
            // Reference coordinates relative to the 394 x 140 gold body, excluding the sea.
            val unit = minOf(size.width / 490f, size.height / 140f)
            // A background-only button measures the body; its rays extend beyond the tap target.
            val horizontal = if (title == null) size.width / 394f else unit
            val vertical = if (title == null) size.height / 140f else unit
            fun gradient(top: Float, bottom: Float, colors: IntArray, stops: FloatArray? = null) =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, top, 0f, bottom, colors, stops, Shader.TileMode.CLAMP)
                }
            val rim = gradient(0f, 140f, intArrayOf(0xfffffff1.toInt(), 0xfffff783.toInt(),
                0xffffd01b.toInt(), 0xffe79a00.toInt(), 0xffffce20.toInt()),
                floatArrayOf(0f, .12f, .5f, .96f, 1f))
            val gold = gradient(2f, 137f, intArrayOf(0xfffff595.toInt(), 0xffffec46.toInt(),
                0xffffe309.toInt(), 0xffffd800.toInt(), 0xffffce00.toInt(), 0xffeca000.toInt()),
                floatArrayOf(0f, .07f, .19f, .62f, .94f, 1f))
            val shine = gradient(5f, 52f, intArrayOf(0xfffffff0.toInt(), 0x00fffbb0)).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.6f
            }
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xff00232a.toInt() }
            val ray = Path().apply {
                moveTo(-18f, 0f)
                cubicTo(-18f, -10f, -5f, -9f, 13f, -4f)
                cubicTo(20f, -2f, 20f, 4f, 13f, 5f)
                cubicTo(-4f, 8f, -18f, 9f, -18f, 0f)
            }
            val rayGold = gradient(-8f, 7f, intArrayOf(0xfffffec0.toInt(), 0xffffe900.toInt(),
                0xffffce00.toInt(), 0xffe69200.toInt()))
            val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xeeffffef.toInt() }
            val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = face
                textSize = 100f
                color = 0xff002707.toInt()
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = 2.4f
                strokeJoin = Paint.Join.ROUND
            }
            val titleBounds = title?.let { Rect().apply { ink.getTextBounds(it, 0, it.length, this) } }
            val subBounds = subtitle?.let { Rect().apply { ink.getTextBounds(it, 0, it.length, this) } }
            onDrawBehind {
                if (unit <= 0f) return@onDrawBehind
                val canvas = drawContext.canvas.nativeCanvas
                canvas.save()
                canvas.translate(size.width / 2f, size.height / 2f)
                canvas.scale(horizontal, vertical)
                canvas.translate(-197f, -70f)
                for (i in 8 downTo 1) {
                    val d = i.toFloat()
                    shadow.alpha = 5 + (8 - i) * 3
                    canvas.drawRoundRect(-d, 6f - d, 394f + d, 146f + d, 70f + d, 70f + d, shadow)
                }
                canvas.drawRoundRect(0f, 0f, 394f, 140f, 70f, 70f, rim)
                canvas.drawRoundRect(2f, 2f, 392f, 138f, 68f, 68f, gold)
                canvas.drawRoundRect(8f, 9f, 386f, 132f, 62f, 62f, shine)
                fun drawRay(x: Float, y: Float, angle: Float) {
                    canvas.save()
                    canvas.translate(x, y)
                    canvas.rotate(angle)
                    canvas.drawPath(ray, rayGold)
                    canvas.drawOval(-13f, -5f, 11f, -2.6f, glint)
                    canvas.restore()
                }
                repeat(2) { side ->
                    canvas.save()
                    if (side == 1) {
                        canvas.translate(394f, 0f)
                        canvas.scale(-1f, 1f)
                    }
                    drawRay(-17f, 33f, 42f)
                    drawRay(-29f, 64f, 5f)
                    drawRay(-22f, 97f, -34f)
                    canvas.restore()
                }
                fun line(value: String, bounds: Rect, center: Float, top: Float, height: Float, maxWidth: Float) {
                    val sy = height / bounds.height()
                    val sx = minOf(sy * 1.08f, maxWidth / bounds.width())
                    canvas.save()
                    canvas.translate(center, top)
                    canvas.scale(sx, sy)
                    canvas.drawText(value, -bounds.exactCenterX(), -bounds.top.toFloat(), ink)
                    canvas.restore()
                }
                if (title == null || titleBounds == null) {
                    canvas.restore()
                    return@onDrawBehind
                }
                if (subtitle != null && subBounds != null) {
                    line(title, titleBounds, 203f, 26f, 64f, 249f)
                    line(subtitle, subBounds, 200f, 93f, 30f, 232f)
                } else {
                    line(title, titleBounds, 197f, 40f, 59f, 310f)
                }
                canvas.restore()
            }
        }
}
