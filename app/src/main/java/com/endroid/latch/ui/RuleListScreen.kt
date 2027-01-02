package com.endroid.latch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.endroid.latch.R
import com.endroid.latch.data.Rule
import com.endroid.latch.data.RuleStore
import com.endroid.latch.data.SettingsStore
import com.endroid.latch.engine.Elevated
import com.endroid.latch.engine.RuleEngine
import com.endroid.latch.engine.RuleLogic
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RuleListScreen(
    store: RuleStore,
    rules: List<Rule>,
    reload: () -> Unit,
    onEdit: (Rule?) -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var ruleQuery by rememberSaveable { mutableStateOf("") }
    var tagFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var sortRecent by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var pauseTick by remember { mutableIntStateOf(0) }
    // Rules that need Shizuku/root get a warning on their card when neither is available.
    val elevatedOk = remember { Elevated.shizukuAvailable() || settings.elevatedShell }
    // Re-read on every recomposition so a timed pause that ends (or a tile toggle) shows up; pauseTick forces one.
    val paused = pauseTick.let { settings.automationPaused }
    LifecycleResumeEffect(Unit) {
        pauseTick++
        onPauseOrDispose { }
    }

    Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(if (paused) R.string.title_paused else R.string.app_name)) },
                    actions = {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (paused) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.resume_automation)) },
                                        onClick = { settings.automationPaused = false; pauseTick++; menuOpen = false },
                                    )
                                } else {
                                    listOf(R.string.pause_1h to 3_600_000L, R.string.pause_8h to 28_800_000L)
                                        .forEach { (label, ms) ->
                                            DropdownMenuItem(
                                                text = { Text(stringResource(label)) },
                                                onClick = { settings.pauseForMs(ms); pauseTick++; menuOpen = false },
                                            )
                                        }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.pause_forever)) },
                                        onClick = { settings.automationPaused = true; pauseTick++; menuOpen = false },
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onSettings() }) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                FloatingActionButton(onClick = { onEdit(null) }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
                }
            },
        ) { padding ->
            if (rules.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.empty_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { onEdit(null) }) { Text(stringResource(R.string.create_rule)) }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { onSettings() }) {
                        Text(stringResource(R.string.import_recipe))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.templates), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    val templates = remember { ruleTemplates(context) }
                    templates.forEach { tmpl ->
                        OutlinedButton(
                            onClick = { store.upsert(tmpl); reload(); onEdit(tmpl) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        ) { Text(tmpl.name) }
                    }
                }
            } else {
                val q = ruleQuery.trim()
                val tags = remember(rules) {
                    rules.map { it.tag.trim() }.filter { it.isNotEmpty() }.distinct().sortedBy { it.lowercase() }
                }
                val activeTag = tagFilter?.takeIf { it in tags }
                val visible = remember(rules, q, activeTag, sortRecent) {
                    val order = if (sortRecent) {
                        compareByDescending<Rule> { it.enabled }.thenByDescending { it.lastFiredMs }.thenBy { it.name.lowercase() }
                    } else {
                        compareByDescending<Rule> { it.enabled }.thenBy { it.name.lowercase() }
                    }
                    rules.filter { r ->
                        (activeTag == null || r.tag.trim() == activeTag) &&
                            RuleLogic.matchesQuery(
                                listOf(r.name, r.tag, r.notes, r.trigger.name, r.describe(context))
                                    .plus(r.actions.map { it.describe(context) }).joinToString(" "),
                                q,
                            )
                    }.sortedWith(order)
                }
                Column(Modifier.padding(padding)) {
                    if (paused) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                val until = settings.pausedUntilMs
                                Text(
                                    if (until > System.currentTimeMillis()) {
                                        stringResource(R.string.paused_until,
                                            android.text.format.DateFormat.getTimeFormat(context).format(Date(until)))
                                    } else stringResource(R.string.paused),
                                    Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                TextButton(onClick = { settings.automationPaused = false; pauseTick++ }) { Text(stringResource(R.string.resume)) }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ruleQuery,
                        onValueChange = { ruleQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.search_rules)) },
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(selected = activeTag == null, onClick = { tagFilter = null }, label = { Text(stringResource(R.string.filter_all, rules.size)) })
                        tags.forEach { t ->
                            FilterChip(
                                selected = activeTag == t,
                                onClick = { tagFilter = if (activeTag == t) null else t },
                                label = { Text(t) },
                            )
                        }
                        FilterChip(selected = sortRecent, onClick = { sortRecent = !sortRecent }, label = { Text(stringResource(R.string.recent_first)) })
                    }
                    if (visible.isEmpty()) {
                        Column(Modifier.padding(24.dp)) {
                            Text(
                                if (q.isBlank()) stringResource(R.string.no_rules_filter) else stringResource(R.string.no_rules_match, q),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (q.isNotBlank()) {
                                TextButton(onClick = { ruleQuery = "" }) { Text(stringResource(R.string.clear_search)) }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(visible, key = { it.id }) { rule ->
                                RuleCard(
                                    rule = rule,
                                    onToggle = { store.setEnabled(rule.id, it); reload() },
                                    onClick = { onEdit(rule) },
                                    onDelete = {
                                        store.delete(rule.id)
                                        reload()
                                        scope.launch {
                                            val res = snackbar.showSnackbar(
                                                context.getString(R.string.deleted, rule.name),
                                                actionLabel = context.getString(R.string.undo), duration = SnackbarDuration.Long,
                                            )
                                            if (res == SnackbarResult.ActionPerformed) { store.upsert(rule); reload() }
                                        }
                                    },
                                    needsElevation = !elevatedOk && rule.actions.any { RuleLogic.needsElevation(it.type) },
                                    onRun = {
                                        RuleEngine.run(context, rule)
                                        scope.launch { snackbar.showSnackbar(context.getString(R.string.running_rule, rule.name)) }
                                    },
                                    onDuplicate = { store.duplicate(rule.id, context.getString(R.string.copy_name, rule.name)); reload() },
                                )
                            }
                        }
                    }
                }
            }
        }
}
