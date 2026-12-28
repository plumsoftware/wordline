package ru.plumsoftware.wordline.ui.game

import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import ru.plumsoftware.wordline.BuildConfig
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.data.Setting

// Decorative regions relative to the 506 × 1024 centre panel of the design sheet.
private enum class SettingsArt(val x: Int, val y: Int, val width: Int, val height: Int) {
    Music(35, 225, 92, 83),
    Sound(35, 321, 92, 83),
    Vibration(35, 418, 92, 84),
    Language(41, 543, 65, 66),
    Help(41, 643, 68, 66),
    Policy(43, 744, 74, 73)
}

@Composable
private fun SettingsDecoration(atlas: ImageBitmap?, art: SettingsArt, modifier: Modifier) {
    if (atlas == null) {
        Spacer(modifier)
        return
    }
    val sprite = remember(atlas, art) {
        BitmapPainter(atlas, IntOffset(517 + art.x, art.y), IntSize(art.width, art.height))
    }
    Image(sprite, null, modifier, contentScale = ContentScale.FillBounds)
}

@Composable
internal fun RedesignSettingsScreen(
    state: AppState, reminderDecision: (Boolean) -> Unit, back: () -> Unit,
    change: (Setting, Boolean) -> Unit, help: () -> Unit, privacy: () -> Unit,
    save: () -> Unit, about: () -> Unit, accessibility: () -> Unit,
) {
    val atlas = gameBitmap(R.drawable.settings_art_atlas)
    val settings = state.settings
    var language by rememberSaveable { mutableStateOf(false) }
    CompositionLocalProvider(LocalReferenceFont provides Redesign.homeFont) {
        Box(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val u = minOf(maxWidth / 506, (maxHeight / 1024).coerceAtLeast(maxWidth / 556))
                val width = u * 506
                val header = u * 193
                val panelHeight = u * 735
                Column(Modifier.fillMaxSize().padding(top = header).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(width).height(panelHeight)) {
                        SettingsPaper(Modifier.offset(u * 12, u * 2).size(u * 478, u * 685), u * 45, u)
                        fun slot(y: Int, h: Int, inset: Int = 24) =
                            Modifier.offset(u * inset, u * (y - 193)).size(u * (506 - 2 * inset), u * h)
                        val enabled = !state.busy
                        SettingsSwitchRow("Музыка", atlas, SettingsArt.Music, u, slot(218, 96, 26),
                            settings.music, enabled) { change(Setting.MUSIC, it) }
                        SettingsSwitchRow("Звуки", atlas, SettingsArt.Sound, u, slot(314, 96, 26),
                            settings.effects, enabled) { change(Setting.EFFECTS, it) }
                        SettingsSwitchRow("Вибрация", atlas, SettingsArt.Vibration, u, slot(410, 98, 26),
                            settings.vibration, enabled) { change(Setting.VIBRATION, it) }
                        SettingsLink("Язык", atlas, SettingsArt.Language, u, slot(531, 88)) { language = true }
                        SettingsLink("Помощь", atlas, SettingsArt.Help, u, slot(630, 90), help)
                        SettingsLink("Политика\nконфиденциальности", atlas, SettingsArt.Policy, u,
                            slot(732, 94), privacy)
                        SettingsPaper(Modifier.offset(u * 135, u * 661).size(u * 234, u * 55), u * 28, u) {
                            ReferenceText("Версия ${BuildConfig.VERSION_NAME}",
                                Modifier.fillMaxSize().padding(horizontal = u * 10), 28 * u.value,
                                Color(0xFF041D15), maxLines = 1)
                        }
                    }
                    Column(Modifier.width(width).padding(horizontal = u * 16).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PermissionSettings(settings.taskNotifications, state.busy, reminderDecision)
                        SettingsPaper(Modifier.fillMaxWidth().heightIn(min = 60.dp)
                            .toggleable(settings.adsAllowed, !state.busy, Role.Switch) { change(Setting.ADS_ALLOWED, it) },
                            22.dp, u) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                ReferenceText("Загрузка рекламы", Modifier.weight(1f), 20f)
                                SettingsSwitch(settings.adsAllowed, u)
                            }
                        }
                        listOf("Удобство" to accessibility, "Сохранение" to save, "Об игре" to about)
                            .forEach { (label, action) ->
                                RedesignButton(label, Modifier.fillMaxWidth(), cream = true, onClick = action)
                            }
                    }
                }
                SettingsHeader(atlas, u, Modifier.align(Alignment.TopCenter).size(width, header), back)
            }
        }
        if (language) {
            RedesignDialog("Язык", dismiss = { language = false }) {
                ReferenceText("Сейчас игра доступна только на русском языке.", size = 19f)
                RedesignButton("Понятно", Modifier.fillMaxWidth(), onClick = { language = false })
            }
        }
    }
}

@Composable
private fun SettingsHeader(atlas: ImageBitmap?, u: Dp, modifier: Modifier, back: () -> Unit) {
    val resources = LocalContext.current.resources
    val face = remember(resources) { resources.getFont(R.font.nunito_black) }
    val title = "Настройки"
    Box(modifier) {
        // Only the plaque belongs to the header. The sky behind Back is the full-screen sea.
        Canvas(Modifier.matchParentSize().semantics { heading(); contentDescription = title }) {
            scale(size.width / 506f, size.height / 193f, Offset.Zero) {
                val plaque = Path().apply {
                    moveTo(56f, 134f)
                    quadraticTo(56f, 103f, 91f, 108f)
                    quadraticTo(106f, 71f, 146f, 69f)
                    lineTo(174f, 49f)
                    lineTo(170f, 47f)
                    quadraticTo(186f, 31f, 219f, 37f)
                    lineTo(213f, 17f)
                    quadraticTo(231f, 17f, 243f, 24f)
                    quadraticTo(263f, 11f, 287f, 25f)
                    lineTo(310f, 22f)
                    lineTo(301f, 37f)
                    quadraticTo(322f, 36f, 334f, 49f)
                    lineTo(355f, 70f)
                    quadraticTo(395f, 72f, 411f, 108f)
                    cubicTo(464f, 100f, 459f, 184f, 384f, 170f)
                    cubicTo(300f, 152f, 211f, 151f, 120f, 170f)
                    quadraticTo(62f, 179f, 56f, 134f)
                    close()
                }
                drawPath(plaque, Brush.verticalGradient(listOf(Color(0xFFFFF1DC), Color(0xFFF9E1BC)), 55f, 159f))
                if (atlas != null) {
                    val lettering = Path().apply {
                        addRoundRect(RoundRect(124f, 82f, 384f, 143f, CornerRadius(10f)))
                    }
                    clipPath(plaque) {
                        clipPath(lettering, ClipOp.Difference) {
                            drawImage(atlas, srcOffset = IntOffset(517, 0), srcSize = IntSize(506, 193),
                                dstSize = IntSize(506, 193))
                        }
                    }
                }
                val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = face
                    color = 0xff041c14.toInt()
                    textSize = 53.7f
                    textScaleX = 252f / measureText(title)
                }
                val arc = android.graphics.Path().apply {
                    moveTo(128f, 135f)
                    quadTo(254f, 104f, 380f, 135f)
                }
                drawContext.canvas.nativeCanvas.drawTextOnPath(title, arc, 0f, 0f, ink)
            }
        }
        val target = maxOf(48.dp, u * 74)
        RoundBackButton(Modifier.offset(x = (u * 52 - target / 2).coerceAtLeast(0.dp),
            y = (u * 47 - target / 2).coerceAtLeast(0.dp)).size(target), u * 66, back)
    }
}

@Composable
private fun SettingsPaper(
    modifier: Modifier, radius: Dp, u: Dp, content: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier.shadow(u * 5, shape).clip(shape).background(Color(0xFFCD9B65))
        .padding(bottom = u * 3)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFF2DF), Color(0xFFFAE3C5))), shape)
        .border(u * 2, Color(0xFFFFFAF1), shape), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun SettingsSwitchRow(
    title: String, atlas: ImageBitmap?, art: SettingsArt, u: Dp, modifier: Modifier,
    checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit,
) {
    SettingsPaper(modifier.toggleable(checked, enabled, Role.Switch, onValueChange = change), u * 28, u) {
        Row(Modifier.fillMaxSize().padding(start = u * 9, end = u * 22),
            verticalAlignment = Alignment.CenterVertically) {
            SettingsDecoration(atlas, art, Modifier.size(u * art.width, u * art.height))
            SettingsLabel(title, Modifier.weight(1f).padding(start = u * 11), u)
            SettingsSwitch(checked, u)
        }
    }
}

@Composable
private fun SettingsSwitch(checked: Boolean, u: Dp) {
    val pill = RoundedCornerShape(50)
    val colors = if (checked) listOf(Color(0xFF59CD04), Color(0xFF189700), Color(0xFF006500))
        else listOf(Color(0xFFB0987D), Color(0xFF937B67), Color(0xFF77624F))
    Box(Modifier.size(u * 100, u * 52).shadow(u * 2, pill)
        .background(Brush.verticalGradient(colors), pill)
        .border(u * 1.6f, if (checked) Color(0xFF005615) else Color(0xFF73593B), pill)
        .padding(horizontal = u * 5)) {
        Box(Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
            .size(u * 44).shadow(u * 3, CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFAEF), Color(0xFFFAD9AF))), CircleShape)
            .border(u * 2, Color(0xFFFFFAF1), CircleShape))
    }
}

@Composable
private fun SettingsLink(
    title: String, atlas: ImageBitmap?, art: SettingsArt, u: Dp, modifier: Modifier, action: () -> Unit,
) {
    SettingsPaper(modifier.clickable(role = Role.Button, onClick = action), u * 27, u) {
        Row(Modifier.fillMaxSize().padding(start = u * 17, end = u * 21),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(u * 85)) {
                SettingsDecoration(atlas, art, Modifier.size(u * art.width, u * art.height))
            }
            SettingsLabel(title, Modifier.weight(1f).padding(end = u * 8), u)
            Canvas(Modifier.size(u * 20, u * 34)) {
                val arrow = Path().apply {
                    moveTo(size.width * .15f, size.height * .12f)
                    lineTo(size.width * .82f, size.height * .5f)
                    lineTo(size.width * .15f, size.height * .88f)
                }
                drawPath(arrow, Color(0xFF062C1F), style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = size.width * .35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun SettingsLabel(text: String, modifier: Modifier, u: Dp) {
    val twoLines = '\n' in text
    val size = (if (twoLines) 28 else 35) * u.value
    BasicText(text, modifier, maxLines = if (twoLines) 2 else 1,
        style = TextStyle(fontFamily = Redesign.homeFont, fontWeight = FontWeight.Black,
            lineHeight = 1.04.em, color = Color(0xFF031C13)),
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = size.coerceAtLeast(8f).sp))
}
