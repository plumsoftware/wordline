package ru.plumsoftware.wordline.ui.game

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ru.plumsoftware.wordline.notifications.GameNotifications

private data class AccessStatus(val name: String, val granted: Boolean, val network: Boolean)

private fun Context.hasAccess(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

// The installed manifest includes permissions contributed by WorkManager and messaging.
@Suppress("DEPRECATION")
private fun Context.installedPermissions(): List<AccessStatus> {
    val pm = packageManager
    val permissions = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS).requestedPermissions
    return permissions.orEmpty().distinct().filterNot {
        it == Manifest.permission.POST_NOTIFICATIONS || it.startsWith("$packageName.")
    }.map { permission ->
        val label = when (permission) {
            Manifest.permission.INTERNET -> "Доступ в интернет"
            Manifest.permission.ACCESS_NETWORK_STATE -> "Состояние сети"
            Manifest.permission.ACCESS_WIFI_STATE -> "Состояние Wi-Fi"
            Manifest.permission.VIBRATE -> "Вибрация"
            Manifest.permission.WAKE_LOCK -> "Фоновая работа"
            Manifest.permission.RECEIVE_BOOT_COMPLETED -> "Запуск после перезагрузки"
            "com.google.android.c2dm.permission.RECEIVE" -> "Получение push-сообщений"
            else -> try {
                pm.getPermissionInfo(permission, 0).loadLabel(pm).toString()
            } catch (_: PackageManager.NameNotFoundException) {
                permission.substringAfterLast('.')
            }
        }
        AccessStatus(label, hasAccess(permission),
            permission == Manifest.permission.INTERNET || permission == Manifest.permission.ACCESS_NETWORK_STATE)
    }
}

@Composable
internal fun PermissionSettings(reminders: Boolean, busy: Boolean, decide: (Boolean) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var revision by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var enableOnReturn by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val statuses = remember(context, revision) { context.installedPermissions() }
    val ask = Build.VERSION.SDK_INT >= 33 && !context.hasAccess(Manifest.permission.POST_NOTIFICATIONS)
    val allowed = !ask && NotificationManagerCompat.from(context).areNotificationsEnabled()
    val tasks = GameNotifications.canPost(context, GameNotifications.TASKS_CHANNEL)
    val news = GameNotifications.canPost(context, GameNotifications.NEWS_CHANNEL)
    fun finishRequest() {
        revision++
        if (enableOnReturn && GameNotifications.canPost(context, GameNotifications.TASKS_CHANNEL)) {
            decide(true)
        }
        enableOnReturn = false
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        finishRequest()
    }
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finishRequest()
    }
    fun openSettings(intent: Intent) {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        settings.launch(if (intent.resolveActivity(context.packageManager) != null) intent else details)
    }
    fun notifications(channel: String? = null) {
        if (ask && !asked) {
            asked = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = if (channel != null && allowed) {
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, channel)
            } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            openSettings(intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
    }

    GamePaper(Modifier.fillMaxWidth(), 26.dp, 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ReferenceText("Разрешения", Modifier.semantics { heading() }, 25f)
            AccessRow("Уведомления", allowed)
            AccessRow("Новые задания", tasks)
            AccessRow("Новости игры", news)
            RedesignButton(if (ask && !asked) "Разрешить уведомления" else "Настройки уведомлений",
                Modifier.fillMaxWidth(), enabled = !busy, onClick = { notifications() })
            val active = reminders && tasks
            RedesignButton(if (active) "Отключить напоминания" else "Напоминать о заданиях",
                Modifier.fillMaxWidth(), cream = true, enabled = !busy, onClick = {
                    when {
                        active -> decide(false)
                        tasks -> decide(true)
                        else -> {
                            enableOnReturn = true
                            notifications(GameNotifications.TASKS_CHANNEL)
                        }
                    }
                })
            statuses.filter { it.network || expanded }
                .forEach { AccessRow(it.name, it.granted) }
            RedesignButton(if (expanded) "Свернуть" else "Все разрешения",
                Modifier.fillMaxWidth(), cream = true, onClick = { expanded = !expanded })
            if (expanded) {
                RedesignButton("Настройки Android", Modifier.fillMaxWidth(), cream = true, onClick = {
                    openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")))
                })
            }
        }
    }
}

@Composable
private fun AccessRow(name: String, granted: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReferenceText(name, Modifier.weight(1f), 17f, maxLines = 2)
        ReferenceText(if (granted) "Разрешено" else "Запрещено", Modifier.width(100.dp), 16f,
            if (granted) androidx.compose.ui.graphics.Color(0xFF006339) else androidx.compose.ui.graphics.Color(0xFF963614),
            maxLines = 1)
    }
}
