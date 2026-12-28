package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.ads.AdsState

private val RewardPanelShape=object: Shape {
    override fun createOutline(size: Size,layoutDirection: LayoutDirection,density: Density): Outline {
        val w=size.width;val h=size.height
        return Outline.Generic(Path().apply {
            moveTo(0f,h*.17f);cubicTo(0f,0f,w*.28f,0f,w*.5f,0f)
            cubicTo(w*.72f,0f,w,0f,w,h*.17f);lineTo(w,h*.90f)
            quadraticTo(w,h,w*.86f,h);lineTo(w*.14f,h);quadraticTo(0f,h,0f,h*.90f);close()
        })
    }
}

@Composable
internal fun AdStatusPanel(ad: AdsState,state: AppState,clear: ()->Unit,retry: ()->Unit,commit: ()->Unit,
                           loadingPresented: (Long)->Unit = {}) {
    if(ad.phase in setOf("idle","showing")) return
    if (ad.phase == "hintReward") {
        VideoHintRewardDialog(ad.hint, ad.message, clear)
        return
    }
    if (ad.phase == "reward") {
        val after = ad.balanceAfter ?: state.snapshot?.profile?.coins ?: 0L
        VideoRewardDialog(ad.reward, ad.balanceBefore ?: (after - ad.reward).coerceAtLeast(0L), after, clear)
        return
    }
    if (ad.phase == "loading" || ad.phase == "committing") {
        VideoProgressDialog(ad, state.settings.reduceMotion, loadingPresented)
        return
    }
    val storageError = ad.phase == "storageError"
    val dismiss: () -> Unit = if (storageError) ({}) else clear
    val height = when (ad.phase) {
        "storageError" -> 323f
        "unavailable" -> 310f
        "incomplete" -> 389f
        else -> 390f
    }
    ReferenceModal(dismiss,height,bottom=false,widthFraction=297f/327f,screenReferenceHeight=650f,
        verticalOffsetFraction=if(ad.phase=="unavailable") -20f/650f else if(storageError) -10f/650f else 6f/650f,
        panelShape=if(storageError) null else RewardPanelShape,leaves=true) {
        when(ad.phase) {
            "storageError" -> {
                DocumentMark(frame(119,23,96,95),true)
                ReferenceText("Не удалось сохранить\nнаграду",frame(20,122,287,62),27*scale)
                ReferenceText("Просмотр учтён. Повторите сохранение.",frame(25,188,277,47),18*scale)
                VictoryButton("Повторить сохранение",false,frame(20,247,287,57),scale,true,commit,textSize=23f)
            }
            "unavailable" -> {
                Image(painterResource(R.drawable.item_cloud),null,frame(88,25,150,90))
                AccentRays(frame(207,13,45,57),false)
                ReferenceText("Сейчас нет видео",frame(20,128,287,38),30*scale,maxLines=1)
                val detail=if(ad.message.contains("лимит",true) || ad.message.contains("разреш",true) || ad.message.contains("сегодня",true) || ad.message.contains("версии",true) || ad.message.contains("уже",true)) ad.message else "Попробуй позже"
                ReferenceText(detail,frame(28,174,271,40),21*scale,weight=FontWeight.Medium)
                VictoryButton("Продолжить игру",false,frame(21,221,285,60),scale,true,clear,textSize=27f)
            }
            "incomplete" -> {
                Image(painterResource(R.drawable.item_video_clapper),null,frame(113,10,108,91))
                Box(frame(189,56,44,44).background(Brush.verticalGradient(listOf(Color(0xFFFF8390),Color(0xFFF52C4E))),CircleShape)
                    .border(1.dp,Color.White,CircleShape),contentAlignment=Alignment.Center) {
                    ReferenceText("×",Modifier.fillMaxSize(),39*scale,Color.White)
                }
                ReferenceText("Просмотр\nне завершён",frame(32,109,263,64),30*scale)
                ReferenceText("Бонус не получен",frame(30,182,267,29),20*scale,weight=FontWeight.Medium)
                VictoryButton("Продолжить игру",false,frame(21,220,285,60),scale,true,clear,textSize=27f)
                VictoryButton("Смотреть снова ·",true,frame(24,300,279,62),scale,true,retry,textSize=23f)
            }
        }
    }
}
