package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.blur
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.audio.AudioEngine
import ru.plumsoftware.wordline.game.*

@Composable
fun WordLineApp(vm: GameViewModel, openTasks: Boolean = false, consumeNotification: ()->Unit = {}) {
    ImmersiveGameScreen()
    val state by vm.state.collectAsStateWithLifecycle()
    val ad by vm.ads.state.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val context=LocalContext.current;val view=LocalView.current
    val audio=remember(context.applicationContext) {AudioEngine(context.applicationContext)}
    val latestSettings by rememberUpdatedState(state.settings)
    val owner=LocalLifecycleOwner.current
    var foreground by remember {mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver {_,event ->
            if(event==Lifecycle.Event.ON_RESUME) {foreground=true;vm.foreground()}
            if(event==Lifecycle.Event.ON_PAUSE) foreground=false
        }
        owner.lifecycle.addObserver(observer)
        onDispose {owner.lifecycle.removeObserver(observer);audio.release()}
    }
    LaunchedEffect(vm,audio) {vm.cues.collect {cue ->audio.play(cue);if(latestSettings.vibration) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)}}
    LaunchedEffect(state.settings.adsAllowed) {vm.ads.configure(state.settings.adsAllowed)}
    LaunchedEffect(foreground,state.loading) {if(foreground && !state.loading) while(true) {delay(60_000);vm.foreground()}}
    var showProgress by remember {mutableStateOf(false)}
    LaunchedEffect(state.busy) {showProgress=false;if(state.busy) {delay(150);showProgress=true}}
    val count=state.snapshot?.completions?.size ?: 0
    val background=state.settings.background.coerceIn(0,(count/100).coerceAtMost(9))
    val configuredTheme=state.settings.theme
    val theme=if(configuredTheme=="evening" && count<50 || configuredTheme=="forest" && count<100 || configuredTheme=="trail" && (state.snapshot?.world?.trailEvents?.size ?: 0)<30) "day" else configuredTheme
    var launchPresented by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(900)
        launchPresented = true
    }
    GameTheme(state.settings.highContrast,theme,reduceMotion=state.settings.reduceMotion) {
        PrepareHubArt()
        val initialSnapshot = state.snapshot
        if (!launchPresented || state.loading || state.campaign == null ||
            initialSnapshot?.profile == null || initialSnapshot.world.effectiveDate.isBlank()) {
            LaunchScreen(error = state.error, onRetry = vm::load, reduceMotion = state.settings.reduceMotion, highContrast = state.settings.highContrast)
            return@GameTheme
        }
        val nav=rememberNavController()
        val backStack by nav.currentBackStackEntryAsState()
        val route=backStack?.destination?.route.orEmpty()
        LaunchedEffect(openTasks,route,state.settings.onboardingCompleted) {
            if(openTasks && state.settings.onboardingCompleted && route !in setOf("","entry","welcome")) {
                if(route!="tasks") nav.navigate("tasks") {launchSingleTop=true}
                consumeNotification()
            }
        }
        val drawsOwnBackground = when (route) {
            "home", "welcome", "tasks", "worlds", "shop", "wallet", "settings", "freePlay",
            "achievements", "game/{id}", "result/{id}" -> true
            else -> false
        }
        Landscape(state.settings.highContrast, background, theme,
            animate = route in setOf("article/{kind}", "help", "debugAds", "extraPostcard/{id}"),
            drawScenery = !drawsOwnBackground || androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > 600) {
            var gameUnpaused by remember {mutableStateOf(true)}
            val adActive=ad.phase in setOf("loading","showing","committing","storageError")
            val audioActive=foreground && !adActive && state.filePhase !in setOf("reading","applying","preparing") && route!="save" && (route!="game/{id}" || gameUnpaused)
            LaunchedEffect(state.settings,audioActive) {audio.update(state.settings,audioActive)}
            val clockActive=route=="game/{id}" && gameUnpaused && foreground && !adActive && !state.busy
            LaunchedEffect(clockActive) {
                if(clockActive) {var pending=0L;try {while(true) {delay(1_000);pending+=1_000;if(pending>=5_000) {vm.activeTime(pending);pending=0}}} finally {if(pending>0) vm.activeTime(pending)}}
            }
            var generation by remember {mutableStateOf<String?>(null)}
            LaunchedEffect(state.snapshot?.world?.generation) {
                val current=state.snapshot?.world?.generation
                if(current!=null && current!="loading") {
                    if(generation!=null && current!=generation) nav.navigate("home") {popUpTo(nav.graph.id) {inclusive=true}}
                    vm.ads.profileChanged(current)
                    generation=current
                }
            }
            val soften = state.rewardOpening?.gift == true && ad.phase == "idle"
            Box(Modifier.fillMaxSize().then(if (soften) Modifier.blur(2.dp) else Modifier),
                contentAlignment = Alignment.TopCenter) {
                val campaign=state.campaign;val snapshot=state.snapshot
                if(campaign!=null && snapshot?.profile!=null && snapshot.world.effectiveDate.isNotBlank()) {
                    val game:(String)->Unit={id ->nav.navigate("game/$id") {launchSingleTop=true}}
                    fun campaignHint(hint: ShopHint) {
                        vm.start { id ->
                            game(id)
                            nav.currentBackStackEntry?.savedStateHandle?.set("shopHint", hint.name)
                        }
                    }
                    fun home() {nav.navigate("home") {popUpTo("home") {inclusive=true}}}
                    fun openHubDestination(target: String) {
                        if (nav.currentDestination?.route == target) return
                        // Home is the retained root. Restoring its saved stack can reopen a tab above it.
                        if (target == "home") {
                            if (!nav.popBackStack("home", inclusive = false, saveState = true)) home()
                            return
                        }
                        nav.navigate(target) {
                            if (target == "worlds" || target == "shop") {
                                popUpTo("home") { saveState = true }
                                restoreState = true
                            }
                            launchSingleTop=true
                        }
                    }
                    HubFrame(state,route,::openHubDestination,vm::markSeen) {navModifier ->
                        NavHost(navController=nav,startDestination="entry",modifier=navModifier,
                            enterTransition={androidx.compose.animation.EnterTransition.None},exitTransition={androidx.compose.animation.ExitTransition.None}) {
                            composable("entry") {LaunchedEffect(Unit) {nav.navigate(if(state.settings.onboardingCompleted) "home" else "welcome") {popUpTo("entry") {inclusive=true}}}}
                            composable("welcome") {WelcomeScreen(state.busy,onStart={vm.onboard(true) {id ->nav.navigate("home") {popUpTo("welcome") {inclusive=true}};if(id!=null) game(id)}},onSkip={vm.onboard(false) {nav.navigate("home") {popUpTo("welcome") {inclusive=true}}}},onPrivacy={nav.navigate("article/privacy")},highContrast=state.settings.highContrast)}
                            composable("home") {HomeScreen(state,reminderDecision=vm::reminderDecision,play={vm.start(navigate=game)},map={openHubDestination("worlds")},settings={nav.navigate("settings")},tasks={nav.navigate("tasks")},gift={nav.navigate("gift")},wallet={openHubDestination("shop")},collection={nav.navigate("collection")})}
                            composable("worlds") {WorldsScreen(state,play={level,replay ->vm.start(level,replay,game)},select={vm.appearance(it,"day")})}
                            composable("shop") { ShopScreen(state, vm, chooseHint = ::campaignHint) }
                            composable("freePlay") {FreePlayScreen(state,play={min,max -> vm.free(min,max,game)},back={nav.popBackStack()})}
                            composable("tasks") {RedesignDailyScreen(state,vm,back={nav.popBackStack()},
                                play={
                                    val active=snapshot.sessions.values.firstOrNull {it.mode==Mode.DAILY && !it.completed && !it.replay}
                                    if(active!=null) game(active.id) else vm.daily(snapshot.world.effectiveDate,game)
                                },calendar={nav.navigate("calendar")},trail={nav.navigate("trail")},streak={nav.navigate("streak")},
                                campaignPlay={vm.start(navigate=game)})}
                            composable("collection") {CollectionScreen(state,achievements={nav.navigate("achievements")},statistics={nav.navigate("statistics")},appearance={nav.navigate("appearance")},open={nav.navigate("postcard/$it")},openExtra={nav.navigate("extraPostcard/$it")},settings={nav.navigate("settings")},back={nav.popBackStack()})}
                            composable("map") {MapScreen(state,back={nav.popBackStack()},play={level,replay ->vm.start(level,replay,game)})}
                            composable("calendar") {CalendarScreen(state,back={nav.popBackStack()},play={vm.daily(it,game)})}
                            composable("gift") {GiftScreen(state,vm,back={nav.popBackStack()})}
                            composable("streak") {StreakScreen(state,vm,back={nav.popBackStack()})}
                            composable("trail") {TrailScreen(state,vm,back={nav.popBackStack()},play={if(snapshot.completions.size>=campaign.levels.size) nav.navigate("calendar") else vm.start(navigate=game)})}
                            composable("achievements") {RedesignAchievementsScreen(state,vm,back={nav.popBackStack()})}
                            composable("statistics") {StatisticsScreen(state,back={nav.popBackStack()})}
                            composable("appearance") {AppearanceScreen(state,vm,back={nav.popBackStack()})}
                            composable("postcard/{index}",arguments=listOf(navArgument("index") {type=NavType.IntType})) {entry ->
                                val index=requireNotNull(entry.arguments).getInt("index")
                                if(index in 0..9 && "location:$index" in snapshot.world.collectibles) {
                                    val key="${snapshot.world.generation}|collectible:location:$index"
                                    LaunchedEffect(key) {vm.markSeen(setOf(key))}
                                    PostcardScreen(state,index,vm,back={nav.popBackStack()})
                                }
                            }
                            composable("extraPostcard/{id}") {entry ->
                                val id=entry.arguments?.getString("id").orEmpty()
                                if(id in snapshot.world.collectibles) {
                                    val key="${snapshot.world.generation}|collectible:$id"
                                    LaunchedEffect(key) {vm.markSeen(setOf(key))}
                                    ExtraPostcardScreen(state,id,vm,back={nav.popBackStack()})
                                }
                            }
                            composable("unlock/{index}",arguments=listOf(navArgument("index") {type=NavType.IntType})) {entry ->
                                val index=requireNotNull(entry.arguments).getInt("index")
                                UnlockScreen(index) {vm.locationSeen(index) {nav.navigate("map") {popUpTo("home")}}}
                            }
                            composable("settings") {
                                RedesignSettingsScreen(
                                    state, reminderDecision = vm::reminderDecision, change = vm::setting,
                                    back = { nav.popBackStack() }, help = { nav.navigate("help") },
                                    privacy = { nav.navigate("article/privacy") }, save = { nav.navigate("save") },
                                    about = { nav.navigate("about") }, accessibility = { nav.navigate("accessibility") },
                                )
                            }
                            composable("accessibility") {AccessibilityScreen(state,vm,back={nav.popBackStack()})}
                            composable("save") {SaveScreen(state,vm,back={nav.popBackStack()})}
                            composable("about") {AboutScreen(back={nav.popBackStack()},article={nav.navigate("article/$it")},help={nav.navigate("help")},debug={nav.navigate("debugAds")},highContrast=state.settings.highContrast)}
                            if(ru.plumsoftware.wordline.BuildConfig.DEBUG) composable("debugAds") {DebugAdsScreen(state,ad,back={nav.popBackStack()})}
                            composable("article/{kind}") {entry ->ArticleScreen(entry.arguments?.getString("kind") ?: "privacy",back={nav.popBackStack()})}
                            composable("wallet") { wallet ->
                                val source = remember(wallet) {
                                    nav.previousBackStackEntry?.takeIf { it.destination.route == "game/{id}" }
                                }
                                val playing = source?.arguments?.getString("id")?.let(snapshot.sessions::get)
                                    ?.takeUnless { it.completed }
                                ShopScreen(state, vm, gameSession = playing, back = { nav.popBackStack() },
                                    chooseHint = { hint ->
                                        if (source != null && playing != null) {
                                            source.savedStateHandle["shopHint"] = hint.name
                                            nav.popBackStack()
                                        } else campaignHint(hint)
                                    })
                            }
                            composable("help") {HelpScreen(state.economy,back={nav.popBackStack()})}
                            composable("game/{id}",arguments=listOf(navArgument("id") {type=NavType.StringType})) {entry ->
                                val id=requireNotNull(entry.arguments?.getString("id"));val session=snapshot.sessions[id]
                                if(session!=null) {
                                    val enteredCompleted=remember(session.id) {session.completed}
                                    LaunchedEffect(session.completed,state.settings.reduceMotion) {
                                        if(session.completed) {
                                            if(!enteredCompleted && !state.settings.reduceMotion) {
                                                val letters=campaign.levelFor(session).slots.maxOfOrNull {it.word.length} ?: 1
                                                delay((300L+letters*70L).coerceAtMost(1600L))
                                            }
                                            nav.navigate("result/$id") {popUpTo("game/$id") {inclusive=true};launchSingleTop=true}
                                        }
                                    }
                                    val requestedHint by entry.savedStateHandle
                                        .getStateFlow<String?>("shopHint", null).collectAsStateWithLifecycle()
                                    GameScreen(state,session,
                                        shopHint = ShopHint.entries.firstOrNull { it.name == requestedHint },
                                        consumeShopHint = { entry.savedStateHandle.set<String?>("shopHint", null) },
                                        onBack={home()},onMap={if(session.mode==Mode.DAILY) nav.navigate("calendar") {popUpTo("home")} else nav.navigate("map") {popUpTo("home")}},
                                        onSubmit={vm.submit(id,it)},onShuffle={vm.shuffle(id)},onHint={kind,target ->vm.purchase(id,kind,target)},
                                        onActive={gameUnpaused=it},onVideo={kind,target->vm.rewardHint(id,kind,target)},online=online,changeSetting=vm::setting,adPhase=ad.phase,onClueRead=vm::dismissClue,restart={done ->vm.restart(id,done)})
                                } else Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {CircularProgressIndicator()}
                            }
                            composable("result/{id}",arguments=listOf(navArgument("id") {type=NavType.StringType})) {entry ->
                                val id=requireNotNull(entry.arguments?.getString("id"));val session=snapshot.sessions[id]
                                if(session!=null) RedesignVictoryScreen(state,session,next={
                                    if(session.mode==Mode.FREE) {
                                        val range=id.removePrefix("free-").split('-').take(2).mapNotNull {it.toIntOrNull()}
                                        if(range.size==2) vm.free(range[0],range[1]) {next ->nav.navigate("game/$next") {popUpTo("result/$id") {inclusive=true}}}
                                    } else if(session.mode==Mode.DAILY) nav.navigate("tasks") {popUpTo("home");launchSingleTop=true}
                                    else {
                                        val unlocked=(session.levelId/100).coerceAtMost(9)
                                        if(session.mode==Mode.CAMPAIGN && !session.replay && session.levelId%100==0 && unlocked !in snapshot.world.acknowledgedLocations) {
                                            vm.locationSeen(unlocked)
                                            nav.navigate("worlds") {popUpTo("home");launchSingleTop=true}
                                        } else vm.next(id) {next ->
                                            if(next!=null) nav.navigate("game/$next") {popUpTo("result/$id") {inclusive=true}} else home()
                                        }
                                    }
                                },home={home()},video={vm.reward("win_extra",id)})
                            }
                        }

                    }
                }
                if(showProgress) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
            if(state.error!=null && !state.loading && state.campaign!=null) AlertDialog(onDismissRequest=vm::clearError,title={Text("Действие не выполнено")},text={Text(state.error!!)},confirmButton={TextButton(onClick=vm::clearError) {Text("Понятно")}})
            if(state.snapshot?.world?.clockNotice==true && ad.phase=="idle" && state.error==null) AlertDialog(onDismissRequest={vm.clockNotice()},title={Text("Дата на устройстве изменилась")},text={Text("Календарь и дневные награды продолжатся с ${state.snapshot!!.world.effectiveDate}. Обычная игра доступна.")},confirmButton={TextButton(onClick={vm.clockNotice()}) {Text("Понятно")}})
            if(state.snapshot?.world?.dailyReport?.isNotEmpty()==true && state.snapshot?.world?.clockNotice!=true && route=="home" && ad.phase=="idle" && state.error==null) {
                DailyReportPanel(state.snapshot!!.world.dailyReport,state.busy,state.economy.cap,vm::dismissReport)
            }
            AdStatusPanel(ad,state,vm.ads::clear,vm.ads::retryRewarded,vm.ads::commitReward,vm.ads::loadingPresented)
            if(ad.phase=="idle") state.rewardOpening?.let {RewardOpeningPanel(it,vm::dismissRewardOpening)}
        }
    }
}
