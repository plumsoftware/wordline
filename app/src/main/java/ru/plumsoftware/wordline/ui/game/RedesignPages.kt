package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.BuildConfig
import ru.plumsoftware.wordline.data.Setting
import ru.plumsoftware.wordline.game.*

@Composable
internal fun WorldsScreen(state: AppState, play: (Int, Boolean) -> Unit, select: (Int) -> Unit) {
    val snapshot = requireNotNull(state.snapshot)
    val campaign = requireNotNull(state.campaign)
    val chapters = remember(campaign.levels) {
        campaign.levels.groupBy { (it.id - 1) / 100 }.toList()
    }
    val selected = currentWorldIndex(state)
    WorldsList(snapshot.profile?.coins ?: 0) { unit ->
        items(chapters, key = { it.first }) { (index, levels) ->
            val won = levels.count { it.id in snapshot.completions }
            val unlocked = index == 0 || levels.first().id - 1 in snapshot.completions
            val next = levels.firstOrNull { it.id !in snapshot.completions }
            WorldCard(
                art = Redesign.world(index), unit = unit, won = won, total = levels.size,
                requiredLevel = if (unlocked) null else levels.first().id - 1,
                replay = next == null, enabled = !state.busy,
                onPlay = { play(next?.id ?: levels.first().id, next == null) },
                onSelect = if (unlocked && selected != index) ({ select(index) }) else null,
            )
        }
    }
}

@Composable
internal fun ShopScreen(
    state: AppState, vm: GameViewModel, chooseHint: (ShopHint) -> Unit,
    gameSession: Session? = null, back: (() -> Unit)? = null,
) {
    val canPlay = gameSession != null ||
        requireNotNull(state.snapshot).completions.size < requireNotNull(state.campaign).levels.size
    val received = rememberRewardReceived(state, "wallet_coins")
    val unavailable = adUnavailable(state, "wallet_coins")
    ShopBoard(
        state = state, back = back, received = received, unavailable = unavailable,
        watch = { vm.reward("wallet_coins") },
        gameSession = gameSession, canPlay = canPlay, chooseHint = chooseHint,
        allowVideo = if (!state.settings.adsAllowed && BuildConfig.ADS_ENABLED) {
            { vm.setting(Setting.ADS_ALLOWED, true) }
        } else null,
    )
}

@Composable
internal fun RedesignDailyScreen(state: AppState, vm: GameViewModel, back: () -> Unit,
                                 play: () -> Unit, calendar: () -> Unit, trail: () -> Unit, streak: () -> Unit, campaignPlay: () -> Unit) {
    val snapshot = requireNotNull(state.snapshot)
    val world = snapshot.world
    val claimed = "gift:${world.effectiveDate}" in world.claims
    val rewards = state.economy.gifts
    val current = if (claimed) Math.floorMod(world.giftStep - 1, rewards.size) else world.giftStep.mod(rewards.size)
    val missions = tasks(world, world.effectiveDate, snapshot.completions.size == state.campaign?.levels?.size)
    val active = snapshot.sessions.values.any { it.mode == Mode.DAILY && !it.completed && !it.replay }
    val done = world.effectiveDate in world.dailyCompleted && !active
    DailyBoard(state, back, current, claimed, active, done,
        missions.sortedBy { when (it.id) { "levels" -> 0; "words" -> 1; else -> 2 } },
        vm::claimGift, play) { task ->
        when {
            task.progress >= task.target -> vm.claimTask(task.id)
            task.id == "levels" && task.target == 1 -> play()
            else -> campaignPlay()
        }
    }
}

@Composable
internal fun RedesignAchievementsScreen(state: AppState, vm: GameViewModel, back: () -> Unit) {
    val snapshot = requireNotNull(state.snapshot)
    val all = remember(snapshot.world, snapshot.completions.size) {
        achievements(snapshot.world, snapshot.completions.size)
    }
    AchievementsBoard(all, snapshot.world.claims, state.busy, state.settings.highContrast,
        back = back, claim = vm::claimAchievement)
}

@Composable
internal fun RedesignVictoryScreen(state: AppState, session: Session, next: () -> Unit, home: () -> Unit, video: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = home)
    val snapshot = requireNotNull(state.snapshot)
    val received = snapshot.world.adTickets.values.firstOrNull {
        it.resultId == session.id && it.placement == "win_extra" && it.status == "committed"
    }
    val reason = when {
        received != null -> null
        session.reward > state.economy.cap - (snapshot.profile?.coins ?: 0L) -> "Достигнут лимит кошелька"
        else -> adUnavailable(state, "win_extra", session.id)
    }
    var proceeding by remember(session.id) { mutableStateOf(false) }
    LaunchedEffect(proceeding) { if (proceeding) { kotlinx.coroutines.delay(750); proceeding = false } }
    VictoryBoard(
        session = session, extra = received?.reward, unavailable = reason,
        enabled = !state.busy && !proceeding, next = { proceeding = true; next() },
        home = home, video = video,
    )
}
