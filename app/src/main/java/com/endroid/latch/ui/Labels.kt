package com.endroid.latch.ui

import com.endroid.latch.R
import com.endroid.latch.data.ActionType
import com.endroid.latch.data.ConditionType
import com.endroid.latch.data.TriggerType

val TriggerType.labelRes: Int
    get() = when (this) {
        TriggerType.BATTERY_BELOW -> R.string.trigger_battery_below
        TriggerType.BATTERY_ABOVE -> R.string.trigger_battery_above
        TriggerType.CHARGER_CONNECTED -> R.string.trigger_charger_connected
        TriggerType.CHARGER_DISCONNECTED -> R.string.trigger_charger_disconnected
        TriggerType.HEADPHONES_CONNECTED -> R.string.trigger_headphones_connected
        TriggerType.HEADPHONES_DISCONNECTED -> R.string.trigger_headphones_disconnected
        TriggerType.BOOT_COMPLETED -> R.string.trigger_boot_completed
        TriggerType.TIME_DAILY -> R.string.trigger_time_daily
        TriggerType.WIFI_CONNECTED -> R.string.trigger_wifi_connected
        TriggerType.WIFI_DISCONNECTED -> R.string.trigger_wifi_disconnected
        TriggerType.WIFI_SSID -> R.string.trigger_wifi_ssid
        TriggerType.BLUETOOTH_CONNECTED -> R.string.trigger_bluetooth_connected
        TriggerType.BLUETOOTH_DISCONNECTED -> R.string.trigger_bluetooth_disconnected
        TriggerType.APP_OPENED -> R.string.trigger_app_opened
        TriggerType.SCREEN_ON -> R.string.trigger_screen_on
        TriggerType.SCREEN_OFF -> R.string.trigger_screen_off
        TriggerType.CUSTOM_BROADCAST -> R.string.trigger_custom_broadcast
        TriggerType.AIRPLANE_ON -> R.string.trigger_airplane_on
        TriggerType.AIRPLANE_OFF -> R.string.trigger_airplane_off
        TriggerType.MEDIA_MOUNTED -> R.string.trigger_media_mounted
        TriggerType.TIME_WINDOW -> R.string.trigger_time_window
        TriggerType.DAY_OF_WEEK -> R.string.trigger_day_of_week
        TriggerType.USER_PRESENT -> R.string.trigger_user_present
        TriggerType.POWER_SAVE_ON -> R.string.trigger_power_save_on
        TriggerType.POWER_SAVE_OFF -> R.string.trigger_power_save_off
        TriggerType.PACKAGE_ADDED -> R.string.trigger_package_added
        TriggerType.PACKAGE_REMOVED -> R.string.trigger_package_removed
        TriggerType.STORAGE_LOW -> R.string.trigger_storage_low
        TriggerType.DOCK_EVENT -> R.string.trigger_dock_event
        TriggerType.SHUTDOWN -> R.string.trigger_shutdown
    }

val ActionType.labelRes: Int
    get() = when (this) {
        ActionType.NOTIFY -> R.string.action_notify
        ActionType.RINGER_MODE -> R.string.action_ringer_mode
        ActionType.TOAST -> R.string.action_toast
        ActionType.OPEN_APP -> R.string.action_open_app
        ActionType.OPEN_URL -> R.string.action_open_url
        ActionType.SET_BRIGHTNESS -> R.string.action_set_brightness
        ActionType.SHELL -> R.string.action_shell
        ActionType.WAIT_MS -> R.string.action_wait_ms
        ActionType.PLUGIN_BROADCAST -> R.string.action_plugin_broadcast
        ActionType.MEDIA_VOLUME -> R.string.action_media_volume
        ActionType.VIBRATE -> R.string.action_vibrate
        ActionType.CLIPBOARD -> R.string.action_clipboard
        ActionType.FLASHLIGHT -> R.string.action_flashlight
        ActionType.WIFI_ENABLE -> R.string.action_wifi_enable
        ActionType.BLUETOOTH_ENABLE -> R.string.action_bluetooth_enable
        ActionType.SKIP_TO_NEXT -> R.string.action_skip_to_next
        ActionType.FORCE_STOP -> R.string.action_force_stop
        ActionType.MOBILE_DATA -> R.string.action_mobile_data
        ActionType.AIRPLANE_MODE -> R.string.action_airplane_mode
        ActionType.MEDIA_PREV -> R.string.action_media_prev
        ActionType.MEDIA_PLAY_PAUSE -> R.string.action_media_play_pause
        ActionType.ALARM_VOLUME -> R.string.action_alarm_volume
        ActionType.RING_VOLUME -> R.string.action_ring_volume
        ActionType.DND_MODE -> R.string.action_dnd_mode
        ActionType.SPEAK_TTS -> R.string.action_speak_tts
        ActionType.OPEN_APP_SETTINGS -> R.string.action_open_app_settings
        ActionType.OPEN_SYSTEM_SETTINGS -> R.string.action_open_system_settings
        ActionType.HTTP_GET -> R.string.action_http_get
        ActionType.ENABLE_RULE -> R.string.action_enable_rule
        ActionType.DISABLE_RULE -> R.string.action_disable_rule
        ActionType.RUN_RULE -> R.string.action_run_rule
        ActionType.SET_PROFILE -> R.string.action_set_profile
        ActionType.PAUSE_AUTOMATION -> R.string.action_pause_automation
        ActionType.SCREEN_TIMEOUT -> R.string.action_screen_timeout
    }

val ConditionType.labelRes: Int
    get() = when (this) {
        ConditionType.NONE -> R.string.cond_none
        ConditionType.WIFI_ON -> R.string.cond_wifi_on
        ConditionType.WIFI_OFF -> R.string.cond_wifi_off
        ConditionType.CHARGING -> R.string.cond_charging
        ConditionType.NOT_CHARGING -> R.string.cond_not_charging
        ConditionType.SCREEN_ON -> R.string.cond_screen_on
        ConditionType.SCREEN_OFF -> R.string.cond_screen_off
        ConditionType.BATTERY_BELOW -> R.string.cond_battery_below
        ConditionType.BATTERY_ABOVE -> R.string.cond_battery_above
        ConditionType.DAY_WEEKDAY -> R.string.cond_day_weekday
        ConditionType.DAY_WEEKEND -> R.string.cond_day_weekend
        ConditionType.POWER_SAVE_ON -> R.string.cond_power_save_on
        ConditionType.POWER_SAVE_OFF -> R.string.cond_power_save_off
        ConditionType.AIRPLANE_ON -> R.string.cond_airplane_on
        ConditionType.AIRPLANE_OFF -> R.string.cond_airplane_off
        ConditionType.BLUETOOTH_ON -> R.string.cond_bluetooth_on
        ConditionType.BLUETOOTH_OFF -> R.string.cond_bluetooth_off
        ConditionType.DEVICE_LOCKED -> R.string.cond_device_locked
        ConditionType.DEVICE_UNLOCKED -> R.string.cond_device_unlocked
        ConditionType.HEADPHONES_IN -> R.string.cond_headphones_in
        ConditionType.HEADPHONES_OUT -> R.string.cond_headphones_out
    }
