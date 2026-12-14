package com.crossware.crossclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.crossware.crossclock.data.AppDatabase
import com.crossware.crossclock.ui.alarm.CrossAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 开机广播接收器。
 * 当设备重启完成后，负责从数据库加载并重新通过 AlarmManager 排程所有未过期的闹钟。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reSetAllAlarms(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * 仅使用 AlarmManager 重新排程已开启且尚未过期的闹钟，不在开机广播中启动任何前台服务。
     */
    private suspend fun reSetAllAlarms(context: Context) {
        val db = AppDatabase.getDatabase(context)
        val alarms = db.alarmDao().loadAllAlarmInList()
        val scheduler = CrossAlarmScheduler(context)

        for (alarm in alarms) {
            if (alarm.onOrOff && !alarm.isExpired()) {
                scheduler.scheduler(alarm)
            }
        }
    }
}
