package com.endroid.latch.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.endroid.latch.R
import com.endroid.latch.data.Rule
import com.endroid.latch.data.RuleStore
import com.endroid.latch.engine.AppWatchService
import com.endroid.latch.engine.RuleEngine
import kotlinx.coroutines.launch

private sealed class Screen {
    data object List : Screen()
    data class Edit(val rule: Rule?) : Screen()
    data object Settings : Screen()
}

@Composable
fun LatchApp(onThemeChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val store = remember { RuleStore(context) }
    var rules by remember { mutableStateOf(store.load()) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var dialogText by remember { mutableStateOf<String?>(null) }
    var dialogTitle by remember { mutableStateOf("") }

    fun reload() {
        rules = store.load()
        AppWatchService.refresh(context)
    }

    // Rules fire while Latch is in the background; show fresh counts when it comes back.
    LifecycleResumeEffect(Unit) {
        rules = store.load()
        onPauseOrDispose { }
    }
    BackHandler(enabled = screen != Screen.List) { screen = Screen.List }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        RuleEngine.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    when (val s = screen) {
        Screen.List -> RuleListScreen(
            store = store,
            rules = rules,
            reload = { reload() },
            onEdit = { screen = Screen.Edit(it) },
            onSettings = { screen = Screen.Settings },
        )
        is Screen.Edit -> EditRuleScreen(
            initial = s.rule,
            onBack = { screen = Screen.List },
            onSave = { store.upsert(it); reload(); screen = Screen.List },
        )
        Screen.Settings -> SettingsScreen(
            onBack = { screen = Screen.List },
            onShowText = { title, text -> dialogTitle = title; dialogText = text },
            onImported = { reload() },
            onThemeChanged = onThemeChanged,
        )
    }

    dialogText?.let { text ->
        AlertDialog(
            onDismissRequest = { dialogText = null },
            title = { Text(dialogTitle) },
            text = {
                OutlinedTextField(
                    value = text, onValueChange = {}, readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                )
            },
            confirmButton = { TextButton(onClick = { dialogText = null }) { Text(stringResource(R.string.close)) } },
            dismissButton = {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, dialogTitle)
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, context.getString(R.string.share))) }
                }) { Text(stringResource(R.string.share)) }
            },
        )
    }
}
