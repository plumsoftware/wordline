package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.plumsoftware.wordline.R
import kotlin.math.sin

private fun Float.segment(start: Float, end: Float) = ((this - start) / (end - start)).coerceIn(0f, 1f)

@Composable
internal fun GiftReveal(receipt: RewardOpening, dismiss: () -> Unit) {
    val art = gameBitmap(R.drawable.reward_ribbon_gift)
    val motion = LocalGameMotion.current
    val time = remember(receipt.id) { Animatable(if (motion) 0f else 1f) }
    var ready by remember(receipt.id) { mutableStateOf(!motion) }
    LaunchedEffect(art, motion) {
        if (!motion) time.snapTo(1f)
        else if (art != null) time.animateTo(1f, tween(1250, easing = LinearEasing))
        else {
            kotlinx.coroutines.delay(1800)
            time.snapTo(1f)
        }
        ready = true
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false
    )) {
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
        CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
            BoxWithConstraints(Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x88001822), Color(0xD0002020), Color(0x99001014))))
                .windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
                val unit = minOf(maxWidth / 284f, maxHeight / 409f, 1.85.dp)
                val stage = ReferenceLayout(unit * 284f, unit * 389f, 389f, 284f)
                if (ready) Box(Modifier.fillMaxSize().clearAndSetSemantics {}
                    .clickable(interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = dismiss))
                Box(Modifier.offset(y = unit * 9f).size(stage.width, stage.height)) {
                    with(stage) {
                        if (art != null) RibbonGift(art, frame(7, 5, 270, 270), time.asState())
                        else if (ready) TitleCard("Награда получена!", frame(12, 144, 260, 74))
                        RewardAmount(receipt.amount, frame(18, 268, 248, 56).graphicsLayer {
                            val t = time.value.segment(.56f, .82f)
                            alpha = t
                            scaleX = .65f + .35f*t + .14f*sin(t * 3.141593f)
                            scaleY = scaleX
                            translationY = size.height * .3f * (1f - t)
                        }, scale)
                        val shape = RoundedCornerShape(50)
                        val buttonHeight = maxOf(48.dp, unit * 55f)
                        Box(Modifier.align(Alignment.TopCenter).offset(y = unit * 353f - buttonHeight / 2f)
                            .width(unit * 204f).height(buttonHeight)
                            .graphicsLayer {
                                val t = time.value.segment(.76f, 1f)
                                alpha = t
                                translationY = (1f - t) * size.height * .38f
                            }.clip(shape).clickable(enabled = ready, role = Role.Button, onClick = dismiss),
                            contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth().height(unit * 55f).shadow(5.dp, shape)
                                .background(Brush.verticalGradient(
                                    0f to Color(0xFFFFF68E), .18f to Color(0xFFFFE30C),
                                    .65f to Color(0xFFFFBE00), .89f to Color(0xFFFA9200),
                                    .97f to Color(0xFFB66000), 1f to Color(0xFFFFB900)
                                ), shape).border(unit * 1.5f, Color(0xFFFFDD74), shape)
                                .padding(unit * 4f).border(unit * 1.5f,
                                    Brush.verticalGradient(listOf(Color.White, Color.Transparent, Color(0xFFFFCD44))), shape)) {
                                ReferenceText("Отлично!", Modifier.fillMaxSize(), 27*scale, Color(0xFF002D20), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardAmount(amount: Long, modifier: Modifier, scale: Float) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Image(androidx.compose.ui.res.painterResource(R.drawable.redesign_ic_coin), null,
            Modifier.size(56.dp * scale).scale(1.09f))
        ReferenceText("+$amount", Modifier.widthIn(max = 180.dp * scale).fillMaxHeight()
            .semantics { liveRegion = LiveRegionMode.Polite }, 49*scale, Color(0xFFFFF4D6), maxLines = 1)
    }
}

/** Layer masks use the illustration's 1254-unit coordinate space. */
@Composable
private fun RibbonGift(image: ImageBitmap, modifier: Modifier, time: State<Float>) {
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    val coin = ImageBitmap.imageResource(R.drawable.redesign_ic_coin).asAndroidBitmap()
    Box(modifier.semantics { heading(); contentDescription = "Награда получена!" }
        .drawWithCache {
            val artwork = image.asAndroidBitmap()
            val bounds = RectF(0f, 0f, 1254f, 1254f)
            val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val lid = Path().apply {
                moveTo(309f, 606f)
                lineTo(318f, 501f)
                lineTo(388f, 482f)
                cubicTo(359f, 393f, 479f, 267f, 564f, 337f)
                lineTo(612f, 377f)
                lineTo(652f, 365f)
                cubicTo(747f, 265f, 887f, 373f, 866f, 480f)
                lineTo(933f, 503f)
                lineTo(942f, 611f)
                lineTo(897f, 625f)
                lineTo(902f, 702f)
                lineTo(842f, 673f)
                lineTo(800f, 705f)
                lineTo(772f, 652f)
                lineTo(615f, 679f)
                lineTo(484f, 649f)
                lineTo(457f, 724f)
                lineTo(410f, 687f)
                lineTo(343f, 719f)
                lineTo(350f, 622f)
                close()
            }
            val base = Path().apply {
                moveTo(301f, 815f)
                lineTo(622f, 916f)
                lineTo(948f, 819f)
                lineTo(914f, 1130f)
                lineTo(630f, 1223f)
                lineTo(331f, 1135f)
                close()
            }
            val ribbon = Path().apply {
                moveTo(0f,0f)
                lineTo(1254f,0f)
                lineTo(1254f,495f)
                lineTo(961f,477f)
                lineTo(851f,399f)
                lineTo(822f,336f)
                quadTo(620f,279f,423f,336f)
                lineTo(387f,411f)
                lineTo(293f,475f)
                lineTo(0f,496f)
                close()
            }
            val font = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = face
                color = 0xfffff1cf.toInt()
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = 3f
                strokeJoin = Paint.Join.ROUND
                setShadowLayer(10f, 0f, 8f, 0x99001412.toInt())
            }
            fun arc(y: Float) = Path().apply {
                moveTo(152f, y + 78f)
                quadTo(626f, y - 78f, 1100f, y + 78f)
            }
            val upper = arc(150f)
            val lower = arc(264f)
            val token = RectF(-85f,-85f,85f,85f)
            val glow = Brush.radialGradient(listOf(Color.White, Color(0x99FFCF33), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(size.width*.5f, size.height*.64f), radius = size.width*.44f)
            onDrawBehind {
                val t = time.value
                val enter = FastOutSlowInEasing.transform(t.segment(0f,.26f))
                val lift = FastOutSlowInEasing.transform(t.segment(.21f,.57f))
                val burst = t.segment(.32f,.74f)
                val flash = sin(burst * Math.PI).toFloat().coerceAtLeast(0f)
                val canvas = drawContext.canvas.nativeCanvas
                canvas.save()
                canvas.scale(size.width / 1254f, size.height / 1254f)
                val zoom = .74f + .26f*enter
                canvas.scale(zoom, zoom, 627f, 645f)
                fun drawArt(alpha: Float) {
                    brush.alpha = (alpha * 255).toInt().coerceIn(0, 255)
                    canvas.drawBitmap(artwork, null, bounds, brush)
                }
                if (lift == 1f) {
                    drawArt(1f)
                } else {
                    canvas.save()
                    canvas.clipOutPath(lid)
                    canvas.clipOutPath(base)
                    canvas.clipOutPath(ribbon)
                    drawArt(lift)
                    canvas.restore()
                    canvas.save()
                    canvas.clipPath(ribbon)
                    drawArt(enter)
                    canvas.restore()
                    canvas.save()
                    canvas.clipPath(base)
                    drawArt(enter)
                    canvas.restore()
                    canvas.save()
                    canvas.translate(0f, (1f - lift)*243f)
                    canvas.rotate(-6f * sin(lift*3.141593f), 627f, 570f)
                    canvas.clipPath(lid)
                    drawArt(enter)
                    canvas.restore()
                }
                font.alpha = (255 * enter).toInt()
                font.textSize = 116f
                canvas.drawTextOnPath("Награда", upper, 0f, 0f, font)
                font.textSize = 112f
                canvas.drawTextOnPath("получена!", lower, 0f, 0f, font)
                canvas.restore()
                if (flash > 0f) drawRect(glow, alpha = flash * .7f)
                if (t > .32f && t < .96f) {
                    canvas.save()
                    canvas.scale(size.width / 1254f, size.height / 1254f)
                    repeat(6) { i ->
                        val flight = (t - i*.025f).segment(.32f,.83f)
                        if (flight > 0f && flight < 1f) {
                            val side = if (i % 2 == 0) -1 else 1
                            val x = 627f + side * (550f - i*29f) * flight
                            val y = 832f - (1670f - i*125f) * flight + 1660f * flight * flight
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.rotate(side * 260f * flight)
                            canvas.scale(.24f + .76f * kotlin.math.abs(sin(flight * 8f)), 1f)
                            brush.alpha = (255 * sin(flight * Math.PI)).toInt()
                            canvas.drawBitmap(coin, null, token, brush)
                            canvas.restore()
                        }
                    }
                    canvas.restore()
                }
            }
        })
}
