package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R

internal fun homeLevel(state: AppState): Int {
    val snapshot = requireNotNull(state.snapshot)
    val session = snapshot.profile?.campaignSessionId?.let(snapshot.sessions::get)
    return session?.takeUnless { it.completed }?.levelId
        ?: (snapshot.completions.size + 1).coerceAtMost(requireNotNull(state.campaign).levels.size)
}

@Composable
fun HomeScreen(state: AppState, reminderDecision: (Boolean) -> Unit, play: () -> Unit, map: () -> Unit, settings: () -> Unit,
               tasks: () -> Unit, gift: () -> Unit, wallet: () -> Unit, collection: () -> Unit = {}) {
    val snapshot = requireNotNull(state.snapshot)
    val campaign = requireNotNull(state.campaign)
    val hub = LocalHubNavigation.current
    val active = snapshot.profile?.campaignSessionId?.let(snapshot.sessions::get)?.takeUnless { it.completed }
    val level = homeLevel(state)
    val index = ((level - 1) / 100).coerceAtMost(9)
    val art = Redesign.world(index)
    val total = campaign.levels.count { (it.id - 1) / 100 == index }
    val completed = snapshot.completions.keys.count { (it - 1) / 100 == index }
    val world = snapshot.world
    val rewardReady = "gift:${world.effectiveDate}" !in world.claims ||
        ru.plumsoftware.wordline.game.tasks(world, world.effectiveDate, snapshot.completions.size == campaign.levels.size)
            .any { it.progress >= it.target && "task:${world.effectiveDate}:${it.id}" !in world.claims }
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        )) {
            val short = maxHeight < 350.dp
            val compact = maxHeight < 460.dp
            val gap = if (short) 4.dp else if (compact) 6.dp else 8.dp
            val showReminder = (short || maxHeight >= 396.dp) && !state.settings.notificationPrompted && !state.settings.taskNotifications
            val destination = if (completed == total && active == null) map else play
            val actions: @Composable (Modifier) -> Unit = { modifier ->
                HomeActions(modifier, level, state.busy, rewardReady, compact, short, gap,
                    destination, { hub.go("freePlay") }, tasks)
            }
            val location: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                    // Measure the controls first. Only the island takes the remaining height.
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                        contentAlignment = Alignment.Center) {
                        if (showReminder && short && maxHeight >= 108.dp) {
                            HomeReminder(state.busy, reminderDecision)
                        } else if (art.hero != art.background && maxHeight > 0.dp) {
                            val height = minOf(maxHeight, maxWidth)
                            Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
                                GameArt(art.hero,
                                    Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)
                                        .height(height * 1.06f))
                            }
                        }
                    }
                    if (!short && showReminder) {
                        HomeReminder(state.busy, reminderDecision, compact = compact)
                    }
                    TitleCard(art.title, Modifier.fillMaxWidth(if (short) .96f else .81f)
                        .height(if (compact) 74.dp else 90.dp)
                        .clickable(role = Role.Button, onClick = map), 31f, completed to total)
                }
            }
            Column(Modifier.fillMaxSize().padding(vertical = if (short) 0.dp else 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                HomeHeader(snapshot.profile?.coins ?: 0, { hub.go("achievements") }, wallet, settings)
                if (short) {
                    Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        location(Modifier.weight(.43f).fillMaxHeight())
                        actions(Modifier.weight(.57f).fillMaxHeight())
                    }
                } else {
                    location(Modifier.fillMaxWidth().weight(1f))
                    Spacer(Modifier.height(gap))
                    actions(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun HomeActions(
    modifier: Modifier, level: Int, busy: Boolean, rewardReady: Boolean,
    compact: Boolean, short: Boolean, gap: androidx.compose.ui.unit.Dp,
    play: () -> Unit, freePlay: () -> Unit, tasks: () -> Unit,
) {
    val width = if (short) .98f else .72f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)) {
        HomePlayButton(level, Modifier.fillMaxWidth(if (short) 1f else .9f)
            .then(if (short) Modifier.weight(1.4f) else Modifier.height(if (compact) 78.dp else 94.dp)),
            enabled = !busy, onClick = play)
        PlaySurface(Modifier.fillMaxWidth(width).then(if (short) Modifier.weight(1f) else Modifier.height(48.dp)),
            28.dp, Redesign.teal, enabled = !busy, onClick = freePlay) {
            Row(Modifier.padding(horizontal = if (short) 6.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.redesign_ic_shuffle), null, Modifier.size(if (short) 22.dp else 32.dp))
                ReferenceText("Свободная игра", Modifier.weight(1f), 18f, Redesign.onGreen, maxLines = 1)
                ReferenceText("›", size = 27f, color = Redesign.onGreen)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth(if (short) width else 539f / 622f)
            .then(if (short) Modifier.weight(1f) else Modifier)) {
            val panelHeight = (maxWidth * (114f / 539f)).coerceIn(48.dp, if (compact) 52.dp else 82.dp)
            HomeDailyButton(
                modifier = if (short) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(panelHeight),
                rewardReady = rewardReady, enabled = !busy, onClick = tasks,
            )
        }
    }
}

@Composable
private fun HomeHeader(coins: Long, achievements: () -> Unit, wallet: () -> Unit, settings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp).height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1.65f).fillMaxHeight().headerPress(onClick = achievements),
            contentAlignment = Alignment.Center) {
            PlaySurface(Modifier.fillMaxWidth().height(36.dp), 20.dp) {
                Row(Modifier.padding(start = 4.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(35.dp)) {
                        Image(painterResource(R.drawable.redesign_ic_trophy), null, Modifier.fillMaxSize().scale(1.1f))
                        NewContentDot(LocalNotices.current.achievements.isNotEmpty(), Modifier.align(Alignment.TopEnd))
                    }
                    ReferenceText("Достижения", Modifier.weight(1f), 17f, maxLines = 1)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "$coins монет. Магазин" }
            .headerPress(light = true, onClick = wallet), contentAlignment = Alignment.CenterStart) {
            PlaySurface(Modifier.fillMaxWidth().height(31.dp), 18.dp, Redesign.green) {
                ReferenceText(coinLabel(coins), Modifier.fillMaxWidth().padding(start = 32.dp, end = 6.dp),
                    20f, Redesign.onGreen, maxLines = 1)
            }
            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(36.dp).scale(1.18f))
        }
        Box(Modifier.size(48.dp).headerPress(onClick = settings), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.redesign_ic_settings), "Настройки", Modifier.size(43.dp))
        }
    }
}
