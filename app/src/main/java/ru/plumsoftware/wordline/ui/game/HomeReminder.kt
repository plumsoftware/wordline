package ru.plumsoftware.wordline.ui.game

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ru.plumsoftware.wordline.notifications.GameNotifications

@Composable
internal fun HomeReminder(busy: Boolean, decide: (Boolean) -> Unit, compact: Boolean = false, settingsEnabled: Boolean? = null) {
    val context = LocalContext.current
    fun allowed() = GameNotifications.canPost(context, GameNotifications.TASKS_CHANNEL)
    val openSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        decide(it && allowed())
    }
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        decide(allowed())
    }
    val ask = Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    val needsSettings = !ask && !allowed()
    val systemSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (settingsEnabled == true && !allowed()) decide(false)
    }
    val enable: () -> Unit = {
        when {
            ask -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            needsSettings -> settings.launch(openSettings)
            else -> decide(true)
        }
    }
    val action = if (needsSettings) "В настройки" else "Включить"
    PlaySurface(Modifier.fillMaxWidth(if (settingsEnabled == null) .94f else 1f).padding(vertical = 4.dp), 24.dp) {
        if (settingsEnabled != null) {
            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DailyArt(8, Modifier.size(46.dp))
                    ReferenceText("Уведомления о заданиях", Modifier.weight(1f), 18f, maxLines = 2)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlaySurface(Modifier.weight(1f).height(48.dp), 22.dp, Redesign.yellow,
                        enabled = !busy, onClick = { if (settingsEnabled) decide(false) else enable() }) {
                        ReferenceText(if (settingsEnabled) "Выключить" else action, size = 17f, maxLines = 1)
                    }
                    if (!needsSettings || settingsEnabled) {
                        PlaySurface(Modifier.weight(1.25f).height(48.dp), 22.dp, enabled = !busy,
                            onClick = { systemSettings.launch(openSettings) }) {
                            ReferenceText("Настройки Android", size = 15f, maxLines = 1)
                        }
                    }
                }
            }
        } else if (compact) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                DailyArt(8, Modifier.size(36.dp))
                ReferenceText("Напоминать о заданиях?", Modifier.weight(1f).height(48.dp), 15f, maxLines = 2)
                PlaySurface(Modifier.weight(.85f).height(48.dp), 22.dp, Redesign.yellow,
                    enabled = !busy, onClick = enable) { ReferenceText(action, size = 15f, maxLines = 1) }
                PlaySurface(Modifier.size(48.dp), 24.dp, enabled = !busy, description = "Не сейчас",
                    onClick = { decide(false) }) { ReferenceText("×", size = 25f) }
            }
        } else {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DailyArt(8, Modifier.size(44.dp))
                    ReferenceText("Напоминать о новых заданиях?", Modifier.weight(1f).height(44.dp),
                        17f, maxLines = 2)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlaySurface(Modifier.weight(1f).height(48.dp), 22.dp, enabled = !busy,
                        onClick = { decide(false) }) { ReferenceText("Не сейчас", size = 16f, maxLines = 1) }
                    PlaySurface(Modifier.weight(1.35f).height(48.dp), 22.dp, Redesign.yellow,
                        enabled = !busy, onClick = enable) { ReferenceText(action, size = 18f, maxLines = 1) }
                }
            }
        }
    }
}
