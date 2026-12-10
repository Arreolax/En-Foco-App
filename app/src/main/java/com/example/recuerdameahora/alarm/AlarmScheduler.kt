package com.example.recuerdameahora.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.Task
import com.example.recuerdameahora.data.TaskRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun getPendingIntent(requestCode: Int, taskId: Long? = null, isTaskDue: Boolean = false): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            if (taskId != null) {
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_IS_TASK_DUE, isTaskDue)
            }
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun scheduleNextAlarm() {
        val database = AppDatabase.getDatabase(context)
        val settings = SettingsDataStore(context)
        val repository = TaskRepository(database.taskDao(), settings)

        val isEnabled = repository.isAlarmEnabled.first()
        if (!isEnabled) {
            cancelAlarm()
            return
        }

        if (!canScheduleExactAlarms()) {
            return
        }

        val mode = repository.alarmMode.first()
        val triggerTimeMs = if (mode == SettingsDataStore.MODE_INTERVAL) {
            val intervalMinutes = repository.intervalMinutes.first()
            System.currentTimeMillis() + (intervalMinutes * 60_000L)
        } else {
            val hour = repository.fixedHour.first()
            val minute = repository.fixedMinute.first()
            calculateNextFixedTime(hour, minute)
        }

        val mainPendingIntent = getPendingIntent(MAIN_ALARM_REQUEST_CODE)

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMs,
                mainPendingIntent
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }

        val pendingTasks = repository.getPendingTasksList()
        val now = System.currentTimeMillis()
        pendingTasks.forEach { task ->
            if (task.dueDate != null && task.dueDate > now) {
                scheduleTaskAlarm(task)
            }
        }
    }

    fun scheduleTaskAlarm(task: Task) {
        if (task.dueDate == null || task.dueDate <= System.currentTimeMillis() || !canScheduleExactAlarms()) {
            return
        }

        val requestCode = TASK_ALARM_BASE_REQUEST_CODE + task.id.toInt()
        val pendingIntent = getPendingIntent(requestCode, taskId = task.id, isTaskDue = true)

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                task.dueDate,
                pendingIntent
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun cancelTaskAlarm(taskId: Long) {
        val requestCode = TASK_ALARM_BASE_REQUEST_CODE + taskId.toInt()
        val pendingIntent = getPendingIntent(requestCode, taskId = taskId)
        alarmManager.cancel(pendingIntent)
    }

    fun cancelAlarm() {
        val mainPendingIntent = getPendingIntent(MAIN_ALARM_REQUEST_CODE)
        alarmManager.cancel(mainPendingIntent)
    }

    private fun calculateNextFixedTime(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (target.before(now) || target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        return target.timeInMillis
    }

    companion object {
        private const val MAIN_ALARM_REQUEST_CODE = 1001
        private const val TASK_ALARM_BASE_REQUEST_CODE = 2000
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_TASK_DUE = "extra_is_task_due"
    }
}
