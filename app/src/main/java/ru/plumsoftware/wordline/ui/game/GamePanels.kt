package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.data.Setting
import ru.plumsoftware.wordline.game.*

@Composable
internal fun PausePanel(state: AppState, daily: Boolean, dismiss: ()->Unit, map: ()->Unit, change: (Setting,Boolean)->Unit) {
    ReferenceModal(dismiss,348f,bottom=false,widthFraction=296f/327f) {
        TitleCard("Пауза",frame(20,19,287,42),34*scale)
        ReferenceAction("Продолжить",frame(27,77,273,54),scale*.82f,onClick=dismiss)
        ReferenceAction(if(daily) "К календарю" else "На карту",frame(27,145,273,52),scale,cream=true,onClick=map)
        Box(frame(27,218,273,1).background(Color(0xFFDCD0B9)))
        listOf(Triple("Звук",R.drawable.game_ic_sound_on,Setting.EFFECTS),Triple("Вибрация",R.drawable.game_ic_vibration,Setting.VIBRATION)).forEachIndexed { index,(label,icon,setting) ->
            Row(frame(37,234+index*51,253,43),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(17.dp)) {
                Icon(painterResource(icon),null,Modifier.size((32*scale).dp),tint=PlayInk)
                Text(label,Modifier.weight(1f),color=PlayInk,fontSize=(20*scale).sp,fontWeight=FontWeight.Bold)
                ReferenceToggle(if(setting==Setting.EFFECTS) state.settings.effects else state.settings.vibration,!state.busy,
                    Modifier.size((59*scale).dp,(43*scale).dp).semantics {contentDescription=label}) {change(setting,it)}
            }
        }
    }
}

@Composable
internal fun ReferenceToggle(checked: Boolean, enabled: Boolean, modifier: Modifier, change: (Boolean)->Unit) {
    Box(modifier.toggleable(value=checked,enabled=enabled,role=Role.Switch,onValueChange=change),contentAlignment=Alignment.Center) {
        Box(Modifier.fillMaxWidth(.9f).height(30.dp).clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(if(checked) listOf(Color(0xFF28D65D),Color(0xFF00913B)) else listOf(Color(0xFFD4D4CE),Color(0xFFAAAFA8))))) {
            Box(Modifier.align(if(checked) Alignment.CenterEnd else Alignment.CenterStart).padding(horizontal=3.dp)
                .size(25.dp).shadow(2.dp,CircleShape).background(Brush.verticalGradient(listOf(Color.White,Cream)),CircleShape))
        }
    }
}

@Composable
internal fun ClueReadPanel(definition: String,dismiss: ()->Unit,oneTime: Boolean=true) {
    ReferenceModal(dismiss,400f,bottom=false,widthFraction=.92f,leaves=true,animateAppearance=true) {
        Column(Modifier.fillMaxSize().padding((22*scale).dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.item_open_book),null,Modifier.size((58*scale).dp))
            Spacer(Modifier.height((8*scale).dp))
            TitleCard("Подсказка",Modifier.fillMaxWidth().height(52.dp),29*scale)
            Spacer(Modifier.height((12*scale).dp))
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),contentAlignment=Alignment.Center) {
                Text(definition,color=PlayInk,fontSize=(23*scale).sp,lineHeight=(29*scale).sp,
                    fontWeight=FontWeight.Bold,textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                    modifier=Modifier.fillMaxWidth().semantics {liveRegion=LiveRegionMode.Polite})
            }
            Spacer(Modifier.height((12*scale).dp))
            if(oneTime) Text("После закрытия окна подсказка исчезнет.\nПрочитай её внимательно.",
                color=PlayInk.copy(alpha=.65f),fontSize=(14*scale).sp,lineHeight=(18*scale).sp,
                textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height((16*scale).dp))
            ReferenceAction("Понятно",Modifier.fillMaxWidth().height((55*scale).dp),scale,onClick=dismiss)
        }
    }
}

@Composable
internal fun HintPanel(state: AppState, level: Level, session: Session, kind: Hint, dismiss: ()->Unit,
                       confirm: (String)->Unit, video: ((String)->Unit)?,videoReceived: Boolean=false, quickLetter: Boolean=false) {
    val hub=LocalHubNavigation.current
    val coins=state.snapshot?.profile?.coins ?: 0
    val free=session.replay || session.mode==Mode.TUTORIAL && !session.tutorialLetterUsed && kind==Hint.LETTER
    val basePrice=if(free) 0L else when(kind) {Hint.LETTER->state.economy.letter;Hint.WORD->state.economy.word;Hint.CLUE->state.economy.clue}
    var stage by remember(kind, session.id) { mutableStateOf("offer") }
    val visible = remember(level, session.solved, session.revealed) { visibleCells(level, session) }
    val quick = quickLetter && kind == Hint.LETTER
    var choice by remember(kind, session.id, quick) { mutableStateOf<String?>(null) }
    val target = if (quick) level.cells.keys.firstOrNull { it.key !in visible }?.key else choice
    val price = if (kind == Hint.CLUE && target in session.clues) 0L else basePrice
    val videoReason = adUnavailable(state, "hint", session.id)
    val canWatch = video != null && videoReason == null && !state.busy && !videoReceived
    val forVideo = stage == "videoSelect"
    LaunchedEffect(coins) {
        if (stage == "insufficient" && coins >= price) stage = if (target == null) "offer" else "select"
    }
    when (stage) {
        "insufficient" -> InsufficientPanel(coins, price, dismiss,
            shop = { hub.go("wallet") }, video = if (video == null) null else ({ stage = "videoSelect" }),
            videoEnabled = canWatch, videoReceived = videoReceived, videoReason = videoReason)
        "offer" -> HintOfferSheet(kind, basePrice, !state.busy, video != null, canWatch, videoReceived, videoReason,
            pay = {
                stage = if (coins < basePrice && !(kind == Hint.CLUE && session.clues.isNotEmpty()))
                    "insufficient" else "select"
            }, watch = { stage = "videoSelect" }, dismiss = dismiss)
        else -> HintChoiceSheet(
            level, session, kind, visible, target, quick, price, forVideo,
            enabled = target != null && !state.busy && (!forVideo || canWatch),
            select = { choice = it },
            accept = {
                target?.let { id ->
                    when {
                        forVideo -> if (canWatch) video?.invoke(id)
                        coins < price -> stage = "insufficient"
                        else -> confirm(id)
                    }
                }
            },
            back = { stage = "offer" }, dismiss = dismiss,
        )
    }
}
