package com.mq7.fakecall.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mq7.fakecall.data.CallSettings

/** 开机后重挂未过期的定时（重启会清掉 AlarmManager 里的所有闹钟）。 */
class ScheduledCallBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val at = CallSettings.scheduledAt(context)
        val nowMs = System.currentTimeMillis()
        if (at > nowMs) {
            val delaySec = ((at - nowMs) / 1000L).toInt().coerceAtLeast(1)
            CallAlarmScheduler.schedule(
                context, delaySec,
                CallSettings.callerName(context),
                CallSettings.callerNumber(context)
            )
        } else if (at > 0) {
            CallSettings.saveScheduledAt(context, 0L)
            CallSettings.saveScheduleSet(context, false)
        }
    }
}
