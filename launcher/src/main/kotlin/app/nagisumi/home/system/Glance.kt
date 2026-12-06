// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class BatteryState(val percent: Int, val charging: Boolean)

/** Real data only: a null field means "hide that card", never a placeholder value. */
data class GlanceState(val nextAlarm: String? = null, val battery: BatteryState? = null)

/** Next alarm and battery, refreshed by the system broadcasts that change them. */
fun glanceFlow(context: Context): Flow<GlanceState> = callbackFlow {
    val app = context.applicationContext
    val alarms = app.getSystemService(AlarmManager::class.java)
    var battery: BatteryState? = null

    fun publish() {
        trySend(GlanceState(nextAlarmText(app, alarms), battery))
    }

    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) battery = readBattery(intent)
            publish()
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    // ACTION_BATTERY_CHANGED is sticky, so registering returns the current value at once.
    app.registerReceiver(receiver, filter)?.let { battery = readBattery(it) }
    publish()
    awaitClose { app.unregisterReceiver(receiver) }
}

private fun readBattery(intent: Intent): BatteryState? {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(level * 100 / scale, charging)
}

private fun nextAlarmText(context: Context, alarms: AlarmManager?): String? {
    val trigger = alarms?.nextAlarmClock?.triggerTime ?: return null
    val skeleton = if (DateFormat.is24HourFormat(context)) "EEEHm" else "EEEhm"
    val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)
    return java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(Date(trigger))
}
