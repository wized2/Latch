package com.endroid.latch.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.endroid.latch.BuildConfig
import com.endroid.latch.R
import com.endroid.latch.data.ProfileStore
import com.endroid.latch.data.RuleStore
import com.endroid.latch.data.SettingsStore
import com.endroid.latch.data.ThemeMode
import com.endroid.latch.engine.Elevated
import com.endroid.latch.engine.LatchMonitorService
import com.endroid.latch.engine.PermRow
import com.endroid.latch.engine.PermissionStatus
import com.endroid.latch.engine.RuleEngine
import com.endroid.latch.engine.RuleLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ACCENTS = listOf(
    0xFF006A6AL to R.string.color_teal,
    0xFF1565C0L to R.string.color_blue,
    0xFF2E7D32L to R.string.color_green,
    0xFF6A1B9AL to R.string.color_purple,
    0xFFC62828L to R.string.color_red,
    0xFFEF6C00L to R.string.color_orange,
    0xFF00838FL to R.string.color_cyan,
    0xFF37474FL to R.string.color_blue_grey,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    onShowText: (String, String) -> Unit,
    onImported: () -> Unit,
    onThemeChanged: () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    var elevated by remember { mutableStateOf(settings.elevatedShell) }
    var preferShizuku by remember { mutableStateOf(settings.preferShizuku) }
    var plugin by remember { mutableStateOf(settings.pluginApiEnabled) }
    var logRuns by remember { mutableStateOf(settings.logRuns) }
    var debugWhy by remember { mutableStateOf(settings.debugWhy) }
    var themeMode by remember { mutableStateOf(settings.themeMode) }
    var seedColor by remember { mutableStateOf(settings.seedColor) }
    var amoledDark by remember { mutableStateOf(settings.amoledDark) }
    var hapticOnFire by remember { mutableStateOf(settings.hapticOnFire) }
    var paused by remember { mutableStateOf(settings.automationPaused) }
    var activeProfile by remember { mutableStateOf(settings.activeProfileId) }
    var importText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    val profiles = remember { ProfileStore(context).load() }

    // Re-checked every time the screen comes back from a system settings page.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    // su / Shizuku probes can block, so they run off the main thread.
    val perms by produceState<List<PermRow>>(emptyList(), tick) {
        value = withContext(Dispatchers.IO) { PermissionStatus.all(context) }
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val multiPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }

    fun open(action: String, ownPackage: Boolean = false) {
        val intent = Intent(action)
        if (ownPackage) intent.data = Uri.parse("package:${context.packageName}")
        // Some builds lack a page; fall back to the app's own details screen.
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                )
            }
        }
    }

    fun enablePerm(id: String) {
        when (id) {
            "notif" -> if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            "battery" -> open(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, ownPackage = true)
            "usage" -> open(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            "accessibility" -> open(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "write_settings" -> open(Settings.ACTION_MANAGE_WRITE_SETTINGS, ownPackage = true)
            "exact_alarm" -> if (Build.VERSION.SDK_INT >= 31) {
                open(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, ownPackage = true)
            }
            "dnd" -> open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            "bt" -> if (Build.VERSION.SDK_INT >= 31) multiPerm.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
            "location" -> multiPerm.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
            "shizuku" -> Elevated.requestShizukuPermission()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section(stringResource(R.string.section_background)) {
                val running = tick.let { LatchMonitorService.running }
                val needed = remember(tick) {
                    RuleStore(context).load().any { it.enabled && RuleLogic.needsMonitor(it) }
                }
                Text(
                    when {
                        running -> stringResource(R.string.monitor_running, settings.monitorHeals)
                        needed -> stringResource(R.string.monitor_stopped)
                        else -> stringResource(R.string.monitor_idle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.oem_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Section(stringResource(R.string.section_permissions)) {
                perms.forEach { row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(row.title, style = MaterialTheme.typography.titleSmall)
                            Text(row.detail, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when {
                            row.granted -> Text(stringResource(R.string.enabled),
                                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            row.id == "root" -> Text(stringResource(R.string.unavailable),
                                style = MaterialTheme.typography.labelLarge)
                            else -> OutlinedButton(onClick = { enablePerm(row.id) }) {
                                Text(stringResource(R.string.enable))
                            }
                        }
                    }
                }
            }

            Section(stringResource(R.string.section_automation)) {
                Dropdown(stringResource(R.string.active_profile), profiles.map { it.id }, activeProfile,
                    { profileName(context, it, profiles) }) {
                    activeProfile = it
                    settings.activeProfileId = it
                }
                SettingSwitch(stringResource(R.string.pause_automation), stringResource(R.string.pause_desc), paused) {
                    paused = it
                    settings.automationPaused = it
                }
                SettingSwitch(stringResource(R.string.haptic), stringResource(R.string.haptic_desc), hapticOnFire) {
                    hapticOnFire = it
                    settings.hapticOnFire = it
                }
                SettingSwitch(stringResource(R.string.prefer_shizuku), stringResource(R.string.prefer_shizuku_desc), preferShizuku) {
                    preferShizuku = it
                    settings.preferShizuku = it
                }
                SettingSwitch(stringResource(R.string.allow_root), stringResource(R.string.allow_root_desc), elevated) {
                    elevated = it
                    settings.elevatedShell = it
                }
                SettingSwitch(stringResource(R.string.plugin_api), stringResource(R.string.plugin_api_desc), plugin) {
                    plugin = it
                    settings.pluginApiEnabled = it
                }
                Text(stringResource(R.string.variables_help), style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.plugin_help) + "\ncom.endroid.latch.api.FIRE_TRIGGER (trigger=…)\n" +
                        "com.endroid.latch.api.RUN_RULE (rule_id=…)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Section(stringResource(R.string.section_appearance)) {
                Dropdown(stringResource(R.string.theme), ThemeMode.entries, themeMode, {
                    stringResource(
                        when (it) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        },
                    )
                }) {
                    themeMode = it
                    settings.themeMode = it
                    onThemeChanged()
                }
                SettingSwitch(stringResource(R.string.amoled), stringResource(R.string.amoled_desc), amoledDark) {
                    amoledDark = it
                    settings.amoledDark = it
                    onThemeChanged()
                }
                Text(stringResource(R.string.accent), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ACCENTS.forEach { (color, label) ->
                        FilterChip(
                            selected = seedColor == color,
                            onClick = {
                                seedColor = color
                                settings.seedColor = color
                                onThemeChanged()
                            },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.section_data)) {
                val exportTitle = stringResource(R.string.export_title)
                val runTitle = stringResource(R.string.view_run_log)
                val whyTitle = stringResource(R.string.view_why_log)
                val testTitle = stringResource(R.string.self_test_title)
                val empty = stringResource(R.string.log_empty)
                Button(
                    onClick = { onShowText(exportTitle, RuleStore(context).exportJson()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.export_rules)) }
                OutlinedButton(onClick = { showImport = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.import_rules))
                }
                SettingSwitch(stringResource(R.string.run_log_setting), stringResource(R.string.run_log_desc), logRuns) {
                    logRuns = it
                    settings.logRuns = it
                }
                OutlinedButton(
                    onClick = { onShowText(runTitle, settings.runLog.ifBlank { empty }) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(runTitle) }
                SettingSwitch(stringResource(R.string.why_log_setting), stringResource(R.string.why_log_desc), debugWhy) {
                    debugWhy = it
                    settings.debugWhy = it
                }
                OutlinedButton(
                    onClick = { onShowText(whyTitle, settings.whyLog.ifBlank { empty }) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(whyTitle) }
                OutlinedButton(
                    onClick = { onShowText(testTitle, RuleEngine.selfTest(context)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.self_test)) }
            }

            Text("Latch ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.footer), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showImport) {
        val importTitle = stringResource(R.string.import_title)
        val failed = stringResource(R.string.import_failed)
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text(importTitle) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    placeholder = { Text(stringResource(R.string.import_hint)) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val n = RuleStore(context).importJson(importText)
                        onImported()
                        showImport = false
                        onShowText(importTitle, context.getString(R.string.import_done, n))
                    }.onFailure {
                        onShowText(failed, it.message ?: failed)
                    }
                }) { Text(stringResource(R.string.import_button)) }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
