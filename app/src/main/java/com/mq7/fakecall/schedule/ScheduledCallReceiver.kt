package com.mq7.fakecall.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.mq7.fakecall.telecom.TelecomBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 定时到点接棒：持 WakeLock 完成账户检查与来电发起，
 * 避免 doze/后台限制导致触发丢失。
 */
class ScheduledCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val name = intent?.getStringExtra(CallAlarmScheduler.EXTRA_NAME).orEmpty()
        val number = intent?.getStringExtra(CallAlarmScheduler.EXTRA_NUMBER).orEmpty()
        if (number.isBlank()) return

        val pending = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        scope.launch {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_TAG)
                .apply { acquire(20_000L) }

            try {
                TelecomBridge.registerAccount(
                    context,
                    com.mq7.fakecall.data.CallSettings.providerLabel(context)
                )
                if (TelecomBridge.isAccountEnabled(context)) {
                    TelecomBridge.placeIncomingCall(context, name, number)
                }
            } finally {
                // 到点消费：清预约与设置态回到初始（避免页面残留"X 秒后启动"）
                com.mq7.fakecall.data.CallSettings.saveScheduledAt(context, 0L)
                com.mq7.fakecall.data.CallSettings.saveScheduleSet(context, false)
                com.mq7.fakecall.data.CallSettings.saveDelaySeconds(context, 10)
                if (wakeLock.isHeld) runCatching { wakeLock.release() }
                pending.finish()
                scope.cancel()
            }
        }
    }

    companion object {
        private const val WAKE_TAG = "mq7:sched_receiver"
    }
}
