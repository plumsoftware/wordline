package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R

@Composable
fun HomeScreen(state: AppState, play: () -> Unit, map: () -> Unit, settings: () -> Unit,
               tasks: () -> Unit, gift: () -> Unit, wallet: () -> Unit, collection: () -> Unit = {}) {
    val snapshot = requireNotNull(state.snapshot)
    val campaign = requireNotNull(state.campaign)
    val hub = LocalHubNavigation.current
    val active = snapshot.profile?.campaignSessionId?.let(snapshot.sessions::get)?.takeUnless { it.completed }
    val level = active?.levelId ?: (snapshot.completions.size + 1).coerceAtMost(campaign.levels.size)
    val index = ((level - 1) / 100).coerceAtMost(9)
    val art = Redesign.world(index)
    val total = campaign.levels.count { (it.id - 1) / 100 == index }
    val completed = snapshot.completions.keys.count { (it - 1) / 100 == index }
    val world = snapshot.world
    val rewardReady = "gift:${world.effectiveDate}" !in world.claims ||
        ru.plumsoftware.wordline.game.tasks(world, world.effectiveDate, snapshot.completions.size == campaign.levels.size)
            .any { it.progress >= it.target && "task:${world.effectiveDate}:${it.id}" !in world.claims }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Sea is a quiet surround; the transparent island remains a separate decorative layer.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF007D98), Color(0xFF00A2AF), Color(0xFF007F89)))))
        val density = LocalDensity.current
        val safeHeight = with(density) { (WindowInsets.safeDrawing.getTop(this) + WindowInsets.safeDrawing.getBottom(this)).toDp() }
        val heroHeight = (maxHeight - safeHeight - 400.dp).coerceIn(100.dp, 300.dp)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlaySurface(Modifier.weight(1f).heightIn(min = 48.dp), 24.dp, onClick = { hub.go("achievements") }) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp)) {
                            Image(painterResource(R.drawable.redesign_ic_trophy), null, Modifier.fillMaxSize())
                            NewContentDot(LocalNotices.current.achievements.isNotEmpty(), Modifier.align(Alignment.TopEnd))
                        }
                        ReferenceText("Достижения", Modifier.weight(1f), 16f)
                    }
                }
                RedesignCoins(snapshot.profile?.coins ?: 0, onClick = wallet)
                Box(Modifier.size(48.dp).clickable(onClickLabel = "Настройки", onClick = settings), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.redesign_ic_settings), "Настройки", Modifier.size(39.dp))
                }
            }
            Image(painterResource(art.hero), null, Modifier.fillMaxWidth().height(heroHeight), contentScale = ContentScale.Fit)
            PlaySurface(Modifier.fillMaxWidth(.9f).heightIn(min = 60.dp), 30.dp, onClick = map) {
                ReferenceText(art.title, Modifier.padding(horizontal = 18.dp, vertical = 10.dp), 27f, maxLines = 2)
            }
            RedesignProgress(completed, total, Modifier.fillMaxWidth(.68f).height(28.dp))
            RedesignButton("Играть", Modifier.fillMaxWidth(.82f).heightIn(min = 80.dp), "Уровень $level",
                enabled = !state.busy, onClick = if (completed == total && active == null) map else play)
            Row(Modifier.heightIn(min = 48.dp).clickable(enabled = !state.busy) { hub.go("freePlay") }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.redesign_ic_shuffle), null, Modifier.size(26.dp))
                Text("Свободная игра", color = Redesign.onGreen, fontWeight = FontWeight.ExtraBold)
            }
            PlaySurface(Modifier.fillMaxWidth(.94f).heightIn(min = 64.dp), 26.dp, enabled = !state.busy, onClick = tasks) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painterResource(R.drawable.redesign_ic_daily_tasks), null, Modifier.size(44.dp))
                    ReferenceText("Задания дня", Modifier.weight(1f), 23f)
                    NewContentDot(rewardReady)
                    ReferenceText("›", size = 30f)
                }
            }
        }
    }
}
