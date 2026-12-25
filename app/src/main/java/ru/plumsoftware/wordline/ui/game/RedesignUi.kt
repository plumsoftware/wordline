package ru.plumsoftware.wordline.ui.game

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R

/** Visual resources only. Campaign ids, unlocks and rewards retain their existing meaning. */
internal object Redesign {
    val font = androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.create("sans-serif-rounded", android.graphics.Typeface.NORMAL))
    val ink = Color(0xFF073B2B)
    val cream = listOf(Color(0xFFFFF9ED), Color(0xFFFFF0D5), Color(0xFFE8C99C))
    val yellow = listOf(Color(0xFFFFEB68), Color(0xFFFFD315), Color(0xFFE8A410))
    val green = listOf(Color(0xFF168C67), Color(0xFF087456), Color(0xFF045239))
    val teal = listOf(Color(0xFF17AAA1), Color(0xFF008B86), Color(0xFF006D72))
    val selected = Color(0xFFFFD83D)
    val onGreen = Color(0xFFFFF5DF)
    val worlds = listOf(
        WorldArt("Уютная бухта", R.drawable.redesign_bg_cozy_bay, R.drawable.redesign_hero_cozy_bay),
        WorldArt("Сад сакуры", R.drawable.redesign_bg_sakura_garden, R.drawable.redesign_hero_sakura_garden),
        WorldArt("Снежная долина", R.drawable.redesign_bg_snowy_valley, R.drawable.redesign_hero_snowy_valley),
        WorldArt("Осенний лес", R.drawable.redesign_bg_autumn_forest, R.drawable.redesign_hero_autumn_forest),
        WorldArt("Лавандовый холм", R.drawable.redesign_bg_lavender_hill, R.drawable.redesign_hero_lavender_hill),
        WorldArt("Тропический остров", R.drawable.redesign_bg_tropical_island, R.drawable.redesign_hero_tropical_island),
    )
    // Four later campaign chapters keep their existing art instead of losing saved locations.
    fun world(index: Int): WorldArt = worlds.getOrNull(index) ?: WorldArt(
        ru.plumsoftware.wordline.game.locationNames[index.coerceIn(0, 9)],
        backgroundResources[index.coerceIn(0, 9)], backgroundResources[index.coerceIn(0, 9)],
    )
}
internal data class WorldArt(val title: String, @DrawableRes val background: Int, @DrawableRes val hero: Int)
internal fun currentWorldIndex(state: AppState): Int {
    val wins = state.snapshot?.completions?.size ?: 0
    return state.settings.background.coerceIn(0, (wins / 100).coerceAtMost(9))
}

@Composable
internal fun WorldBackdrop(state: AppState, modifier: Modifier = Modifier, index: Int = currentWorldIndex(state)) {
    val resources = LocalContext.current.resources
    val resource = Redesign.world(index).background
    val bitmap by produceState<ImageBitmap?>(null, resource, state.settings.highContrast) {
        value = if (state.settings.highContrast) null else withContext(Dispatchers.IO) {
            runCatching { android.graphics.BitmapFactory.decodeResource(resources, resource)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(modifier.background(if (state.settings.highContrast) Color.White else Color(0xFF008B96))) {
        if (!state.settings.highContrast) Crossfade(bitmap,
            animationSpec = tween(if (LocalGameMotion.current) 280 else 0), label = "World background") { image ->
            if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
internal fun RedesignButton(
    label: String, modifier: Modifier = Modifier, subtitle: String? = null,
    enabled: Boolean = true, cream: Boolean = false, onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled && LocalGameMotion.current) .97f else 1f,
        tween(120), label = "Button press")
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.heightIn(min = 48.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else .62f }
        .shadow(if (pressed) 1.dp else 4.dp, shape).clip(shape)
        .background(Brush.verticalGradient(if (cream) Redesign.cream else Redesign.yellow))
        .border(1.5.dp, Color(0xFFFFF9D4), shape)
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, color = Redesign.ink, fontWeight = FontWeight.Black, fontSize = if (subtitle != null) 30.sp else 22.sp,
            textAlign = TextAlign.Center)
        if (subtitle != null) Text(subtitle, color = Redesign.ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
            textAlign = TextAlign.Center)
    }
}

@Composable
internal fun RedesignCoins(coins: Long, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val display = when {
        coins >= 1_000_000 -> "${coins / 1_000_000} млн"
        coins >= 100_000 -> "${coins / 1_000} тыс."
        else -> java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("ru")).format(coins)
    }
    PlaySurface(modifier.heightIn(min = 48.dp), 25.dp, Redesign.green, description = if(onClick != null) "$coins монет. Магазин" else "$coins монет", onClick = onClick) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(32.dp))
            Text(display, Modifier.padding(start = 4.dp), color = Redesign.onGreen, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}

@Composable
internal fun RedesignProgress(value: Int, total: Int, modifier: Modifier = Modifier) {
    val fraction = if (total > 0) value.toFloat() / total else 0f
    PlaySurface(modifier.heightIn(min = 24.dp), 24.dp) {
        Box(Modifier.fillMaxSize().padding(3.dp)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(if (value >= total && total > 0) Redesign.green else Redesign.teal)))
            ReferenceText("$value из $total", Modifier.fillMaxSize(), 15f,
                color = if (fraction >= .7f) Redesign.onGreen else Redesign.ink)
        }
    }
}

/** Child pages scroll; the root bar is owned by HubFrame and never scrolls with a list. */
@Composable
internal fun RedesignPage(state: AppState, title: String, back: (() -> Unit)? = null,
                          content: @Composable ColumnScope.() -> Unit) {
    val hub = LocalHubNavigation.current
    Box(Modifier.fillMaxSize()) {
        WorldBackdrop(state, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp)
            .verticalScroll(rememberScrollState()).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (back != null) ReferenceBack(Modifier.size(48.dp), back)
                Text(title, Modifier.weight(1f), color = if (state.settings.highContrast) Redesign.ink else Redesign.onGreen,
                    fontSize = 26.sp, fontWeight = FontWeight.Black)
                RedesignCoins(state.snapshot?.profile?.coins ?: 0, onClick = if(title == "Магазин") null else ({ hub.go("wallet") }))
            }
            content()
        }
    }
}
