package com.example.recuerdameahora.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = AppDatabase.getDatabase(context)
                    val settings = SettingsDataStore(context)
                    val repository = TaskRepository(database.taskDao(), settings)

                    val isEnabled = repository.isAlarmEnabled.first()
                    if (isEnabled) {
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
    }
}
