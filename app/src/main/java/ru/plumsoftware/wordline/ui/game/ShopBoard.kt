package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.Economy
import ru.plumsoftware.wordline.game.Hint
import ru.plumsoftware.wordline.game.Mode
import ru.plumsoftware.wordline.game.Session

enum class ShopHint(val title: String, val description: String, val icon: Int, val kind: Hint) {
    Letter("Буква", "Открыть одну букву", R.drawable.redesign_ic_hint_letter, Hint.LETTER),
    Word("Слово", "Открыть слово целиком", R.drawable.item_open_book, Hint.WORD);

    fun available(session: Session?) = this != Word || session?.mode != Mode.TUTORIAL

    fun price(economy: Economy, session: Session?): Long = when {
        session?.replay == true -> 0L
        this == Word -> economy.word
        session?.mode == Mode.TUTORIAL && !session.tutorialLetterUsed -> 0L
        else -> economy.letter
    }
}

@Composable
internal fun ShopBoard(
    state: AppState, back: (() -> Unit)?, received: Boolean, unavailable: String?,
    watch: () -> Unit, allowVideo: (() -> Unit)?,
    gameSession: Session?, canPlay: Boolean, chooseHint: (ShopHint) -> Unit,
) {
    val atlas = gameBitmap(R.drawable.shop_rewards)
    val insets = if (back == null) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        else WindowInsets.safeDrawing
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(insets)) {
            // Scale the composition together on short displays, then allow scrolling.
            val u = minOf(maxWidth / 374, (maxHeight / 644).coerceAtLeast(maxWidth / 405))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = u * 5),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(u * 9)) {
                ShopHeader(u, state.snapshot?.profile?.coins ?: 0L, back)
                ShopPanel(u) {
                    Box(Modifier.fillMaxWidth().height(u * 158)) {
                        ShopCoins(atlas, Modifier.align(Alignment.BottomStart).size(u * 176, u * 119))
                        Row(Modifier.align(Alignment.TopEnd).offset(-u * 20, u * 4).size(u * 255, u * 53),
                            verticalAlignment = Alignment.CenterVertically) {
                            Flashes(Modifier.size(u * 28, u * 34))
                            ReferenceText("Бесплатные\nмонеты", Modifier.weight(1f).fillMaxHeight(),
                                (u * 27).value, maxLines = 2)
                            Flashes(Modifier.size(u * 28, u * 34).graphicsLayer { scaleX = -1f })
                        }
                        PlaySurface(Modifier.align(Alignment.TopEnd).offset(-u * 16, u * 60)
                            .size(u * 152, u * 44), u * 22) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(u * 44))
                                ReferenceText(state.economy.rewarded.toString(), Modifier.widthIn(max = u * 92),
                                    (u * 34).value, maxLines = 1)
                            }
                        }
                        ShopButton(if (received) "Награда получена" else "Смотреть", u,
                            Modifier.align(Alignment.BottomEnd).offset(-u * 11, -u * 6),
                            video = !received, enabled = !received && !state.busy && unavailable == null,
                            onClick = watch)
                    }
                    if (unavailable != null && !received) {
                        ReferenceText(unavailable, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), 16f)
                    }
                    if (allowVideo != null) {
                        RedesignButton("Разрешить загрузку видео", Modifier.fillMaxWidth().padding(10.dp),
                            cream = true, enabled = !state.busy, onClick = allowVideo)
                    }
                }
                ShopHint.entries.forEach { hint ->
                    if (!hint.available(gameSession)) return@forEach
                    val price = hint.price(state.economy, gameSession)
                    ShopPanel(u) {
                        Row(Modifier.fillMaxWidth().height(u * 139).padding(horizontal = u * 10),
                            verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(hint.icon), null, Modifier.weight(.42f).height(u * 117))
                            Column(Modifier.weight(.58f), horizontalAlignment = Alignment.CenterHorizontally) {
                                ReferenceText(hint.title, Modifier.fillMaxWidth().height(u * 35),
                                    (u * 29).value, maxLines = 1)
                                ReferenceText(hint.description, Modifier.fillMaxWidth().height(u * 23),
                                    (u * 16).value, maxLines = 1)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (price > 0) Image(painterResource(R.drawable.redesign_ic_coin),
                                        null, Modifier.size(u * 29))
                                    ReferenceText(if (price == 0L) "Бесплатно" else price.toString(),
                                        size = (u * 20).value, maxLines = 1)
                                }
                                ShopButton(if (price == 0L) "Применить" else "Купить", u, Modifier,
                                    enabled = canPlay && !state.busy, onClick = { chooseHint(hint) })
                            }
                        }
                    }
                }
                if (!canPlay) PlaySurface(Modifier.width(u * 347), u * 20) {
                    ReferenceText("Кампания пройдена. При повторе уровней подсказки бесплатны.",
                        Modifier.padding(12.dp), size = 16f)
                }
            }
        }
    }
}

@Composable
private fun ShopHeader(u: Dp, coins: Long, back: (() -> Unit)?) {
    Box(Modifier.width(u * 374).height(u * 65)) {
        if (back != null) RoundBackButton(Modifier.offset(x = u * 6).size(maxOf(48.dp, u * 48)), u * 42, back)
        PlaySurface(Modifier.align(Alignment.TopCenter).size(u * 212, u * 47).semantics { heading() }, u * 25) {
            Row(Modifier.fillMaxSize().padding(horizontal = u * 10), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.redesign_ic_shop), null, Modifier.size(u * 53, u * 44))
                ReferenceText("Магазин", Modifier.weight(1f).fillMaxHeight(), (u * 32).value, maxLines = 1)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).offset(-u * 4, u * 5).size(u * 70, u * 34)
            .clearAndSetSemantics { contentDescription = "$coins монет" }, contentAlignment = Alignment.CenterEnd) {
            PlaySurface(Modifier.size(u * 65, u * 28), u * 16, Redesign.green) {
                ReferenceText(coinLabel(coins), Modifier.fillMaxSize().padding(start = u * 22, end = u * 3),
                    (u * 18).value, Redesign.onGreen, maxLines = 1)
            }
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.align(Alignment.CenterStart).size(u * 34))
        }
    }
}

@Composable
private fun ShopPanel(u: Dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(u * 29)
    Column(Modifier.width(u * 347).shadow(5.dp, shape).clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFF5E3), Color(0xFFF9E2C3), Color(0xFFFFEBD1))))
        .border(u * 2, Color(0xFFFFFBEC), shape), content = content)
}

@Composable
private fun ShopCoins(atlas: ImageBitmap?, modifier: Modifier) {
    if (atlas == null) return
    val sprite = remember(atlas) {
        val w = atlas.width / 2
        val h = atlas.height / 2
        BitmapPainter(atlas, IntOffset.Zero, IntSize(w, h))
    }
    Image(sprite, null, modifier, contentScale = ContentScale.FillBounds)
}

@Composable
private fun ShopButton(
    label: String, u: Dp, modifier: Modifier, video: Boolean = false, enabled: Boolean, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val height = if (video) u * 39 else u * 46
    Box(modifier.size(u * (if (video) 156 else 148), maxOf(48.dp, height))
        .alpha(if (enabled) 1f else .62f)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth().height(height).shadow(4.dp, shape)
            .background(Color(0xFFBB7000), shape).padding(bottom = u * 3)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF995), Color(0xFFFFE900),
                Color(0xFFFFD000), Color(0xFFFFBB00))), shape)
            .border(u * 1.5f, Brush.verticalGradient(listOf(Color.White, Color(0xFFE59B00))), shape)
            .padding(horizontal = u * 13), verticalAlignment = Alignment.CenterVertically) {
            if (video) Image(painterResource(R.drawable.redesign_ic_play), null, Modifier.size(u * 30))
            ReferenceText(label, Modifier.weight(1f).fillMaxHeight(), (u * (if (video) 21 else 26)).value,
                Color(0xFF071800), maxLines = 1)
        }
    }
}
