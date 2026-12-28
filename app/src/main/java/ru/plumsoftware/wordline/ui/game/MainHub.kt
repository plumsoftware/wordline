package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.game.*

internal data class HubNavigation(val go: (String)->Unit={},val seen: (Set<String>)->Unit={})
internal val LocalHubNavigation=staticCompositionLocalOf {HubNavigation()}
internal val LocalNotices=staticCompositionLocalOf {HubNotices()}

@Composable
internal fun GeneratedPageTitle(title: String,modifier: Modifier) {
    TitleCard(title, modifier)
}
internal fun ReferenceLayout.pageTitleFrame()=Modifier
    .offset(x=width*(10f/327f),y=height*(59f/referenceHeight)-width*(3.6f/327f))
    .size(width*(307f/327f),width*(79.2f/327f))
internal data class HubNotices(val prefix: String="",val tasks: Set<String> = emptySet(),val gift: Set<String> = emptySet(),
    val achievements: Set<String> = emptySet(),val appearance: Set<String> = emptySet(),val collection: Set<String> = emptySet()) {
    fun collectible(id: String)=prefix+"collectible:$id" in collection
}
internal fun hubArtwork(state: AppState): Int = Redesign.world(currentWorldIndex(state)).background

private fun notices(state: AppState): HubNotices {
    val snapshot=state.snapshot ?: return HubNotices()
    val world=snapshot.world;val wins=snapshot.completions.size;val prefix="${world.generation}|"
    fun unread(keys: Iterable<String>)=keys.map {prefix+it}.filterNot {it in state.settings.seenContent}.toSet()
    return HubNotices(prefix,
        unread(tasks(world,world.effectiveDate,wins==state.campaign?.levels?.size).filter {it.progress>=it.target && "task:${world.effectiveDate}:${it.id}" !in world.claims}.map {"task:${world.effectiveDate}:${it.id}"}),
        unread(if("gift:${world.effectiveDate}" !in world.claims) listOf("gift:${world.effectiveDate}") else emptyList()),
        unread(achievements(world,wins).filter {it.progress>=it.target && "achievement:${it.id}" !in world.claims}.map {"achievement:${it.id}"}),
        unread(buildList {if(wins>=50) add("theme:evening");if(wins>=100) add("theme:forest");if(world.trailEvents.size>=30) add("theme:trail");for(i in 1..(wins/100).coerceAtMost(9)) add("background:$i")}),
        unread(world.collectibles.map {"collectible:$it"}))
}

@Composable
internal fun NewContentDot(visible: Boolean,modifier: Modifier=Modifier) {
    if(!visible) return
    val pulse=celebrationPulse(true)
    Box(modifier.size(11.dp).graphicsLayer {scaleX=pulse.value;scaleY=pulse.value}
        .shadow(2.dp,CircleShape).background(Color(0xFFF34555),CircleShape).border(1.5.dp,Color(0xFFFFF8E7),CircleShape)
        .semantics {contentDescription="Есть новое"})
}

@Composable
internal fun HubFeatureShortcuts(modifier: Modifier,scale: Float=1f) {
    val hub=LocalHubNavigation.current;val notices=LocalNotices.current
    Row(modifier,horizontalArrangement=Arrangement.spacedBy((6*scale).dp)) {
        listOf(Triple("Достижения",R.drawable.hub_achievements_soft,"achievements"),Triple("Статистика",R.drawable.hub_statistics_soft,"statistics"),
            Triple("Оформление",R.drawable.hub_appearance_soft,"appearance")).forEach { (title,icon,route) ->
            val open = { hub.go(route) }
            val slot = Modifier.weight(1f).fillMaxHeight()
            val achievement = route == "achievements"
            PlaySurface(if (achievement) slot.headerPress(onClick = open) else slot,
                (16*scale).dp, onClick = if (achievement) null else open) {
                Column(Modifier.fillMaxSize().padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                    Box(Modifier.size((29*scale).dp)) {
                        Image(painterResource(icon),null,Modifier.fillMaxSize())
                        NewContentDot(when(route) {"achievements"->notices.achievements.isNotEmpty();"appearance"->notices.appearance.isNotEmpty();else->false},Modifier.align(Alignment.TopEnd).offset(4.dp,(-3).dp))
                    }
                    ReferenceText(title,Modifier.fillMaxWidth(),12*scale,maxLines=1)
                }
            }
        }
    }
}

@Composable
internal fun HubFrame(state: AppState,route: String,navigate: (String)->Unit,markSeen: (Set<String>)->Unit,content: @Composable (Modifier)->Unit) {
    val notices = remember(state.snapshot?.world, state.snapshot?.completions?.size,
        state.campaign?.levels?.size, state.settings.seenContent) { notices(state) }
    val marks=when {
        route=="tasks"->notices.tasks
        route=="gift"->notices.gift
        route=="achievements"->notices.achievements
        route=="appearance"->notices.appearance.filterNot {it.startsWith(notices.prefix+"background:")}.toSet()
        route=="postcard/{index}" || route=="extraPostcard/{id}"->emptySet() // An individual card acknowledges itself.
        else->emptySet()
    }
    LaunchedEffect(route,marks) {if(marks.isNotEmpty()) markSeen(marks)}
    val tab=when(route) {"home"->0;"worlds"->1;"shop"->2;else->-1}
    CompositionLocalProvider(LocalHubNavigation provides HubNavigation(navigate,markSeen),LocalNotices provides notices) {
        if (tab == 0) {
            val worldIndex = (homeLevel(state) - 1) / 100
            WorldBackdrop(state, Modifier.fillMaxSize(), worldIndex, home = true)
        }
        // Render scenery outside the width-limited navigation content and safe insets.
        if (route == "tasks") {
            WorldBackdrop(state, Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }, index = 0, home = true)
        }
        if (tab == 1 || tab == 2 || route in setOf("wallet", "settings", "freePlay", "achievements")) {
            SeaBackdrop(state.settings.highContrast, shop = tab == 2 || route == "wallet")
        }
        BoxWithConstraints(Modifier.widthIn(max=600.dp).fillMaxSize()) {
            val compactTabs = maxHeight < 520.dp
            Column(Modifier.fillMaxSize()) {
                content(Modifier.weight(1f).fillMaxWidth())
                if (tab >= 0) CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
                    MainTabs(tab, compact = compactTabs, navigate = navigate)
                }
            }
        }
    }
}

private data class HubTab(
    val title: String, val icon: Int, val route: String,
    val iconWidth: Float, val iconHeight: Float, val iconTop: Float,
)

// Dimensions include the different transparent margins in each source icon.
private val hubTabs = listOf(
    HubTab("Играть", R.drawable.redesign_ic_play, "home", 66f, 66f, 20f),
    HubTab("Миры", R.drawable.redesign_ic_worlds, "worlds", 123f, 96f, 2f),
    HubTab("Магазин", R.drawable.redesign_ic_shop, "shop", 125f, 92f, 8f),
)

@Composable
private fun MainTabs(selected: Int, compact: Boolean, navigate: (String) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        // The approved panel occupies 561 x 151 pixels on a 622-pixel-wide screen.
        val unit = minOf(maxWidth / 622f, if (compact) 64.dp / 151f else 110.dp / 151f)
        val shape = RoundedCornerShape(unit * 51f)
        val tile = RoundedCornerShape(unit * 39f)
        val paper = Brush.verticalGradient(
            0f to Color(0xFFFFF8E9), .13f to Color(0xFFFFEED7),
            .83f to Color(0xFFF9E3C6), .96f to Color(0xFFFFEFD7), 1f to Color(0xFFD49D61)
        )
        val gold = Brush.verticalGradient(
            0f to Color(0xFFFFFFCA), .05f to Color(0xFFFFF475),
            .16f to Color(0xFFFFE525), .72f to Color(0xFFFFD604),
            .92f to Color(0xFFFFCA00), .98f to Color(0xFFE59900), 1f to Color(0xFFFFC310)
        )
        Row(
            Modifier.padding(top = if (compact) 4.dp else unit * 15f,
                bottom = if (compact) 4.dp else unit * 23f)
                .width(maxWidth * (561f / 622f)).height(unit * 151f)
                .shadow(6.dp, shape).clip(shape).background(paper)
                .border(unit * 4f, Color(0xFFFFF9EE), shape)
                .selectableGroup().padding(horizontal = maxWidth * (14f / 622f)),
        ) {
            hubTabs.forEachIndexed { index, tab ->
                val active = index == selected
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(active, role = Role.Tab, onClick = { if (!active) navigate(tab.route) }),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (active) {
                        Box(Modifier.align(Alignment.Center).fillMaxWidth(.945f).height(unit * 130f)
                            .shadow(unit * 8f, tile).background(gold, tile)
                            .border(unit * 2f, Brush.verticalGradient(
                                listOf(Color(0xFFFFFFE0), Color(0x00FFFFE0), Color(0xFFFFBD12))
                            ), tile)
                            .padding(unit * 6f)
                            .border(unit * 3f, Brush.verticalGradient(
                                listOf(Color(0xE6FFFFFF), Color.Transparent), endY = with(androidx.compose.ui.platform.LocalDensity.current) {
                                    (unit * 32f).toPx()
                                }
                            ), RoundedCornerShape(unit * 33f)))
                    }
                    GameArt(tab.icon, Modifier.offset(y = unit * tab.iconTop)
                        .size(unit * tab.iconWidth, unit * tab.iconHeight))
                    ReferenceText(tab.title,
                        Modifier.fillMaxWidth(.94f).offset(y = unit * (if (active) 90f else 94f))
                            .height(unit * 38f),
                        size = 31f * unit.value, color = Color(0xFF032918), maxLines = 1)
                }
            }
        }
    }
}
