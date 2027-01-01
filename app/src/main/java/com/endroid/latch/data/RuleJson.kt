package com.endroid.latch.data

import org.json.JSONArray
import org.json.JSONObject

/** Parses either a bare rules array (export format) or a recipe wrapper ({"rules":[...]}). */
object RuleJson {
    fun array(text: String): JSONArray {
        val trimmed = text.trim()
        return if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed).getJSONArray("rules")
    }

    fun parseList(text: String): List<Rule> {
        val arr = array(text)
        return buildList {
            for (i in 0 until arr.length()) add(Rule.fromJson(arr.getJSONObject(i)))
        }
    }
}
