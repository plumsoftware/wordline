package ru.plumsoftware.wordline.ui.game

import androidx.annotation.DrawableRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R

/** Visual resources only. Campaign ids, unlocks and rewards retain their existing meaning. */
internal object Redesign {
    val font = androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.create("sans-serif-rounded", android.graphics.Typeface.NORMAL))
    val homeFont = FontFamily(
        Font(R.font.nunito_extra_bold, FontWeight.ExtraBold),
        Font(R.font.nunito_black, FontWeight.Black),
    )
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
internal fun WorldBackdrop(
    state: AppState, modifier: Modifier = Modifier, index: Int = currentWorldIndex(state),
    home: Boolean = false,
) {
    val bayHome = home && index == 0
    val resource = if (bayHome) R.drawable.home_cozy_bay_sea else Redesign.world(index).background
    Box(modifier.background(if (state.settings.highContrast) Color.White else Color(0xFF008B96))) {
        if (!state.settings.highContrast) {
            val bitmap = gameBitmap(resource)
            if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(),
                contentScale = if (bayHome) ContentScale.FillBounds else ContentScale.Crop)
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
    val shape = if (subtitle != null) RoundedCornerShape(50) else RoundedCornerShape(26.dp)
    Column(modifier.heightIn(min = 48.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else .62f }
        .shadow(if (pressed) 1.dp else 4.dp, shape).clip(shape)
        .background(Brush.verticalGradient(if (cream) Redesign.cream else Redesign.yellow))
        .border(1.5.dp, Color(0xFFFFF9D4), shape)
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = if (subtitle == null) 10.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (subtitle == null) {
            Text(label, fontFamily = LocalReferenceFont.current, color = Redesign.ink,
                fontWeight = FontWeight.Black, fontSize = 22.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
        } else {
            ReferenceText(label, Modifier.weight(2f).fillMaxWidth(), 38f, maxLines = 1)
            ReferenceText(subtitle, Modifier.weight(1f).fillMaxWidth(), 17f,
                weight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
internal fun RedesignCoins(coins: Long, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val display = coinLabel(coins)
    val target = if (onClick != null) modifier.headerPress(light = true, onClick = onClick) else modifier
    PlaySurface(target.heightIn(min = 48.dp), 25.dp, Redesign.green,
        description = if (onClick != null) "$coins монет. Магазин" else "$coins монет") {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(32.dp))
            Text(display, Modifier.padding(start = 4.dp), color = Redesign.onGreen, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}

internal fun coinLabel(coins: Long): String = when {
        coins >= 1_000_000 -> "${coins / 1_000_000} млн"
        coins >= 100_000 -> "${coins / 1_000} тыс."
        else -> java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("ru")).format(coins)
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
    RedesignListPage(state, title, back) {
        item { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), content = content) }
    }
}

@Composable
internal fun RedesignListPage(state: AppState, title: String, back: (() -> Unit)? = null,
                              content: LazyListScope.() -> Unit) {
    val hub = LocalHubNavigation.current
    Box(Modifier.fillMaxSize()) {
        WorldBackdrop(state, Modifier.fillMaxSize())
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (back != null) ReferenceBack(Modifier.size(48.dp), back)
                    Spacer(Modifier.weight(1f))
                    RedesignCoins(state.snapshot?.profile?.coins ?: 0, onClick = if(title == "Магазин") null else ({ hub.go("wallet") }))
                }
            }
            item(key = "title") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TitleCard(title, Modifier.fillMaxWidth(.94f).height(70.dp))
                }
            }
            content()
        }
    }
}
