package ru.plumsoftware.wordline.ui.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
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

/** First Compose frame uses the same island, palette and native UI as the welcome page. */
@Composable
fun LaunchScreen(error: String?, onRetry: () -> Unit, reduceMotion: Boolean = false, highContrast: Boolean = false) {
    EntryStage(highContrast = highContrast, contentReserve = 360.dp) { heroHeight ->
        Image(painterResource(R.drawable.redesign_hero_cozy_bay), null,
            Modifier.fillMaxWidth().height(heroHeight), contentScale = ContentScale.Fit)
        PlaySurface(Modifier.fillMaxWidth(), 28.dp) {
            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ReferenceText(if (error == null) "Готовим путешествие" else "Не удалось открыть игру",
                    Modifier.fillMaxWidth().semantics { heading() }, 27f)
                if (error == null) {
                    Box(Modifier.size(48.dp).semantics {
                        contentDescription = "Загрузка игры"
                        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                        liveRegion = LiveRegionMode.Polite
                    }, contentAlignment = Alignment.Center) {
                        if (reduceMotion) Image(painterResource(R.drawable.redesign_ic_worlds), null, Modifier.size(40.dp))
                        else CircularProgressIndicator(Modifier.size(36.dp).clearAndSetSemantics {},
                            color = Redesign.ink, trackColor = Color(0xFFE8C99C), strokeWidth = 3.dp)
                    }
                    ReferenceText("Совсем скоро — новые слова и красивые места", Modifier.fillMaxWidth(), 17f)
                } else {
                    ReferenceText(error, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, 17f)
                    RedesignButton("Попробовать снова", Modifier.fillMaxWidth(), onClick = onRetry)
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
