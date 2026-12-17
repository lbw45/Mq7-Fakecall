package com.mq7.fakecall.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * 定时来电调度：基于 AlarmManager 精确闹钟。
 * 到点后由 [ScheduledCallReceiver] 接棒发起来电。
 */
object CallAlarmScheduler {

    private const val REQUEST_CODE = 7001
    const val EXTRA_NAME = "sched_caller_name"
    const val EXTRA_NUMBER = "sched_caller_number"

    private fun alarmManager(context: Context) =
        context.getSystemService(AlarmManager::class.java)

    /** API 31+ 需要用户授予"闹钟和提醒"权限；未授权时调度会失败。 */
    fun canScheduleExact(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager(context).canScheduleExactAlarms()
        } else {
            true
        }
    }

    /** 打开系统"闹钟和提醒"授权页（API 31+）。 */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** 取消旧定时并安排新的。成功返回 true；无精确闹钟权限返回 false。 */
    fun schedule(context: Context, delaySeconds: Int, callerName: String, callerNumber: String): Boolean {
        val am = alarmManager(context)
        if (!canScheduleExact(context)) return false

        val intent = Intent(context, ScheduledCallReceiver::class.java).apply {
            putExtra(EXTRA_NAME, callerName)
            putExtra(EXTRA_NUMBER, callerNumber)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pending)

        val triggerAt = System.currentTimeMillis() + delaySeconds * 1_000L
        // 系统"闹钟"级别（setAlarmClock）：Doze 下必然触发、状态栏显示闹钟图标、最不易被省电策略拦截
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, com.mq7.fakecall.MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pending)
        return true
    }

    /** 是否已加入"忽略电池优化"白名单（后台保活关键）。 */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** 请求忽略电池优化（系统弹窗）；不可用时退回电池优化设置页。 */
    @android.annotation.SuppressLint("BatteryLife")
    fun requestIgnoreBatteryOptimizations(context: Context) {
        val ok = runCatching {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(android.net.Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
        if (!ok) {
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    /** 打开系统自启动管理（多厂商适配，兜底应用详情页）。 */
    fun openAutoStartSettings(context: Context) {
        OemAutoStart.openOrAppDetails(context)
    }

    fun cancel(context: Context) {
        val intent = Intent(context, ScheduledCallReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager(context).cancel(pending)
        pending.cancel()
    }
}
