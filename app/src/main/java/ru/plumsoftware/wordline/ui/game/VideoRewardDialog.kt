package ru.plumsoftware.wordline.ui.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.ads.AdsState
import ru.plumsoftware.wordline.game.Hint

@Composable
internal fun VideoRewardDialog(amount: Long, before: Long, after: Long, dismiss: () -> Unit) {
    VideoPanel("Спасибо за просмотр!", R.drawable.redesign_ic_coin, dismiss) { u ->
        RewardTiles(amount, u, Modifier.offset(y = u * 98).fillMaxWidth().height(u * 132))
        RewardBalance(before, after, u, Modifier.offset(y = u * 240).fillMaxWidth().height(u * 40))
        ContinueRewardButton(u, Modifier.align(Alignment.BottomCenter).offset(y = -u * 6), dismiss)
    }
}

@Composable
internal fun VideoHintRewardDialog(hint: Hint?, message: String, dismiss: () -> Unit) {
    val definition = hint == Hint.CLUE
    val badge = if (definition) R.drawable.item_open_book else R.drawable.item_video_clapper
    VideoPanel("Подсказка получена", badge, dismiss) { u ->
        if (definition) {
            Box(Modifier.align(Alignment.TopCenter).offset(y = u * 102)
                .size(u * 264, u * 126).verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center) {
                ReferenceText(message, Modifier.fillMaxWidth(), 19 * u.value, Color(0xFFFFF5DB))
            }
            ReferenceText("Прочитай внимательно. После закрытия текст исчезнет.",
                Modifier.align(Alignment.TopCenter).offset(y = u * 233).size(u * 266, u * 46),
                14 * u.value, Color(0xFFFFE888), maxLines = 2)
        } else {
            Column(Modifier.offset(y = u * 98).fillMaxWidth().height(u * 132),
                horizontalAlignment = Alignment.CenterHorizontally) {
                HintRewardTile(if (hint == Hint.LETTER) R.drawable.item_lightbulb else R.drawable.item_open_book, u)
                ReferenceText(message, Modifier.width(u * 270).height(u * 47),
                    21 * u.value, Color(0xFFFFE888), maxLines = 2)
            }
            ReferenceText("Спасибо за просмотр!", Modifier.offset(y = u * 234).fillMaxWidth().height(u * 30),
                18 * u.value, Color(0xFFFFFAE9), maxLines = 1)
        }
        ContinueRewardButton(u, Modifier.align(Alignment.BottomCenter).offset(y = -u * 6), dismiss)
    }
}

@Composable
private fun HintRewardTile(icon: Int, u: Dp) {
    val shape = RoundedCornerShape(u * 16)
    Box(Modifier.size(u * 85).rotate(-5f).shadow(u * 4, shape)
        .background(Color(0xFFAE6328), shape).padding(bottom = u * 5)
        .background(Color(0xFFFFF3DC), shape).border(u * 2, Color.White, shape)) {
        Image(painterResource(icon), null, Modifier.fillMaxSize().padding(u * 6))
    }
}

@Composable
internal fun VideoProgressDialog(ad: AdsState, reduceMotion: Boolean, loadingPresented: (Long) -> Unit) {
    val loading = ad.phase == "loading"
    val coins = ad.hint == null && ad.reward > 0
    val title = when {
        !loading -> "Сохраняем награду"
        coins || ad.hint != null -> "Загрузка видео"
        else -> "Загрузка рекламы"
    }
    val badge = if (coins) R.drawable.redesign_ic_coin else R.drawable.item_video_clapper
    VideoPanel(title, badge, dismiss = {}) { u ->
        // Only acknowledge the loading screen after two frames inside the dialog.
        LaunchedEffect(loading, ad.loadingId) {
            if (loading) {
                withFrameNanos { }
                withFrameNanos { }
                loadingPresented(ad.loadingId)
            }
        }
        val preview = Modifier.offset(y = u * 98).fillMaxWidth().height(u * 132)
        if (coins) {
            RewardTiles(ad.reward, u, preview, credited = false)
        } else {
            val (icon, label) = when (ad.hint) {
                Hint.LETTER -> R.drawable.item_lightbulb to "Открыть букву"
                Hint.WORD -> R.drawable.item_open_book to "Открыть слово"
                Hint.CLUE -> R.drawable.item_open_book to "Текст подсказки"
                null -> R.drawable.redesign_ic_play to "Игра продолжится после рекламы"
            }
            Column(preview, horizontalAlignment = Alignment.CenterHorizontally) {
                HintRewardTile(icon, u)
                ReferenceText(label, Modifier.width(u * 270).height(u * 47),
                    21 * u.value, Color(0xFFFFE888), maxLines = 2)
            }
        }
        ReferenceText(if (loading && coins) "За просмотр видео" else "Подождите…",
            Modifier.offset(y = u * 234).fillMaxWidth().height(u * 30),
            18 * u.value, Color(0xFFFFFAE9), maxLines = 1)
        VideoProgressDots(Modifier.align(Alignment.TopCenter).offset(y = u * 270)
            .size(u * 76, u * 28), reduceMotion || !LocalGameMotion.current)
    }
}

@Composable
private fun VideoProgressDots(modifier: Modifier, reduceMotion: Boolean) {
    val phase = if (reduceMotion) null else {
        val transition = rememberInfiniteTransition(label = "Video progress")
        transition.animateFloat(0f, 4f, infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "Video dots")
    }
    Canvas(modifier.progressSemantics()) {
        val step = size.width / 4
        repeat(3) { index ->
            val lift = phase?.let { (1f - kotlin.math.abs(it.value - index - 1f)).coerceAtLeast(0f) } ?: 0f
            drawCircle(Color(0xFFFFD037), size.height * (.17f + .04f * lift),
                Offset(step * (index + 1), size.height * (.62f - .32f * lift)))
        }
    }
}

@Composable
private fun VideoPanel(
    title: String, badge: Int, dismiss: () -> Unit, content: @Composable BoxScope.(Dp) -> Unit,
) {
    CenteredGameDialog(dismiss, scrim = Color(0xB8001C24)) {
        // The 360 × 600 mockup has a floating coin above the frame and a button below it.
        val u = minOf(maxWidth / 360, maxHeight / 380, 1.4.dp)
        CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
            Box(Modifier.align(Alignment.Center).size(u * 320, u * 360)
                .pointerInput(Unit) { detectTapGestures { } }) {
                val frame = RoundedCornerShape(u * 34)
                Box(Modifier.offset(u, u * 38).size(u * 318, u * 289)
                    .shadow(u * 10, frame)
                    .background(Brush.verticalGradient(listOf(Color(0xFF118272), Color(0xFF004B49))), frame)
                    .border(u * 4, Color(0xFFECBD5D), frame)
                    .padding(u * 9).border(u * 1.6f, Color(0x807CC2A0), RoundedCornerShape(u * 26)))
                Image(painterResource(badge), null,
                    Modifier.align(Alignment.TopCenter).size(u * 69))
                RewardSparkle(Modifier.offset(u * 102, u * 19).size(u * 18))
                RewardSparkle(Modifier.offset(u * 200, u * 12).size(u * 14))
                ReferenceText(title, Modifier.offset(y = u * 60)
                    .fillMaxWidth().height(u * 34).semantics { heading() },
                    22 * u.value, Color(0xFFFFFAE9), maxLines = 1)
                content(u)
            }
        }
    }
}

@Composable
private fun RewardSparkle(modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        drawPath(Path().apply {
            moveTo(r, 0f)
            lineTo(1.23f*r, .78f*r)
            lineTo(1.8f*r, r)
            lineTo(1.23f*r, 1.22f*r)
            lineTo(r, 2*r)
            lineTo(.77f*r, 1.22f*r)
            lineTo(.2f*r, r)
            lineTo(.77f*r, .78f*r)
            close()
        }, Color(0xFFFFD037))
    }
}

@Composable
private fun RewardTiles(amount: Long, u: Dp, modifier: Modifier, credited: Boolean = true) {
    val digits = "+$amount"
    val noun = when {
        amount % 100 in 11L..14L -> "монет"
        amount % 10 == 1L -> "монета"
        amount % 10 in 2L..4L -> "монеты"
        else -> "монет"
    }
    val tile = minOf(u, u * 266 / (78 * digits.length))
    val shape = RoundedCornerShape(tile * 16)
    Column(modifier.clearAndSetSemantics { contentDescription = if (credited) "Начислено $amount $noun" else "Награда за видео $amount $noun" },
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.height(u * 95), horizontalArrangement = Arrangement.spacedBy(tile * 6),
            verticalAlignment = Alignment.CenterVertically) {
            digits.forEachIndexed { index, symbol ->
                val angle = 5.45f * (2f * index / digits.lastIndex - 1f)
                Box(Modifier.size(tile * 72, tile * 85).rotate(angle)
                    .shadow(tile * 4, shape).background(Color(0xFFAE6328), shape)
                    .padding(bottom = tile * 5)
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFDF2), Color(0xFFFFE8C7))), shape)
                    .border(tile * 2, Color(0xFFFFFAE9), shape)) {
                    ReferenceText(symbol.toString(), Modifier.fillMaxSize(), 58 * tile.value,
                        Color(0xFF06372D), maxLines = 1)
                }
            }
        }
        ReferenceText(noun, Modifier.height(u * 37), 27 * u.value, Color(0xFFFFE888), maxLines = 1)
    }
}

@Composable
private fun RewardBalance(before: Long, after: Long, u: Dp, modifier: Modifier) {
    val width = if (maxOf(before, after) < 1000L) 218 else 284
    Row(modifier.clearAndSetSemantics { contentDescription = "Баланс до начисления $before, после $after" },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun BalanceValue(value: Long) {
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(u * 31))
            ReferenceText(value.toString(), Modifier.width(u * ((width - 100) / 2)).fillMaxHeight(),
                23 * u.value, Color(0xFFFFFAE9), maxLines = 1)
        }
        BalanceValue(before)
        Canvas(Modifier.size(u * 38, u * 24)) {
            val mint = Color(0xFF8DEAD1)
            val step = size.width / 38
            val end = center + Offset(10 * step, 0f)
            drawLine(mint, center - Offset(12 * step, 0f), end, 4 * step, StrokeCap.Round)
            for (sign in listOf(-1, 1)) {
                drawLine(mint, end, end + Offset(-7 * step, sign * 7 * step), 4 * step, StrokeCap.Round)
            }
        }
        BalanceValue(after)
    }
}

@Composable
private fun ContinueRewardButton(u: Dp, modifier: Modifier, dismiss: () -> Unit) {
    val pill = RoundedCornerShape(50)
    Box(modifier.width(u * 254).height(maxOf(48.dp, u * 58))
        .shadow(u * 5, pill).clip(pill).background(Color(0xFFBB6903))
        .clickable(role = Role.Button, onClick = dismiss)
        .padding(bottom = u * 4)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFF667), Color(0xFFFFBC00))), pill)
        .border(u * 2, Color(0xFFFFFCC4), pill)) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = u * 4).size(u * 224, u * 10)
            .background(Brush.verticalGradient(listOf(Color(0x60FFFFFF), Color.Transparent)), pill))
        ReferenceText("Понятно", Modifier.fillMaxSize(), 25 * u.value, Color(0xFF392604), maxLines = 1)
    }
}
