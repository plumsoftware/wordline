package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R

@Composable
internal fun HomeDailyButton(
    modifier: Modifier, rewardReady: Boolean, enabled: Boolean, onClick: () -> Unit,
) {
    val label = "Задания дня"
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    val calendar = gameBitmap(R.drawable.redesign_ic_daily_tasks)?.asAndroidBitmap()
    val shape = RoundedCornerShape(43)
    val paper = Brush.verticalGradient(
        0f to Color(0xFFFFFFFA), .08f to Color(0xFFFFF3E2),
        .6f to Color(0xFFFAE6CB), .91f to Color(0xFFF9E5CB),
        .94f to Color(0xFFFFF6E8), .97f to Color(0xFFEAC897), 1f to Color(0xFFC69561)
    )
    Box(modifier.shadow(5.dp, shape).clip(shape).background(paper)
        .border(1.dp, Color(0xFFFFF7E5), shape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics {
            text = AnnotatedString(label)
            if (rewardReady) stateDescription = "Есть награда"
        }
        .drawWithCache {
            // Artwork positions on the approved 539 × 114 panel. Keep the badge circular.
            val x = size.width / 539f
            val y = size.height / 114f
            val unit = minOf(x, y)
            val calendarFrame = RectF(85f * x - 64f * unit, 52f * y - 61f * unit,
                85f * x + 64f * unit, 52f * y + 61f * unit)
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = face
                textSize = 100f
                color = 0xff032919.toInt()
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = 2f
            }
            val bounds = Rect().also { ink.getTextBounds(label, 0, label.length, it) }
            val arrow = Path().apply {
                moveTo(-6.5f, -13f)
                lineTo(6.5f, 0f)
                lineTo(-6.5f, 13f)
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val badge = Paint(Paint.ANTI_ALIAS_FLAG)
            onDrawBehind {
                if (unit <= 0f) return@onDrawBehind
                val canvas = drawContext.canvas.nativeCanvas
                if (calendar != null) canvas.drawBitmap(calendar, null, calendarFrame, bitmapPaint)
                canvas.save()
                canvas.translate(306f * x, 53f * y)
                canvas.scale(minOf(256f * x, 285f * unit) / bounds.width(), 33f * unit / bounds.height())
                canvas.drawText(label, -bounds.exactCenterX(), -bounds.exactCenterY(), ink)
                canvas.restore()
                canvas.save()
                canvas.translate(499f * x, 54f * y)
                canvas.scale(unit, unit)
                stroke.color = 0xfffffff2.toInt()
                stroke.strokeWidth = 10f
                canvas.drawPath(arrow, stroke)
                stroke.color = ink.color
                stroke.strokeWidth = 6.5f
                canvas.drawPath(arrow, stroke)
                canvas.restore()
                if (rewardReady) {
                    canvas.save()
                    canvas.translate(461f * x, 27f * y)
                    canvas.scale(unit, unit)
                    badge.color = 0xfffffff4.toInt()
                    canvas.drawCircle(0f, 0f, 14f, badge)
                    badge.color = 0xffae1805.toInt()
                    canvas.drawCircle(0f, 0f, 12f, badge)
                    badge.color = 0xffff2911.toInt()
                    canvas.drawCircle(0f, -1.5f, 10.6f, badge)
                    badge.color = 0xffff9381.toInt()
                    canvas.drawOval(-6f, -9f, 4f, -6.5f, badge)
                    canvas.restore()
                }
            }
        })
}
