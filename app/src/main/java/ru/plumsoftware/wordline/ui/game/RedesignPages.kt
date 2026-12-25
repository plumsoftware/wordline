package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
    RedesignPage(state, "Миры") {
        val chapters = campaign.levels.groupBy { (it.id - 1) / 100 }
        chapters.forEach { (index, levels) ->
            val art = Redesign.world(index)
            val won = levels.count { it.id in snapshot.completions }
            val unlocked = index == 0 || levels.first().id - 1 in snapshot.completions
            val next = levels.firstOrNull { it.id !in snapshot.completions }
            PlaySurface(Modifier.fillMaxWidth().heightIn(min = 176.dp), 24.dp) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painterResource(art.hero), null, Modifier.weight(.43f).height(150.dp))
                    Column(Modifier.weight(.57f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReferenceText(art.title, size = 22f)
                        RedesignProgress(won, levels.size, Modifier.fillMaxWidth().height(26.dp))
                        if (unlocked) RedesignButton(if (next == null) "Повторить" else "Продолжить",
                            Modifier.fillMaxWidth(), enabled = !state.busy, onClick = {
                                play(next?.id ?: levels.first().id, next == null)
                            })
                        else {
                            Image(painterResource(R.drawable.redesign_ic_lock), "Мир закрыт", Modifier.size(28.dp).align(Alignment.CenterHorizontally))
                            ReferenceText("После уровня ${levels.first().id - 1}", size = 14f)
                        }
                        if (unlocked && currentWorldIndex(state) != index) {
                            androidx.compose.material3.TextButton(onClick = { select(index) }, enabled = !state.busy) {
                                Text("Выбрать оформление", color = Redesign.ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShopScreen(state: AppState, vm: GameViewModel, back: (() -> Unit)? = null) {
    val received = rememberRewardReceived(state, "wallet_coins")
    val unavailable = adUnavailable(state, "wallet_coins")
    RedesignPage(state, "Магазин", back) {
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.redesign_ic_chest), null, Modifier.size(110.dp))
                ReferenceText("Бесплатные монеты", size = 26f)
                ReferenceText("+${state.economy.rewarded}", size = 30f)
                ReferenceText("Награда за просмотр видео", size = 15f)
                RedesignButton(if (received) "Награда получена" else "Смотреть",
                    Modifier.fillMaxWidth(), enabled = unavailable == null && !state.busy && !received,
                    onClick = { vm.reward("wallet_coins") })
                if (unavailable != null) ReferenceText(unavailable, size = 15f)
                if (!state.settings.adsAllowed && BuildConfig.ADS_ENABLED) RedesignButton("Разрешить загрузку видео",
                    Modifier.fillMaxWidth(), cream = true, enabled = !state.busy,
                    onClick = { vm.setting(Setting.ADS_ALLOWED, true) })
            }
        }
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReferenceText("Играй и получай монеты", size = 24f)
                ReferenceText("Победа: +${state.economy.victory}\nКроссворд дня: +${state.economy.daily}\nСундук за дополнительные слова: +${state.economy.chest}", size = 17f)
                ReferenceText("Монеты также доступны за задания дня и достижения. Покупки за деньги в этой версии нет.", size = 15f)
            }
        }
    }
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
    RedesignPage(state, "Задания дня", back) {
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReferenceText("Ежедневная награда", size = 25f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(2) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) { column ->
                                    val day = row * 3 + column
                                    RewardDay(day, rewards.getOrNull(day), current, claimed,
                                        Modifier.weight(1f).height(76.dp))
                                }
                            }
                        }
                    }
                    RewardDay(6, rewards.getOrNull(6), current, claimed, Modifier.weight(1.3f).height(158.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(32.dp))
                    ReferenceText("${rewards[current]}", size = 29f)
                }
                RedesignButton(if (claimed) "Получено" else "Забрать", Modifier.fillMaxWidth(),
                    enabled = !claimed && !state.busy, onClick = vm::claimGift)
                if (claimed) ReferenceText("Следующая награда завтра", size = 14f)
            }
        }
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReferenceText("Ежедневные задания", Modifier.fillMaxWidth(), 25f)
                missions.sortedBy { when (it.id) { "levels" -> 0; "words" -> 1; else -> 2 } }.forEach { task ->
                    val got = "task:${world.effectiveDate}:${task.id}" in world.claims
                    val ready = task.progress >= task.target
                    PlaySurface(Modifier.fillMaxWidth().heightIn(min = 84.dp), 20.dp,
                        enabled = !state.busy, onClick = if (ready && !got) ({ vm.claimTask(task.id) }) else if (!ready) (if(task.id == "levels" && task.target == 1) play else campaignPlay) else null) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(painterResource(when(task.id) {
                                "levels" -> R.drawable.redesign_ic_trophy
                                "words" -> R.drawable.redesign_ic_hint_letter
                                else -> R.drawable.redesign_ic_extra_words
                            }), null, Modifier.size(38.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReferenceText(task.title, Modifier.fillMaxWidth(), 18f, align = androidx.compose.ui.text.style.TextAlign.Left)
                                RedesignProgress(task.progress.coerceAtMost(task.target), task.target,
                                    Modifier.fillMaxWidth().height(24.dp))
                            }
                            if (got) ReferenceCheck(Modifier.size(30.dp))
                            else if (ready) RedesignButton("+${task.reward}", enabled = !state.busy, onClick = { vm.claimTask(task.id) })
                            else ReferenceText("›", size = 30f)
                        }
                    }
                }
                val active = snapshot.sessions.values.firstOrNull { it.mode == Mode.DAILY && !it.completed && !it.replay }
                val done = world.effectiveDate in world.dailyCompleted && active == null
                PlaySurface(Modifier.fillMaxWidth().heightIn(min = 84.dp), 20.dp) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(painterResource(R.drawable.redesign_ic_daily_tasks), null, Modifier.size(38.dp))
                        ReferenceText("Кроссворд дня", Modifier.weight(1f), 20f)
                        if (done) ReferenceCheck(Modifier.size(30.dp))
                        else RedesignButton(if (active != null) "Продолжить" else "Играть", enabled = !state.busy, onClick = play)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Календарь" to calendar, "Серия" to streak, "Тропа" to trail).forEach { (label, action) ->
                RedesignButton(label, Modifier.weight(1f), cream = true, onClick = action)
            }
        }
    }
}

@Composable
private fun RewardDay(day: Int, reward: Long?, current: Int, claimed: Boolean, modifier: Modifier) {
    val got = day < current || day == current && claimed
    PlaySurface(modifier, 16.dp, colors = if (day == current && !claimed) Redesign.yellow else Redesign.cream,
        description = "День ${day + 1}, ${reward ?: 0} монет. ${if(got) "Получено" else if(day == current) "Сегодня" else "Впереди"}") {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ReferenceText("День ${day + 1}", size = 14f)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(painterResource(if (day == 6) R.drawable.redesign_ic_chest else R.drawable.redesign_ic_coin),
                    null, Modifier.fillMaxSize())
                if (got) ReferenceCheck(Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
    }
}

@Composable
internal fun RedesignAchievementsScreen(state: AppState, vm: GameViewModel, back: () -> Unit) {
    val snapshot = requireNotNull(state.snapshot)
    val all = achievements(snapshot.world, snapshot.completions.size)
    val got = all.count { "achievement:${it.id}" in snapshot.world.claims }
    RedesignPage(state, "Достижения", back) {
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.redesign_ic_trophy), null, Modifier.size(92.dp))
                RedesignProgress(got, all.size, Modifier.fillMaxWidth(.8f).height(28.dp))
            }
        }
        all.sortedBy { if ("achievement:${it.id}" in snapshot.world.claims) 2 else if (it.progress >= it.target) 0 else 1 }.forEach { item ->
            val claimed = "achievement:${item.id}" in snapshot.world.claims
            PlaySurface(Modifier.fillMaxWidth(), 22.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painterResource(R.drawable.redesign_ic_trophy), null, Modifier.size(36.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReferenceText(item.title, size = 21f)
                        ReferenceText(item.requirement, size = 14f)
                        RedesignProgress(item.progress.coerceAtMost(item.target), item.target, Modifier.fillMaxWidth().height(24.dp))
                    }
                    if (claimed) ReferenceCheck(Modifier.size(28.dp))
                    else if (item.progress >= item.target) RedesignButton("+${item.reward}", enabled = !state.busy,
                        onClick = { vm.claimAchievement(item.id) })
                }
            }
        }
    }
}

@Composable
internal fun FreePlayScreen(state: AppState, play: (Int, Int) -> Unit, back: () -> Unit) {
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val options = listOf(Triple("Лёгкая", 3, 4), Triple("Средняя", 5, 6), Triple("Сложная", 7, 7))
    val completed = state.snapshot?.completions?.keys.orEmpty()
    fun available(index: Int): Boolean {
        val option = options[index]
        return state.campaign?.levels?.any { it.id in completed && it.letters.size in option.second..option.third } == true
    }
    RedesignPage(state, "Свободная игра", back) {
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(painterResource(R.drawable.redesign_ic_shuffle), null, Modifier.size(66.dp).align(Alignment.CenterHorizontally))
                ReferenceText("Играй в своём ритме", Modifier.fillMaxWidth(), 26f)
                ReferenceText("Случайные кроссворды из пройденных уровней. Без наград, с бесплатными подсказками. Прогресс путешествия сохраняется отдельно.", size = 17f)
                options.forEachIndexed { index, (title, min, max) ->
                    val enabled = available(index)
                    PlaySurface(Modifier.fillMaxWidth().heightIn(min = 88.dp), 20.dp,
                        colors = if (index == selected && enabled) Redesign.yellow else Redesign.cream,
                        enabled = enabled, onClick = { selected = index }, description = "$title. ${if(enabled) "Доступно" else "Сначала пройди такой уровень"}") {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                ReferenceText(title, size = 24f)
                                ReferenceText(if (min == max) "$min букв" else "$min–$max букв", size = 16f)
                                if (!enabled) ReferenceText("Откроется после прохождения такого уровня", size = 13f)
                            }
                            if (index == selected && enabled) ReferenceCheck(Modifier.size(30.dp))
                            else if (!enabled) Image(painterResource(R.drawable.redesign_ic_lock), null, Modifier.size(26.dp))
                        }
                    }
                }
                RedesignButton("Начать игру", Modifier.fillMaxWidth(), enabled = available(selected) && !state.busy,
                    onClick = { val option = options[selected]; play(option.second, option.third) })
            }
        }
    }
}

@Composable
internal fun RedesignSettingsScreen(state: AppState, back: () -> Unit, change: (Setting, Boolean) -> Unit,
                                    help: () -> Unit, save: () -> Unit, about: () -> Unit, accessibility: () -> Unit) {
    var notifications by remember { mutableStateOf(false) }
    RedesignPage(state, "Настройки", back) {
        PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(Triple("Музыка", Setting.MUSIC, state.settings.music),
                    Triple("Звуки", Setting.EFFECTS, state.settings.effects),
                    Triple("Вибрация", Setting.VIBRATION, state.settings.vibration)).forEach { (label, setting, enabled) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                        ReferenceText(label, Modifier.weight(1f), 23f, align = androidx.compose.ui.text.style.TextAlign.Left)
                        ReferenceToggle(enabled, !state.busy, Modifier.size(64.dp, 48.dp)
                            .then(Modifier.semantics { contentDescription = label })) { change(setting, it) }
                    }
                }
                RedesignButton(if (state.settings.adsAllowed) "Загрузка рекламы включена" else "Загрузка рекламы выключена",
                    Modifier.fillMaxWidth(), cream = true, enabled = !state.busy,
                    onClick = { change(Setting.ADS_ALLOWED, !state.settings.adsAllowed) })
            }
        }
        listOf("Удобство" to accessibility, "Сохранение" to save, "Помощь" to help,
            "Уведомления" to { notifications = true }, "Об игре и конфиденциальность" to about).forEach { (title, action) ->
            RedesignButton(title, Modifier.fillMaxWidth(), cream = true, onClick = action)
        }
        ReferenceText("Версия ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth(), 15f, Redesign.onGreen)
    }
    if (notifications) NotificationPreferences(state, change) { notifications = false }
}

@Composable
internal fun RedesignVictoryScreen(state: AppState, session: Session, next: () -> Unit, home: () -> Unit, video: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = home)
    val videoReceived = state.snapshot?.world?.adTickets?.values?.any {
        it.resultId == session.id && it.placement == "win_extra" && it.status == "committed"
    } == true
    val reason = adUnavailable(state, "win_extra", session.id)
    var proceeding by remember(session.id) { mutableStateOf(false) }
    LaunchedEffect(proceeding) { if (proceeding) { kotlinx.coroutines.delay(750); proceeding = false } }
    Box(Modifier.fillMaxSize()) {
        WorldBackdrop(state, Modifier.fillMaxSize(), ((session.levelId - 1) / 100).coerceIn(0, 9))
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            ReferenceTitle("Уровень пройден!", Modifier.fillMaxWidth().height(80.dp), 1f, 29f)
            Image(painterResource(R.drawable.redesign_ic_chest), null, Modifier.size(180.dp))
            PlaySurface(Modifier.fillMaxWidth(), 24.dp) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ReferenceText(when (session.mode) {
                        Mode.FREE -> "Свободная игра"
                        Mode.DAILY -> "Кроссворд за ${session.dateKey}"
                        Mode.TUTORIAL -> "Обучение завершено"
                        else -> "Уровень ${session.levelId}"
                    }, size = 25f)
                    StarRating(session.stars)
                    if (!session.replay && session.mode != Mode.TUTORIAL) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.redesign_ic_coin), null, Modifier.size(42.dp))
                            ReferenceText("+${session.reward}", size = 35f)
                        }
                        ReferenceText("Награда уже зачислена", size = 14f)
                    } else ReferenceText(if (session.mode == Mode.FREE) "Тренировка без наград" else "Без повторного начисления монет", size = 15f)
                }
            }
            RedesignButton(if (session.mode == Mode.DAILY) "К заданиям дня" else "Дальше", Modifier.fillMaxWidth(),
                enabled = !state.busy && !proceeding, onClick = { proceeding = true; next() })
            if (!session.replay && session.mode != Mode.TUTORIAL) {
                RedesignButton(if (videoReceived) "Получено" else "+${state.economy.winExtra} за видео",
                    Modifier.fillMaxWidth(), cream = true, enabled = reason == null && !state.busy && !videoReceived,
                    onClick = video)
                if (reason != null && !videoReceived) ReferenceText(reason, size = 14f, color = Redesign.onGreen)
            }
            RedesignButton("На главную", Modifier.fillMaxWidth(), cream = true, onClick = home)
        }
    }
}
