package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.plumsoftware.wordline.game.*
import kotlin.math.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LetterWheel(level: Level, session: Session, tapInput: Boolean, largeLetters: Boolean,
                enabled: Boolean, inputEpoch: Int, onSubmit: (String) -> Unit,
                onShuffle: () -> Unit, onDragging: (Boolean) -> Unit,
                modifier: Modifier = Modifier, onSelectionChange: (String) -> Unit = {}, guide: List<Int> = emptyList()) {
    var selected by remember(session.id,session.order,inputEpoch) { mutableStateOf(emptyList<Int>()) }
    var dragging by remember(session.id,session.order,inputEpoch) { mutableStateOf(false) }
    var pointerPosition by remember(session.id,session.order,inputEpoch) { mutableStateOf<Offset?>(null) }
    val currentSubmit by rememberUpdatedState(onSubmit)
    val currentDragging by rememberUpdatedState(onDragging)
    val currentEnabled by rememberUpdatedState(enabled)
    val density=LocalDensity.current
    val accessible=rememberTouchExplorationEnabled()
    val bigLayout=density.fontScale>1.15f
    val order=session.order
    fun tap(token: Int) {
        if(!enabled || dragging) return
        selected=if(selected.lastOrNull()==token) selected.dropLast(1) else if(token in selected) selected else selected+token
    }
    fun clear() { selected=emptyList();pointerPosition=null }
    val text=selected.joinToString("") { level.letters[it].toString() }
    LaunchedEffect(text) { onSelectionChange(text) }
    DisposableEffect(session.id,inputEpoch,session.order) {
        onDispose { currentDragging(false) }
    }
    BoxWithConstraints(modifier, contentAlignment=Alignment.Center) {
        val gridLayout=bigLayout || maxWidth<180.dp || maxHeight<180.dp
        val tapOnly=tapInput || accessible || gridLayout
        if(gridLayout) {
            val controlSpace=(with(density) { 48.sp.toDp() }+48.dp).coerceAtLeast(150.dp)
            Column(Modifier.fillMaxSize().padding(bottom=controlSpace).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                order.forEach { token ->
                    Token(level.letters[token],token,level.letters.size,token in selected || selected.isEmpty() && token in guide,enabled,
                        Modifier.padding(4.dp).size(with(density) { (if(largeLetters) 51.sp else 44.sp).toDp() }+20.dp),largeLetters,onClick={tap(token)})
                }
            }
            OutlinedButton(onClick=onShuffle,enabled=enabled && selected.isEmpty()) { Text("Перемешать") }
            }
        } else BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            val wheelSize = minOf(maxWidth, maxHeight)
            val texture = rememberWheelTexture(((session.levelId - 1) / 100).coerceIn(0, 9))
            val sizePx=with(density) { wheelSize.toPx() }
            val scale=wheelSize.value/230f
            val tokenSize = (wheelSize * when (order.size) {
                in 1..5 -> .256f
                6 -> .237f
                7 -> .206f
                else -> .19f
            }).coerceAtLeast(44.dp)
            val tokenPx=with(density) { tokenSize.toPx() }
            val radius = sizePx * .329f
            val centers=remember(order,sizePx) { order.indices.map { i ->
                val angle=2*PI*i/order.size-PI/2
                Point(sizePx/2+radius*cos(angle).toFloat(),sizePx/2+radius*sin(angle).toFloat())
            } }
            val hitRadius=minOf(with(density) { (29*scale).dp.coerceAtLeast(24.dp).toPx() },sizePx * sin(PI / order.size).toFloat()/3f)
            Box(Modifier.size(wheelSize).shadow(8.dp * scale, CircleShape)
                .clip(CircleShape).wheelFace(texture)
                .pointerInput(session.id,order,sizePx,tapOnly,inputEpoch,enabled) {
                    if(tapOnly || !enabled) return@pointerInput
                    try {
                        awaitEachGesture {
                            val down=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
                            val start=centers.indices.minByOrNull { i ->
                                val p=centers[i];(p.x-down.position.x).pow(2)+(p.y-down.position.y).pow(2)
                            } ?: return@awaitEachGesture
                            val center=centers[start]
                            if(hypot(center.x-down.position.x,center.y-down.position.y)>hitRadius) return@awaitEachGesture
                            val pointer=down.id
                            var previous=Point(down.position.x,down.position.y)
                            var path=listOf(order[start])
                            var active=false
                            var cancelled=false
                            while(true) {
                                val event=awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.filter { it.id!=pointer }.forEach { it.consume() }
                                val change=event.changes.firstOrNull { it.id==pointer } ?: break
                                if(change.isConsumed || !currentEnabled) {cancelled=true;break}
                                if(!active && (change.position-down.position).getDistance()>viewConfiguration.touchSlop) {
                                    active=true;dragging=true;currentDragging(true)
                                    selected=path
                                }
                                if(active) {
                                    val position=Point(change.position.x,change.position.y)
                                    crossedTokens(previous,position,centers,hitRadius).forEach { index -> path=appendToken(path,order[index]) }
                                    selected=path
                                    pointerPosition=change.position
                                    previous=position
                                    change.consume()
                                }
                                if(!change.pressed) {
                                    if(active && !cancelled && currentEnabled && path.size>=2)
                                        currentSubmit(path.joinToString("") { level.letters[it].toString() })
                                    break
                                }
                            }
                            if(active) selected=emptyList()
                            pointerPosition=null
                            dragging=false;currentDragging(false)
                        }
                    } finally { selected=emptyList();pointerPosition=null;dragging=false;currentDragging(false) }
                }) {
                val path = if (selected.isEmpty()) guide else selected
                val points = remember(centers, order, path) {
                    path.mapNotNull { token -> centers.getOrNull(order.indexOf(token))?.let { Offset(it.x, it.y) } }
                }
                Canvas(Modifier.matchParentSize()) {
                    // Long chords and the live tail stay behind the other chips.
                    for (i in 1 until points.size) goldLink(points[i - 1], points[i])
                    if (dragging && points.isNotEmpty()) pointerPosition?.let { goldLink(points.last(), it) }
                }
                order.forEachIndexed { index,token ->
                    val p=centers[index]
                    Token(level.letters[token],token,level.letters.size,token in selected || selected.isEmpty() && token in guide,enabled && !dragging,
                        Modifier.offset { IntOffset((p.x-tokenPx/2).roundToInt(),(p.y-tokenPx/2).roundToInt()) }.size(tokenSize),largeLetters,scale,onClick={tap(token)})
                }
                Canvas(Modifier.matchParentSize()) {
                    // Let the tips of the line sit on the illuminated rim without crossing the letters.
                    val edge = tokenPx * .405f
                    for (i in 1 until points.size) {
                        val a = points[i - 1]
                        val b = points[i]
                        val distance = (b - a).getDistance()
                        if (distance > 2 * edge) {
                            val direction = (b - a) / distance
                            val outer = minOf(tokenPx * .55f, distance / 2)
                            goldLink(a + direction * edge, a + direction * outer)
                            goldLink(b - direction * edge, b - direction * outer)
                        }
                    }
                }
                Box(Modifier.align(Alignment.Center).size(maxOf(48.dp, (49*scale).dp))
                    .clip(CircleShape).clickable(enabled = enabled && !dragging && selected.isEmpty(),
                        role = Role.Button, onClick = onShuffle)
                    .semantics { contentDescription = "Перемешать бесплатно" },
                    contentAlignment = Alignment.Center) {
                    ShuffleArrows(Modifier.size(wheelSize * .148f, wheelSize * .135f))
                }
            }
        }
        if(selected.isNotEmpty() && !dragging) {
            // Tap input has explicit submission; it never fires a word after each tap.
            if(gridLayout) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                PlaySurface(Modifier.fillMaxWidth().heightIn(min=48.dp),onClick={selected=selected.dropLast(1)},enabled=enabled) {
                    Text("Стереть",Modifier.padding(8.dp).semantics {customActions=listOf(CustomAccessibilityAction("Очистить") {clear();true})},color=PlayInk)
                }
                PlaySurface(Modifier.fillMaxWidth().heightIn(min=48.dp),onClick={if(text.length>=2) currentSubmit(text);clear()},enabled=enabled && text.length>=2) {
                    Text("Проверить",Modifier.padding(8.dp),color=PlayInk,fontWeight=FontWeight.Bold)
                }
            } else {
            Row(Modifier.align(Alignment.BottomCenter).offset(y=12.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                PlaySurface(Modifier.heightIn(min=48.dp),onClick={selected=selected.dropLast(1)},enabled=enabled) {
                    Text("Стереть",Modifier.padding(8.dp).semantics {customActions=listOf(CustomAccessibilityAction("Очистить") {clear();true})},color=PlayInk)
                }
                PlaySurface(Modifier.heightIn(min=48.dp),onClick={if(text.length>=2) currentSubmit(text);clear()},enabled=enabled && text.length>=2) {
                    Text("Проверить",Modifier.padding(8.dp),color=PlayInk,fontWeight=FontWeight.Bold)
                }
            }
            }
        }
    }
}

@Composable
internal fun rememberTouchExplorationEnabled(): Boolean {
    val context = LocalContext.current.applicationContext
    val manager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }
    var enabled by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { value ->
            enabled = value
        }
        manager.addTouchExplorationStateChangeListener(listener)
        enabled = manager.isTouchExplorationEnabled
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}
@Composable
private fun Token(letter: Char, token: Int, total: Int, selected: Boolean, enabled: Boolean,
                  modifier: Modifier, large: Boolean, scale: Float = 1f, onClick: () -> Unit) {
    val glow = if (selected) Modifier.drawBehind {
        val r = size.minDimension * .69f
        drawCircle(Brush.radialGradient(.5f to Color(0xFFFFAA00), .73f to Color(0xDAFFAC00),
            1f to Color.Transparent, center = center, radius = r), r)
    } else Modifier
    Box(modifier.then(glow).shadow(4.dp * scale, CircleShape).clip(CircleShape)
        .drawWithCache {
            val r = size.minDimension / 2
            val top = Offset(size.width / 2f, size.height / 2f - r * .045f)
            val face = Brush.verticalGradient(listOf(Color(0xFFFFFCF1), Color(0xFFFFEED5),
                Color(0xFFF9DCB2), Color(0xFFEAC290)))
            val edge = Brush.verticalGradient(if (selected)
                listOf(Color(0xFFFFFB78), Color(0xFFFFD000), Color(0xFFFF9200))
                else listOf(Color.White, Color(0xFFFFF0D8), Color(0xFFBB8148)))
            onDrawBehind {
                drawCircle(edge, r)
                drawCircle(face, r * .94f, top)
                drawCircle(Color(0xFFFFFCED), r * .918f, top, style = Stroke(r * .045f))
                if (selected) drawCircle(Color(0xFFFFD100), r * .875f, top, style = Stroke(r * .042f))
            }
        }
        .semantics {
            contentDescription = "Буква $letter, позиция ${token+1} из $total"
            this.selected = selected
        }
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        ReferenceText(letter.toString(), Modifier.fillMaxSize().padding(bottom = 2.dp * scale),
            (if (large) 48 else if (total >= 7) 34 else if (total == 6) 39 else 43) * scale,
            Color(0xFF032D19), maxLines = 1)
    }
}

private fun Modifier.wheelFace(texture: Brush?) = drawWithCache {
    val r = size.minDimension / 2
    val lip = Brush.verticalGradient(listOf(Color(0xFFBCFFF4), Color(0xFF24BEB7),
        Color(0xFF00635D), Color(0xFF002A2C)))
    val surface = Brush.radialGradient(0f to Color(0xFF009D9E), .7f to Color(0xFF007D7C),
        .95f to Color(0xFF006662), 1f to Color(0xFF023E42), radius = r)
    val highlight = Brush.verticalGradient(listOf(Color(0xCC87FFEE), Color(0x263AD4CE),
        Color(0x9900ADA9)))
    onDrawBehind {
        drawCircle(lip, r)
        drawCircle(surface, r * .975f, center - Offset(0f, r * .012f))
        if (texture != null) {
            scale(r / 162f, pivot = Offset.Zero) {
                drawCircle(texture, radius = 155f, center = Offset(162f, 160f), alpha = .6f)
            }
        }
        drawCircle(highlight, r * .951f, center - Offset(0f, r * .012f), style = Stroke(r * .022f))
    }
}

private fun DrawScope.goldLink(a: Offset, b: Offset) {
    val unit = size.minDimension / 324f
    fun stripe(width: Float, color: Color) {
        drawLine(color, a, b, unit * width, StrokeCap.Round)
    }
    stripe(18f, Color(0x50FFAA00))
    stripe(14f, Color(0xFFFFAD00))
    stripe(12f, Color(0xFFFFF5A8))
    stripe(9f, Color(0xFFFFDE05))
}

@Composable
private fun ShuffleArrows(modifier: Modifier) {
    Canvas(modifier) {
        scale(size.width / 48, size.height / 44, Offset.Zero) {
            val arrows = Path().apply {
                moveTo(3f, 9f); lineTo(9f, 9f); cubicTo(19f, 9f, 23f, 34f, 35f, 34f); lineTo(44f, 34f)
                moveTo(38f, 28f); lineTo(44f, 34f); lineTo(38f, 40f)
                moveTo(3f, 34f); lineTo(9f, 34f); cubicTo(18f, 34f, 23f, 9f, 35f, 9f); lineTo(44f, 9f)
                moveTo(38f, 3f); lineTo(44f, 9f); lineTo(38f, 15f)
            }
            val stroke = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(arrows, Color(0xFF003332), style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(arrows, Color(0xFFFFECCD), style = stroke)
        }
    }
}
