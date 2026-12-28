package ru.plumsoftware.wordline.ui.game

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.plumsoftware.wordline.R

/** Only fixed game artwork from drawable-nodpi. Never retain an Activity or recycle a visible bitmap. */
private object GameArtwork {
    private val budget = minOf(Runtime.getRuntime().maxMemory() / 8, 24L * 1024 * 1024).toInt()
    private val cache = object : LruCache<Int, ImageBitmap>(budget) {
        override fun sizeOf(key: Int, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
    }
    private val locks = Array(4) { Mutex() }

    fun cached(id: Int): ImageBitmap? = cache.get(id)

    suspend fun load(resources: Resources, id: Int): ImageBitmap? {
        cached(id)?.let { return it }
        return locks[id and 3].withLock {
            cached(id) ?: withContext(Dispatchers.IO) {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = if (id == R.drawable.daily_decor || id == R.drawable.shop_rewards) 2 else 1
                }
                BitmapFactory.decodeResource(resources, id, options)?.let { bitmap ->
                    bitmap.prepareToDraw()
                    bitmap.asImageBitmap().also { cache.put(id, it) }
                }
            }
        }
    }
}

@Composable
internal fun gameBitmap(@DrawableRes id: Int): ImageBitmap? {
    val resources = LocalContext.current.resources
    return key(id) {
        val image by produceState(GameArtwork.cached(id), id) {
            if (value == null) value = GameArtwork.load(resources, id)
        }
        image
    }
}

@Composable
internal fun GameArt(@DrawableRes id: Int, modifier: Modifier) {
    val image = gameBitmap(id)
    if (image == null) Box(modifier) else Image(image, null, modifier)
}

@Composable
internal fun PrepareHubArt() {
    val resources = LocalContext.current.resources
    LaunchedEffect(resources) {
        for (id in intArrayOf(R.drawable.home_cozy_bay_sea, R.drawable.redesign_hero_cozy_bay,
            R.drawable.redesign_ic_play, R.drawable.redesign_ic_worlds, R.drawable.redesign_ic_shop,
            R.drawable.redesign_ic_daily_tasks, R.drawable.redesign_bg_cozy_bay, R.drawable.daily_decor)) {
            GameArtwork.load(resources, id)
        }
    }
}
