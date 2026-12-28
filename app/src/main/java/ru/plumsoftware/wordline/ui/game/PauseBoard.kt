package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.data.Setting
import ru.plumsoftware.wordline.game.Mode
import ru.plumsoftware.wordline.game.Session

private val PauseInk = Color(0xFF032111)

@Composable
internal fun PauseBoard(
    state: AppState, session: Session, dismiss: () -> Unit, home: () -> Unit,
    restart: () -> Unit, change: (Setting, Boolean) -> Unit,
) {
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                window.setDimAmount(.55f)
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Spacer(Modifier.matchParentSize().clearAndSetSemantics {}
                    .clickable(interactionSource = null, indication = null, onClick = dismiss))
                val u = minOf(maxWidth / 510, 1.dp)
                val height = u * 590
                val top = minOf(maxHeight * (295f / 1024), (maxHeight - height) / 2 + u * 78)
                    .coerceIn(0.dp, (maxHeight - height).coerceAtLeast(0.dp))
                val atlas = ImageBitmap.imageResource(R.drawable.pause_art_atlas)
                // Coordinates refer to the first 510 px of the three-panel design.
                val layout = ReferenceLayout(u * 510, u * 1024, 1024f, 510f)
                Box(Modifier.align(Alignment.TopCenter).padding(top = top).width(u * 510)
                    .verticalScroll(rememberScrollState()).height(height)) {
                    with(layout) {
                        GamePaper(frame(48, 38, 419, 552).pointerShield(), u * 56, u, textured = true) {}
                        GamePaper(frame(127, 24, 269, 102).pointerShield(), u * 51, u, textured = true) {
                            ReferenceText("Пауза", Modifier.offset(y = u * 12).size(u * 166, u * 72)
                                .semantics { heading() }, 59 * u.value, PauseInk, maxLines = 1)
                        }
                        GameDialogArt(atlas, 195, 295, 135, 57, frame(195, 0, 135, 57).clip(LemonOutline))
                        GamePaper(frame(402, 19, 60, 62).semantics { contentDescription = "Закрыть" }
                            .headerPress(onClick = dismiss), u * 30, u) {
                            GameDialogArt(atlas, 417, 327, 31, 32, Modifier.size(u * 31, u * 32))
                        }
                        GameDialogArt(atlas, 108, 419, 40, 50, frame(108, 124, 40, 50))
                        GameDialogArt(atlas, 374, 419, 40, 50, frame(374, 124, 40, 50))
                        val level = if (session.mode == Mode.FREE) "Свободная игра" else "Уровень ${session.levelId}"
                        ReferenceText(level, frame(150, 128, 222, 42), 30 * u.value, PauseInk, maxLines = 1)
                        PauseSetting(atlas, u, true, state.settings.effects, !state.busy) {
                            change(Setting.EFFECTS, it)
                        }
                        PauseSetting(atlas, u, false, state.settings.vibration, !state.busy) {
                            change(Setting.VIBRATION, it)
                        }
                        GameDialogArt(atlas, 60, 633, 32, 58, frame(60, 338, 32, 58))
                        GameDialogArt(atlas, 423, 633, 30, 58, frame(423, 338, 30, 58))
                        GameContinueButton(frame(93, 327, 326, 82), u, dismiss)
                        GamePaper(frame(78, 419, 357, 68).headerPress(enabled = !state.busy, onClick = restart),
                            u * 34, u) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GameDialogArt(atlas, 124, 726, 45, 44, Modifier.size(u * 45, u * 44))
                                Spacer(Modifier.width(u * 18))
                                ReferenceText("Начать заново", Modifier.width(u * 211), 32 * u.value, PauseInk, maxLines = 1)
                            }
                        }
                        GamePaper(frame(76, 497, 361, 70).headerPress(enabled = !state.busy, onClick = home),
                            u * 35, u) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GameDialogArt(atlas, 130, 803, 47, 45, Modifier.size(u * 47, u * 45))
                                Spacer(Modifier.width(u * 22))
                                ReferenceText("На главную", Modifier.width(u * 178), 33 * u.value, PauseInk, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameDialogArt(atlas: ImageBitmap, x: Int, y: Int, w: Int, h: Int, modifier: Modifier) {
    val sprite = remember(atlas, x, y, w, h) { BitmapPainter(atlas, IntOffset(x, y), IntSize(w, h)) }
    Image(sprite, null, modifier, contentScale = ContentScale.FillBounds)
}

private val LemonOutline = androidx.compose.foundation.shape.GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, .86f*h)
    quadraticTo(.03f*w, .57f*h, .18f*w, .45f*h)
    lineTo(.07f*w, .21f*h)
    quadraticTo(.19f*w, .02f*h, .37f*w, .18f*h)
    quadraticTo(.56f*w, -.16f*h, .72f*w, .09f*h)
    lineTo(.96f*w, .01f*h)
    lineTo(.85f*w, .43f*h)
    quadraticTo(.99f*w, .64f*h, w, .88f*h)
    quadraticTo(.77f*w, .97f*h, .65f*w, .78f*h)
    quadraticTo(.48f*w, h, .33f*w, .78f*h)
    quadraticTo(.19f*w, .95f*h, 0f, .86f*h)
    close()
}

// Keep taps on the paper from reaching the dismiss area behind the panel.
private fun Modifier.pointerShield() = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent() }
}

@Composable
private fun ReferenceLayout.PauseSetting(
    atlas: ImageBitmap, u: Dp, sound: Boolean, checked: Boolean, enabled: Boolean,
    change: (Boolean) -> Unit,
) {
    val y = if (sound) 179 else 248
    val label = if (sound) "Звук" else "Вибрация"
    GamePaper(frame(75, y, 364, 64)
        .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = change),
        u * 23, u) {
        Box(Modifier.fillMaxSize()) {
            if (sound) GameDialogArt(atlas, 99, 486, 51, 40, Modifier.offset(u * 24, u * 11).size(u * 51, u * 40))
            else GameDialogArt(atlas, 89, 549, 68, 51, Modifier.offset(u * 14, u * 6).size(u * 68, u * 51))
            Box(Modifier.offset(x = u * 89).width(u * 163).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                ReferenceText(label, size = 27 * u.value, color = PauseInk, maxLines = 1)
            }
            val pill = RoundedCornerShape(50)
            val colors = if (checked) listOf(Color(0xFF52D80D), Color(0xFF00A318), Color(0xFF006411))
                else listOf(Color(0xFFCCAB89), Color(0xFFA18165), Color(0xFF80624A))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = u * 17).size(u * 90, u * 41)
                .shadow(u * 2, pill).background(Brush.verticalGradient(colors), pill)
                .border(u * 2, if (checked) Color(0xFF005621) else Color(0xFF755839), pill)
                .padding(horizontal = u * 5)) {
                Box(Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .size(u * 35).shadow(u * 3, CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFF9DAB5))), CircleShape)
                    .border(u * 2, Color(0xFFFFFAEF), CircleShape))
            }
        }
    }
}

@Composable
internal fun GameContinueButton(modifier: Modifier, u: Dp, resume: () -> Unit, labelSize: Int = 44) {
    val pill = RoundedCornerShape(50)
    Box(modifier.headerPress(onClick = resume).shadow(u * 7, pill)
        .background(Color(0xFFBD7200), pill).padding(bottom = u * 5)
        .background(Brush.verticalGradient(0f to Color(0xFFFFFDC7), .1f to Color(0xFFFFED36),
            .3f to Color(0xFFFFDD00), .92f to Color(0xFFFFC900), 1f to Color(0xFFFFB200)), pill)
        .border(u * 3, Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD200))), pill),
        contentAlignment = Alignment.Center) {
        ReferenceText("Продолжить", Modifier.width(u * (labelSize * 5.8f)), labelSize * u.value, PauseInk, maxLines = 1)
    }
}
