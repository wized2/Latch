package com.endroid.latch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.endroid.latch.R
import com.endroid.latch.data.ActionType
import com.endroid.latch.data.ProfileStore
import com.endroid.latch.data.RingerModeKind
import com.endroid.latch.data.RuleAction

@Composable
internal fun ActionEditor(
    index: Int,
    action: RuleAction,
    onChange: (RuleAction) -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.step, index + 1), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove))
                }
            }
            Dropdown(stringResource(R.string.action), ActionType.entries, action.type, { stringResource(it.labelRes) }) {
                if (it != action.type) onChange(action.copy(type = it, param = "", text = "", title = ""))
            }
            when (action.type) {
                ActionType.NOTIFY -> {
                    OutlinedTextField(action.title, { onChange(action.copy(title = it)) },
                        label = { Text(stringResource(R.string.notif_title)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(action.text, { onChange(action.copy(text = it)) },
                        label = { Text(stringResource(R.string.notif_body)) }, modifier = Modifier.fillMaxWidth())
                }
                ActionType.TOAST ->
                    OutlinedTextField(action.text, { onChange(action.copy(text = it)) },
                        label = { Text(stringResource(R.string.toast_message)) }, modifier = Modifier.fillMaxWidth())
                ActionType.CLIPBOARD ->
                    OutlinedTextField(action.text, { onChange(action.copy(text = it)) },
                        label = { Text(stringResource(R.string.text_to_copy)) }, modifier = Modifier.fillMaxWidth())
                ActionType.RINGER_MODE ->
                    Dropdown(stringResource(R.string.ringer_mode), RingerModeKind.entries, action.ringerMode, { ringerName(LocalContext.current, it) }) {
                        onChange(action.copy(ringerMode = it))
                    }
                ActionType.SET_BRIGHTNESS -> {
                    val v = action.param.toIntOrNull()?.coerceIn(1, 100) ?: 50
                    Text(stringResource(R.string.brightness_value, v), style = MaterialTheme.typography.labelLarge)
                    Slider(value = v.toFloat(),
                        onValueChange = { onChange(action.copy(param = it.toInt().coerceIn(1, 100).toString())) },
                        valueRange = 1f..100f, steps = 98)
                    Text(stringResource(R.string.needs_write_settings), style = MaterialTheme.typography.bodySmall)
                }
                ActionType.MEDIA_VOLUME, ActionType.ALARM_VOLUME, ActionType.RING_VOLUME -> {
                    val v = action.param.toIntOrNull()?.coerceIn(0, 100) ?: 50
                    val label = stringResource(action.type.labelRes)
                    Text(stringResource(R.string.volume_value, label, v), style = MaterialTheme.typography.labelLarge)
                    Slider(value = v.toFloat(),
                        onValueChange = { onChange(action.copy(param = it.toInt().coerceIn(0, 100).toString())) },
                        valueRange = 0f..100f, steps = 99)
                }
                ActionType.VIBRATE -> {
                    val v = action.param.toIntOrNull()?.coerceIn(50, 2000) ?: 200
                    Text(stringResource(R.string.vibration_value, v), style = MaterialTheme.typography.labelLarge)
                    Slider(value = v.toFloat(),
                        onValueChange = { onChange(action.copy(param = it.toInt().coerceIn(50, 2000).toString())) },
                        valueRange = 50f..2000f)
                }
                ActionType.WAIT_MS -> {
                    val v = action.param.toIntOrNull()?.coerceIn(0, 10000) ?: 500
                    Text(stringResource(R.string.wait_value, v), style = MaterialTheme.typography.labelLarge)
                    Slider(value = v.toFloat(),
                        onValueChange = { onChange(action.copy(param = it.toInt().coerceIn(0, 10000).toString())) },
                        valueRange = 0f..10000f)
                }
                ActionType.OPEN_APP ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.app_package)) },
                        placeholder = { Text("com.android.chrome") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.OPEN_URL ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.website_url)) },
                        placeholder = { Text("https://example.com") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.SHELL ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.shell_command)) },
                        placeholder = { Text("input keyevent 26") },
                        modifier = Modifier.fillMaxWidth())
                ActionType.FLASHLIGHT, ActionType.WIFI_ENABLE, ActionType.BLUETOOTH_ENABLE, ActionType.MOBILE_DATA,
                ActionType.AIRPLANE_MODE, ActionType.DND_MODE, ActionType.PAUSE_AUTOMATION ->
                    Dropdown(stringResource(R.string.toggle_state), listOf("on", "off"),
                        action.param.ifBlank { "on" }, { stringResource(if (it == "on") R.string.on else R.string.off) }) { onChange(action.copy(param = it)) }
                ActionType.PLUGIN_BROADCAST ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.broadcast_action)) },
                        placeholder = { Text("com.example.EVENT") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.FORCE_STOP ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.force_stop_label)) },
                        placeholder = { Text("com.other.app") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.SPEAK_TTS ->
                    OutlinedTextField(action.text, { onChange(action.copy(text = it)) },
                        label = { Text(stringResource(R.string.speak_label)) },
                        modifier = Modifier.fillMaxWidth())
                ActionType.OPEN_APP_SETTINGS ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.package_or_latch)) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.HTTP_GET ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.url_get)) },
                        placeholder = { Text("https://…") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.ENABLE_RULE, ActionType.DISABLE_RULE, ActionType.RUN_RULE ->
                    OutlinedTextField(action.param, { onChange(action.copy(param = it)) },
                        label = { Text(stringResource(R.string.other_rule)) },
                        supportingText = { Text(stringResource(R.string.other_rule_hint)) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                ActionType.SET_PROFILE -> {
                    val ctx = LocalContext.current
                    val profiles = remember { ProfileStore(ctx).load() }
                    Dropdown(stringResource(R.string.switch_profile), profiles.map { it.id }, action.param,
                        { id -> if (id.isBlank()) stringResource(R.string.choose) else profileName(ctx, id, profiles) }) {
                        onChange(action.copy(param = it))
                    }
                }
                ActionType.SCREEN_TIMEOUT -> {
                    val v = action.param.toIntOrNull()?.coerceIn(15, 600) ?: 60
                    Text(stringResource(R.string.timeout_value, v), style = MaterialTheme.typography.labelLarge)
                    Slider(value = v.toFloat(),
                        onValueChange = { onChange(action.copy(param = it.toInt().coerceIn(15, 600).toString())) },
                        valueRange = 15f..600f)
                    Text(stringResource(R.string.needs_write_settings), style = MaterialTheme.typography.bodySmall)
                }
                ActionType.SKIP_TO_NEXT, ActionType.MEDIA_PREV, ActionType.MEDIA_PLAY_PAUSE,
                ActionType.OPEN_SYSTEM_SETTINGS ->
                    Text(stringResource(R.string.no_options),
                        style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
