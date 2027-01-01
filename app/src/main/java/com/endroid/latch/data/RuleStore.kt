package com.endroid.latch.data

import android.content.Context
import com.endroid.latch.engine.AppWatchService
import com.endroid.latch.engine.LatchMonitorService
import com.endroid.latch.engine.RuleEngine
import com.endroid.latch.engine.TimeScheduler
import org.json.JSONArray
import java.io.File

class RuleStore(private val context: Context) {
    private val file: File get() = File(context.filesDir, "rules.json")

    /**
     * Parses rules one by one so a single unknown trigger/action (downgrade, imported file) drops only that
     * rule instead of every rule. Returns the rules plus how many entries were skipped.
     */
    private fun parse(text: String): Pair<List<Rule>, Int> {
        val arr = RuleJson.array(text)
        val out = ArrayList<Rule>()
        var skipped = 0
        for (i in 0 until arr.length()) {
            val r = runCatching { Rule.fromJson(arr.getJSONObject(i)) }.getOrNull()
            if (r != null) out.add(r) else skipped++
        }
        return out to skipped
    }

    fun load(): List<Rule> = synchronized(LOCK) { loadLocked() }

    private fun loadLocked(): List<Rule> {
        // Every trigger event reads the rules, so parse the file once and serve later reads from memory.
        cache?.let { return it }
        if (!file.exists()) return emptyList()
        val text = try {
            file.readText()
        } catch (_: Exception) {
            return emptyList()
        }
        return try {
            parse(text).first.also { cache = it }
        } catch (_: Exception) {
            // Unreadable file: keep a copy so the next save cannot silently destroy the user's rules.
            runCatching { file.copyTo(File(context.filesDir, "rules.corrupt.json"), overwrite = true) }
            emptyList()
        }
    }

    /** Atomic write: a crash mid-write leaves the old file intact instead of truncated JSON. */
    private fun writeLocked(rules: List<Rule>) {
        val arr = JSONArray()
        rules.forEach { arr.put(it.toJson()) }
        val tmp = File(context.filesDir, "rules.json.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(arr.toString())
            tmp.delete()
        }
        cache = rules.toList()
    }

    /** Writes the rules and re-arms alarms and services. Does not re-run rules; see [upsert]. */
    fun save(rules: List<Rule>) {
        synchronized(LOCK) { writeLocked(rules) }
        TimeScheduler.rescheduleAll(context)
        AppWatchService.refresh(context)
        LatchMonitorService.refresh(context)
    }

    /** Records that a rule fired without touching alarms or re-evaluating anything (engine hot path). */
    fun markFired(id: String, atMs: Long) {
        synchronized(LOCK) {
            val list = loadLocked()
            if (list.none { it.id == id }) return
            writeLocked(list.map { if (it.id == id) it.copy(lastFiredMs = atMs, fireCount = it.fireCount + 1) else it })
        }
    }

    fun upsert(rule: Rule) {
        synchronized(LOCK) {
            val list = loadLocked().toMutableList()
            val idx = list.indexOfFirst { it.id == rule.id }
            if (idx >= 0) list[idx] = rule else list.add(0, rule)
            writeLocked(list)
        }
        rearm()
        // An edited or new rule should take effect right away if its condition already holds.
        if (rule.enabled) RuleEngine.evaluateCurrentState(context)
    }

    fun delete(id: String) {
        synchronized(LOCK) { writeLocked(loadLocked().filterNot { it.id == id }) }
        rearm()
    }

    /** [evaluate] = false is for rules switched by other rules, so they cannot trigger a cascade. */
    fun setEnabled(id: String, enabled: Boolean, evaluate: Boolean = true) {
        synchronized(LOCK) {
            writeLocked(loadLocked().map { if (it.id == id) it.copy(enabled = enabled) else it })
        }
        rearm()
        if (enabled && evaluate) RuleEngine.evaluateCurrentState(context)
    }

    private fun rearm() {
        TimeScheduler.rescheduleAll(context)
        AppWatchService.refresh(context)
        LatchMonitorService.refresh(context)
    }

    /** Clone a rule with a new id under [copyName]; disabled by default. */
    fun duplicate(id: String, copyName: String): Rule? {
        val src = load().firstOrNull { it.id == id } ?: return null
        val copy = src.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = copyName,
            enabled = false,
            lastFiredMs = 0L,
            fireCount = 0,
        )
        upsert(copy)
        return copy
    }

    fun exportJson(): String {
        val arr = JSONArray()
        load().forEach { arr.put(it.toJson()) }
        return arr.toString(2)
    }

    /**
     * Imports rules from JSON. Unreadable entries are skipped, and every imported rule arrives DISABLED so a
     * pasted file can never start running shell or elevated actions before the user has looked at it.
     * Returns how many rules were added (replace mode: how many the file contained).
     */
    fun importJson(text: String, replace: Boolean = false): Int {
        val incoming = parse(text).first.map { it.copy(enabled = false, lastFiredMs = 0L, fireCount = 0) }
        if (replace) {
            save(incoming)
            return incoming.size
        }
        val merged = load().toMutableList()
        var added = 0
        for (r in incoming) {
            if (merged.none { it.id == r.id }) {
                merged.add(r); added++
            }
        }
        save(merged)
        return added
    }

    companion object {
        /** One lock for every RuleStore instance (callers create a new one each time). */
        private val LOCK = Any()

        /** Parsed rules, shared by every instance; only touched while holding [LOCK]. */
        private var cache: List<Rule>? = null
    }
}
