package com.example.recuerdameahora.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getDatabase(context)
                val settings = SettingsDataStore(context)
                val repository = TaskRepository(database.taskDao(), settings)

                val isEnabled = repository.isAlarmEnabled.first()
                val isTaskDue = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_TASK_DUE, false) ?: false
                val taskId = intent?.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L) ?: -1L

                if (isEnabled) {
                    val pendingTasks = repository.getPendingTasksList()
                    if (pendingTasks.isNotEmpty()) {
                        val serviceIntent = Intent(context, AlarmService::class.java).apply {
                            action = AlarmService.ACTION_START_ALARM
                            if (isTaskDue) {
                                putExtra(AlarmService.EXTRA_UNLOCK_WORD, "ENTREGADO")
                                putExtra(AlarmService.EXTRA_TASK_ID, taskId)
                            }
                        }
                        ContextCompat.startForegroundService(context, serviceIntent)
                    }

                    val scheduler = AlarmScheduler(context)
                    scheduler.scheduleNextAlarm()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.recuerdameahora.TRIGGER_ALARM"
    }
}
