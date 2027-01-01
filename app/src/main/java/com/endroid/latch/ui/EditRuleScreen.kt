package com.endroid.latch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.endroid.latch.R
import com.endroid.latch.data.ActionType
import com.endroid.latch.data.ConditionType
import com.endroid.latch.data.ProfileStore
import com.endroid.latch.data.Rule
import com.endroid.latch.data.RuleAction
import com.endroid.latch.data.TriggerType
import com.endroid.latch.engine.RuleLogic
import com.endroid.latch.engine.WifiHelper
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditRuleScreen(initial: Rule?, onBack: () -> Unit, onSave: (Rule) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var trigger by remember { mutableStateOf(initial?.trigger ?: TriggerType.BATTERY_BELOW) }
    var value by remember { mutableIntStateOf(initial?.triggerValue ?: 20) }
    var value2 by remember { mutableIntStateOf(initial?.triggerValue2 ?: 0) }
    var triggerParam by remember { mutableStateOf(initial?.triggerParam ?: "") }
    var condition by remember { mutableStateOf(initial?.condition ?: ConditionType.NONE) }
    var conditionValue by remember { mutableIntStateOf(initial?.conditionValue ?: 20) }
    var cooldown by remember { mutableIntStateOf(initial?.cooldownSec ?: 0) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var tag by remember { mutableStateOf(initial?.tag ?: "") }
    var profileId by remember { mutableStateOf(initial?.profileId ?: "default") }
    var condition2 by remember { mutableStateOf(initial?.condition2 ?: ConditionType.NONE) }
    var conditionMode by remember { mutableStateOf(initial?.conditionMode ?: "AND") }
    var actions by remember {
        mutableStateOf(initial?.actions?.ifEmpty { listOf(RuleAction(ActionType.NOTIFY)) }
            ?: listOf(RuleAction(ActionType.NOTIFY)))
    }

    val valid = trigger != TriggerType.TIME_WINDOW || RuleLogic.isClockTime(triggerParam)
    fun save() {
        onSave(
            Rule(
                id = initial?.id ?: UUID.randomUUID().toString(),
                name = name.ifBlank { context.getString(trigger.labelRes) },
                enabled = initial?.enabled ?: true,
                trigger = trigger, triggerValue = value, triggerValue2 = value2,
                triggerParam = triggerParam,
                condition = condition, conditionValue = conditionValue,
                actions = actions, cooldownSec = cooldown, notes = notes, tag = tag,
                profileId = profileId, conditionMode = conditionMode, condition2 = condition2,
                lastFiredMs = initial?.lastFiredMs ?: 0L,
                fireCount = initial?.fireCount ?: 0,
            ),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (initial == null) R.string.new_rule else R.string.edit_rule)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        bottomBar = {
            // Always reachable, however long the rule is.
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { save() },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(stringResource(R.string.save_rule)) }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true)

            Section(stringResource(R.string.section_when)) {
                Dropdown(stringResource(R.string.trigger), TriggerType.entries, trigger, { stringResource(it.labelRes) }) { picked ->
                if (picked != trigger) {
                    trigger = picked
                    // Reset the trigger fields so values typed for another trigger do not leak
                    // (e.g. a battery 20 becoming a day mask that fires at midnight).
                    triggerParam = ""
                    when (picked) {
                        TriggerType.BATTERY_BELOW -> { value = 20; value2 = 0 }
                        TriggerType.BATTERY_ABOVE -> { value = 80; value2 = 0 }
                        TriggerType.TIME_DAILY -> { value = 8; value2 = 0 }
                        TriggerType.TIME_WINDOW -> { value = 22; value2 = 0; triggerParam = "06:00" }
                        TriggerType.DAY_OF_WEEK -> { value = 0b0111110; value2 = 8 * 60 }
                        else -> { value = 0; value2 = 0 }
                    }
                }
                }
                when (trigger) {
                    TriggerType.BATTERY_BELOW, TriggerType.BATTERY_ABOVE -> {
                        Text(stringResource(R.string.threshold, value), style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { value = it.toInt().coerceIn(1, 100) },
                            valueRange = 1f..100f,
                            steps = 98,
                        )
                    }
                    TriggerType.TIME_DAILY -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IntField(stringResource(R.string.hour), value, Modifier.weight(1f)) { value = it.coerceIn(0, 23) }
                        IntField(stringResource(R.string.minute), value2, Modifier.weight(1f)) { value2 = it.coerceIn(0, 59) }
                    }
                    TriggerType.TIME_WINDOW -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IntField(stringResource(R.string.start_hour), value, Modifier.weight(1f)) { value = it.coerceIn(0, 23) }
                            IntField(stringResource(R.string.start_minute), value2, Modifier.weight(1f)) { value2 = it.coerceIn(0, 59) }
                        }
                        OutlinedTextField(triggerParam, { triggerParam = it },
                            label = { Text(stringResource(R.string.end_time)) }, placeholder = { Text("22:00") },
                            isError = !RuleLogic.isClockTime(triggerParam),
                            supportingText = { if (!RuleLogic.isClockTime(triggerParam)) Text(stringResource(R.string.clock_error)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    TriggerType.WIFI_SSID -> {
                        val ctx = LocalContext.current
                        val ssids = remember { WifiHelper.knownSsids(ctx) }
                        if (ssids.isNotEmpty()) {
                            Dropdown(stringResource(R.string.wifi_network), ssids, triggerParam.ifBlank { ssids.first() }, { it }) {
                                triggerParam = it
                            }
                        }
                        OutlinedTextField(
                            triggerParam, { triggerParam = it },
                            label = { Text(stringResource(R.string.ssid_label)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                        )
                        if (!WifiHelper.hasLocation(ctx)) {
                            Text(
                                stringResource(R.string.ssid_location),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TriggerType.APP_OPENED, TriggerType.CUSTOM_BROADCAST, TriggerType.PACKAGE_ADDED, TriggerType.PACKAGE_REMOVED,
                    TriggerType.BLUETOOTH_CONNECTED, TriggerType.BLUETOOTH_DISCONNECTED ->
                        OutlinedTextField(triggerParam, { triggerParam = it },
                            label = {
                                Text(when (trigger) {
                                        TriggerType.APP_OPENED -> stringResource(R.string.app_package)
                                        TriggerType.PACKAGE_ADDED, TriggerType.PACKAGE_REMOVED -> stringResource(R.string.package_filter)
                                        TriggerType.BLUETOOTH_CONNECTED, TriggerType.BLUETOOTH_DISCONNECTED -> stringResource(R.string.bt_filter)
                                        else -> stringResource(R.string.broadcast_action)
                                    })
                            },
                            modifier = Modifier.fillMaxWidth(), singleLine = true)
                    TriggerType.DAY_OF_WEEK -> {
                        Text(dayNames(LocalContext.current, value), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Calendar bit order: Sun = bit 0 … Sat = bit 6; shown Monday first.
                            DayOfWeek.entries.forEach { day ->
                                val bit = day.value % 7
                                FilterChip(
                                    selected = (value shr bit) and 1 == 1,
                                    onClick = { value = value xor (1 shl bit) },
                                    label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IntField(stringResource(R.string.hour), (value2.coerceAtLeast(0)) / 60, Modifier.weight(1f)) {
                                value2 = it.coerceIn(0, 23) * 60 + value2.coerceAtLeast(0) % 60
                            }
                            IntField(stringResource(R.string.minute), (value2.coerceAtLeast(0)) % 60, Modifier.weight(1f)) {
                                value2 = value2.coerceAtLeast(0) / 60 * 60 + it.coerceIn(0, 59)
                            }
                        }
                    }
                    else -> Unit
                }
            }

            Section(stringResource(R.string.section_if)) {
                val profiles = remember { ProfileStore(context).load() }
                val profileChoices = remember(profileId) { (listOf("default") + profiles.map { it.id } + profileId).distinct() }
                Dropdown(stringResource(R.string.profile), profileChoices, profileId,
                    { profileName(context, it, profiles) }) { profileId = it }
                Dropdown(stringResource(R.string.condition_a), ConditionType.entries, condition,
                    { stringResource(it.labelRes) }) { condition = it }
                if (condition != ConditionType.NONE || condition2 != ConditionType.NONE) {
                    Dropdown(stringResource(R.string.condition_b), ConditionType.entries, condition2,
                        { stringResource(it.labelRes) }) { condition2 = it }
                }
                if (condition2 != ConditionType.NONE) {
                    Dropdown(stringResource(R.string.condition_logic), listOf("AND", "OR"), conditionMode.uppercase(),
                        { stringResource(if (it == "OR") R.string.logic_or else R.string.logic_and) }) { conditionMode = it }
                }
                if (condition == ConditionType.BATTERY_BELOW || condition == ConditionType.BATTERY_ABOVE ||
                    condition2 == ConditionType.BATTERY_BELOW || condition2 == ConditionType.BATTERY_ABOVE) {
                    IntField(stringResource(R.string.condition_battery), conditionValue) { conditionValue = it.coerceIn(1, 100) }
                }
            }

            Section(stringResource(R.string.section_then)) {
                actions.forEachIndexed { index, action ->
                    ActionEditor(index, action,
                        onChange = { a -> actions = actions.toMutableList().also { it[index] = a } },
                        onRemove = {
                            if (actions.size > 1) actions = actions.toMutableList().also { it.removeAt(index) }
                        },
                    )
                }
                OutlinedButton(
                    onClick = { actions = actions + RuleAction(ActionType.TOAST, text = context.getString(R.string.next_toast)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.add_action)) }
            }

            Section(stringResource(R.string.section_details)) {
                IntField(stringResource(R.string.cooldown), cooldown) { cooldown = it.coerceAtLeast(0) }
                OutlinedTextField(tag, { tag = it }, label = { Text(stringResource(R.string.tag)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.notes)) },
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
