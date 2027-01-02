package com.endroid.latch.ui

import android.content.Context
import com.endroid.latch.R
import com.endroid.latch.data.ActionType
import com.endroid.latch.data.RingerModeKind
import com.endroid.latch.data.Rule
import com.endroid.latch.data.RuleAction
import com.endroid.latch.data.TriggerType

/** Starter rules offered on the empty home screen, named in the user's language. */
internal fun ruleTemplates(context: Context): List<Rule> = listOf(
        Rule(
            name = context.getString(R.string.tpl_battery),
            trigger = TriggerType.BATTERY_BELOW,
            triggerValue = 20,
            actions = listOf(
                RuleAction(ActionType.NOTIFY, title = context.getString(R.string.tpl_battery_title), text = context.getString(R.string.tpl_battery_text)),
                RuleAction(ActionType.SET_BRIGHTNESS, param = "30"),
                RuleAction(ActionType.RINGER_MODE, ringerMode = RingerModeKind.VIBRATE),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_headphones),
            trigger = TriggerType.HEADPHONES_CONNECTED,
            actions = listOf(
                RuleAction(ActionType.MEDIA_VOLUME, param = "70"),
                RuleAction(ActionType.TOAST, text = context.getString(R.string.tpl_headphones_toast)),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_charger),
            trigger = TriggerType.CHARGER_CONNECTED,
            actions = listOf(
                RuleAction(ActionType.NOTIFY, title = context.getString(R.string.tpl_charging), text = context.getString(R.string.tpl_charger)),
                RuleAction(ActionType.TOAST, text = context.getString(R.string.tpl_charging)),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_night),
            trigger = TriggerType.TIME_WINDOW,
            triggerValue = 22, triggerValue2 = 0, triggerParam = "07:00",
            actions = listOf(
                RuleAction(ActionType.DND_MODE, param = "on"),
                RuleAction(ActionType.SET_BRIGHTNESS, param = "20"),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_morning),
            trigger = TriggerType.DAY_OF_WEEK,
            triggerValue = 0b0111110, triggerValue2 = 7 * 60 + 30,
            actions = listOf(
                RuleAction(ActionType.NOTIFY, title = context.getString(R.string.tpl_morning_title), text = context.getString(R.string.tpl_morning_text)),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_music),
            trigger = TriggerType.BLUETOOTH_CONNECTED,
            actions = listOf(
                RuleAction(ActionType.MEDIA_VOLUME, param = "60"),
                RuleAction(ActionType.MEDIA_PLAY_PAUSE),
            ),
        ),
        Rule(
            name = context.getString(R.string.tpl_storage),
            trigger = TriggerType.STORAGE_LOW,
            actions = listOf(
                RuleAction(ActionType.NOTIFY, title = context.getString(R.string.tpl_storage_title), text = context.getString(R.string.tpl_storage_text)),
            ),
        ),
)
