package ru.plumsoftware.wordline.ui.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import kotlin.math.sin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.plumsoftware.wordline.R

@Composable
fun LaunchScreen(error: String?, onRetry: () -> Unit, reduceMotion: Boolean = false, highContrast: Boolean = false) {
    val wave = if (!reduceMotion && error == null) {
        rememberInfiniteTransition(label = "Launch").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
            label = "Letter wave",
        )
    } else null
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize().background(if (highContrast) Color.White else colorResource(R.color.game_entry_background))) {
            // Match the starting window's bitmap gravity so the island stays in place.
            if (!highContrast) Image(painterResource(R.drawable.launch_sunny_bay), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val wide = maxWidth > maxHeight
                val logoWidth = minOf(maxWidth * .86f, maxHeight * .74f, 450.dp)
                if (error == null) {
                    val top = if (wide) 10.dp else maxHeight * .11f
                    LaunchLetters(logoWidth, wave, Modifier.align(Alignment.TopCenter).padding(top = top))
                    val bottom = if (wide) 10.dp else maxHeight * .14f
                    LoadingBadge(wave, highContrast, Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = bottom).widthIn(max = 300.dp).fillMaxWidth(.7f))
                } else {
                    PlaySurface(Modifier.align(Alignment.Center).widthIn(max = 440.dp).fillMaxWidth(.9f)
                        .heightIn(max = maxHeight * .94f), 28.dp) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Image(painterResource(R.drawable.redesign_ic_worlds), null, Modifier.size(66.dp))
                            ReferenceText("Не удалось открыть игру", Modifier.fillMaxWidth().semantics { heading() }, 24f)
                            ReferenceText(error, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, 17f)
                            RedesignButton("Попробовать снова", Modifier.fillMaxWidth(), onClick = onRetry)
                        }
                    }
                }
            }
        }
    }
}

private fun State<Float>?.lift(index: Int): Float {
    val phase = this?.value ?: return 0f
    return sin((phase * 2f - index * .19f) * Math.PI).toFloat().coerceAtLeast(0f)
}

@Composable
private fun LaunchLetters(width: androidx.compose.ui.unit.Dp, wave: State<Float>?, modifier: Modifier) {
    val name = stringResource(R.string.app_name)
    val side = width / 5.4f
    val shape = RoundedCornerShape(24)
    Row(modifier.width(width).clearAndSetSemantics { contentDescription = name; heading() },
        horizontalArrangement = Arrangement.SpaceBetween) {
        name.uppercase().forEachIndexed { index, letter ->
            val gold = index == 0
            Box(Modifier.size(side).graphicsLayer {
                rotationZ = (index - 2) * 4f
                translationY = size.height * (.042f * (index - 2) * (index - 2) - .08f * wave.lift(index))
            }.shadow(6.dp, shape)
                .background(if (gold) Color(0xFFD98B00) else Color(0xFFCC9659), shape)
                .padding(bottom = side * .075f)
                .background(Brush.verticalGradient(if (gold) listOf(Color(0xFFFFF282), Color(0xFFFFCA00))
                    else listOf(Color(0xFFFFFDF4), Color(0xFFFFE5B8))), shape)
                .border(1.5.dp, Color(0xFFFFF9D9), shape)) {
                ReferenceText(letter.toString(), Modifier.fillMaxSize(), side.value * .77f, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LoadingBadge(wave: State<Float>?, highContrast: Boolean, modifier: Modifier) {
    PlaySurface(modifier.clearAndSetSemantics {
        contentDescription = "Загрузка игры"
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        liveRegion = LiveRegionMode.Polite
    }, 36.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReferenceText("Загрузка", Modifier.fillMaxWidth(), 21f, maxLines = 1)
            val pill = RoundedCornerShape(50)
            Row(Modifier.fillMaxWidth(.86f).height(16.dp).background(Redesign.ink, pill).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(7) { i ->
                    Box(Modifier.weight(1f).fillMaxHeight().clip(pill)
                        .background(if (highContrast) Color.White else Color(0xFF00AFA1))) {
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = wave.lift(i) }
                            .background(Brush.verticalGradient(Redesign.yellow)))
                    }
                }
            }
        }
    }
}

@Composable
fun ImmersiveGameScreen() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.activity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        val insets = if (view.isAttachedToWindow) ViewInsets(view) else null
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            if (previousBehavior != null) controller?.systemBarsBehavior = previousBehavior
            if (insets?.statusVisible != false) controller?.show(WindowInsetsCompat.Type.statusBars())
            if (insets?.navigationVisible != false) controller?.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

private class ViewInsets(view: android.view.View) {
    private val insets = androidx.core.view.ViewCompat.getRootWindowInsets(view)
    val statusVisible = insets?.isVisible(WindowInsetsCompat.Type.statusBars())
    val navigationVisible = insets?.isVisible(WindowInsetsCompat.Type.navigationBars())
}

@Preview(name = "Redesign — загрузка 360 × 720", widthDp = 360, heightDp = 720)
@Composable
private fun LaunchScreenPreview() {
    GameTheme(highContrast = false) { LaunchScreen(error = null, onRetry = {}) }
}
