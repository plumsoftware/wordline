package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import ru.plumsoftware.wordline.R

// Each strip stops before the first reference tile, button or progress indicator.
private data class BorderArt(val sheet: Int, val left: Int, val right: Int)

private val coast = BorderArt(R.drawable.gameplay_garden_atlas, 0, 510)
private val blossom = BorderArt(R.drawable.gameplay_garden_atlas, 516, 1021)
private val fir = BorderArt(R.drawable.gameplay_garden_atlas, 1028, 1536)
private val maple = BorderArt(R.drawable.gameplay_autumn_atlas, 0, 510)
private val olive = BorderArt(R.drawable.gameplay_autumn_atlas, 516, 1021)
private val palm = BorderArt(R.drawable.gameplay_autumn_atlas, 1028, 1536)

private fun borderArt(world: Int) = when (world) {
    0 -> coast
    1 -> blossom
    2, 9 -> fir
    3, 6 -> maple
    4, 7 -> olive
    else -> palm
}

@Composable
internal fun ReferenceLayout.BoardFoliage(world: Int) {
    val art = borderArt(world)
    val atlas = gameBitmap(art.sheet) ?: return
    @Composable
    fun edge(y: Int, w: Int, h: Int, right: Boolean = false) {
        val x = if (right) art.right - w else art.left
        val sprite = remember(atlas, x, y, w, h) {
            BitmapPainter(atlas, IntOffset(x, y), IntSize(w, h))
        }
        val destination = if (right) 512 - w else 0
        Image(sprite, null, frame(destination, y, w, h).softEdge(right), contentScale = ContentScale.FillBounds)
    }
    edge(85, 110, if (art == maple || art == olive) 157 else 167)
    if (art != blossom) edge(74, 103, 152, right = true)
    when (art) {
        coast, blossom -> edge(330, 97, 147)
        fir -> edge(308, 81, 177)
        palm -> edge(350, 91, 142)
        else -> Unit
    }
}

// Feather each join into the live paper and landscape, never into another UI layer.
private fun Modifier.softEdge(right: Boolean) = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val clear = Color.Transparent
    val solid = Color.Black
    val side = if (right) Brush.horizontalGradient(0f to clear, .23f to solid)
        else Brush.horizontalGradient(.77f to solid, 1f to clear)
    drawRect(side, blendMode = BlendMode.DstIn)
    drawRect(Brush.verticalGradient(0f to clear, .09f to solid, .83f to solid, 1f to clear),
        blendMode = BlendMode.DstIn)
}


// The same unlettered patch of turquoise sits above the shuffle arrows on both sheets.
@Composable
internal fun rememberWheelTexture(world: Int): Brush? {
    val atlas = gameBitmap(borderArt(world).sheet)
    return remember(atlas) {
        atlas?.let {
            val patch = android.graphics.Bitmap.createBitmap(it.asAndroidBitmap(), 239, 660, 67, 24)
            ShaderBrush(ImageShader(patch.asImageBitmap(), TileMode.Mirror, TileMode.Mirror))
        }
    }
}
