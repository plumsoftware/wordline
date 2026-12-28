package ru.plumsoftware.wordline.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun Modifier.playPressScale(source: MutableInteractionSource, enabled: Boolean): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed && enabled && LocalGameMotion.current) .97f else 1f,
        tween(120), label = "Game button press"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = if (enabled) 1f else .62f
    }
}

@Composable
internal fun Modifier.headerPress(
    light: Boolean = false, enabled: Boolean = true, onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val motion = LocalGameMotion.current
    val expansion = remember { Animatable(0f) }
    val opacity = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(source, motion) {
        var wave: Job? = null
        var fade: Job? = null
        opacity.snapTo(0f)
        source.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> {
                    fade?.cancel()
                    wave?.cancel()
                    origin = event.pressPosition
                    opacity.snapTo(1f)
                    wave = launch {
                        expansion.snapTo(if (motion) .12f else 1f)
                        if (motion) expansion.animateTo(1f, tween(220))
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    fade = launch {
                        if (motion) opacity.animateTo(0f, tween(180)) else opacity.snapTo(0f)
                    }
                }
            }
        }
    }
    return playPressScale(source, enabled)
        .clickable(interactionSource = source, indication = null, enabled = enabled,
            role = Role.Button, onClick = onClick)
        .drawWithCache {
            val ink = if (light) Color.White else Color(0xFF034337)
            val bounds = Rect(Offset.Zero, size).inflate(12.dp.toPx())
            val paint = Paint()
            onDrawWithContent {
                if (opacity.value == 0f) {
                    drawContent()
                } else {
                    // Isolate the artwork from the background. SrcAtop follows even the gear teeth
                    // and the coin protruding from the pill without shrinking the touch target.
                    val canvas = drawContext.canvas
                    canvas.saveLayer(bounds, paint)
                    try {
                        drawContent()
                        val start = if (origin.isSpecified) origin else center
                        val radius = (start - center).getDistance() + center.getDistance()
                        drawCircle(ink, radius * expansion.value, start,
                            alpha = opacity.value * .24f, blendMode = BlendMode.SrcAtop)
                    } finally {
                        canvas.restore()
                    }
                }
            }
        }
}
