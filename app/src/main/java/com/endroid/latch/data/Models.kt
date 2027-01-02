package com.endroid.latch.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TriggerType {
    BATTERY_BELOW, BATTERY_ABOVE,
    CHARGER_CONNECTED, CHARGER_DISCONNECTED,
    HEADPHONES_CONNECTED, HEADPHONES_DISCONNECTED,
    BOOT_COMPLETED, TIME_DAILY,
    WIFI_CONNECTED, WIFI_DISCONNECTED, WIFI_SSID,
    BLUETOOTH_CONNECTED, BLUETOOTH_DISCONNECTED,
    APP_OPENED, SCREEN_ON, SCREEN_OFF,
    CUSTOM_BROADCAST,
    AIRPLANE_ON, AIRPLANE_OFF,
    MEDIA_MOUNTED,
    TIME_WINDOW,
    DAY_OF_WEEK,
    USER_PRESENT,
    POWER_SAVE_ON, POWER_SAVE_OFF,
    PACKAGE_ADDED, PACKAGE_REMOVED,
    STORAGE_LOW,
    DOCK_EVENT,
    SHUTDOWN,
}

enum class ActionType {
    NOTIFY, RINGER_MODE, TOAST,
    OPEN_APP, OPEN_URL, SET_BRIGHTNESS,
    SHELL, WAIT_MS, PLUGIN_BROADCAST,
    MEDIA_VOLUME, VIBRATE, CLIPBOARD, FLASHLIGHT,
    WIFI_ENABLE, BLUETOOTH_ENABLE, SKIP_TO_NEXT,
    FORCE_STOP, MOBILE_DATA, AIRPLANE_MODE,
    MEDIA_PREV, MEDIA_PLAY_PAUSE,
    ALARM_VOLUME, RING_VOLUME,
    DND_MODE,
    SPEAK_TTS,
    OPEN_APP_SETTINGS,
    OPEN_SYSTEM_SETTINGS,
    HTTP_GET,
    ENABLE_RULE, DISABLE_RULE, RUN_RULE,
    SET_PROFILE, PAUSE_AUTOMATION, SCREEN_TIMEOUT,
}

enum class RingerModeKind { NORMAL, VIBRATE, SILENT }

enum class ConditionType {
    NONE, WIFI_ON, WIFI_OFF, CHARGING, NOT_CHARGING,
    SCREEN_ON, SCREEN_OFF, BATTERY_BELOW, BATTERY_ABOVE,
    DAY_WEEKDAY, DAY_WEEKEND, POWER_SAVE_ON, POWER_SAVE_OFF,
    AIRPLANE_ON, AIRPLANE_OFF, BLUETOOTH_ON, BLUETOOTH_OFF,
    DEVICE_LOCKED, DEVICE_UNLOCKED, HEADPHONES_IN, HEADPHONES_OUT,
}

data class RuleAction(
    val type: ActionType,
    val text: String = "",
    val title: String = "",
    val ringerMode: RingerModeKind = RingerModeKind.NORMAL,
    val param: String = "",
) {
    fun toJson() = JSONObject()
        .put("type", type.name).put("text", text).put("title", title)
        .put("ringerMode", ringerMode.name).put("param", param)

    companion object {
        fun fromJson(o: JSONObject) = RuleAction(
            type = ActionType.valueOf(o.getString("type")),
            text = o.optString("text"), title = o.optString("title"),
            ringerMode = runCatching { RingerModeKind.valueOf(o.optString("ringerMode", "NORMAL")) }
                .getOrDefault(RingerModeKind.NORMAL),
            param = o.optString("param"),
        )
    }
}

data class Rule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val enabled: Boolean = true,
    val trigger: TriggerType,
    val triggerValue: Int = 20,
    val triggerValue2: Int = 0,
    val triggerParam: String = "",
    val condition: ConditionType = ConditionType.NONE,
    val conditionValue: Int = 0,
    val actions: List<RuleAction> = emptyList(),
    val cooldownSec: Int = 0,
    val notes: String = "",
    val tag: String = "",
    val profileId: String = "default",
    val lastFiredMs: Long = 0L,
    val conditionMode: String = "AND", // AND | OR when condition2 used
    val condition2: ConditionType = ConditionType.NONE,
    val fireCount: Int = 0,
) {
    fun toJson() = JSONObject()
        .put("id", id).put("name", name).put("enabled", enabled)
        .put("trigger", trigger.name)
        .put("triggerValue", triggerValue).put("triggerValue2", triggerValue2)
        .put("triggerParam", triggerParam)
        .put("condition", condition.name).put("conditionValue", conditionValue)
        .put("cooldownSec", cooldownSec).put("notes", notes).put("tag", tag)
        .put("profileId", profileId).put("lastFiredMs", lastFiredMs)
        .put("conditionMode", conditionMode).put("condition2", condition2.name)
        .put("fireCount", fireCount)
        .put("actions", JSONArray().also { a -> actions.forEach { a.put(it.toJson()) } })

    companion object {
        fun fromJson(o: JSONObject): Rule {
            val acts = mutableListOf<RuleAction>()
            o.optJSONArray("actions")?.let { arr ->
                for (i in 0 until arr.length()) acts += RuleAction.fromJson(arr.getJSONObject(i))
            }
            return Rule(
                id = o.getString("id"), name = o.getString("name"),
                enabled = o.optBoolean("enabled", true),
                trigger = TriggerType.valueOf(o.getString("trigger")),
                triggerValue = o.optInt("triggerValue", 20),
                triggerValue2 = o.optInt("triggerValue2", 0),
                triggerParam = o.optString("triggerParam"),
                condition = runCatching { ConditionType.valueOf(o.optString("condition", "NONE")) }
                    .getOrDefault(ConditionType.NONE),
                conditionValue = o.optInt("conditionValue", 0),
                actions = acts,
                cooldownSec = o.optInt("cooldownSec", 0),
                notes = o.optString("notes"), tag = o.optString("tag"),
                profileId = o.optString("profileId", "default"),
                lastFiredMs = o.optLong("lastFiredMs", 0L),
                conditionMode = o.optString("conditionMode", "AND"),
                condition2 = runCatching { ConditionType.valueOf(o.optString("condition2", "NONE")) }
                    .getOrDefault(ConditionType.NONE),
                fireCount = o.optInt("fireCount", 0),
            )
        }
    }
}
