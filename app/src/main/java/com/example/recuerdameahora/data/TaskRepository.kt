package com.example.recuerdameahora.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TaskRepository(
    private val taskDao: TaskDao,
    private val settingsDataStore: SettingsDataStore
) {
    // Task operations
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    val pendingTasks: Flow<List<Task>> = taskDao.getPendingTasks()

    suspend fun getPendingTasksList(): List<Task> = withContext(Dispatchers.IO) {
        taskDao.getPendingTasksList()
    }

    suspend fun getTaskById(id: Long): Task? = withContext(Dispatchers.IO) {
        taskDao.getTaskById(id)
    }

    suspend fun insertTask(task: Task): Long = withContext(Dispatchers.IO) {
        taskDao.insertTask(task)
    }

    suspend fun updateTask(task: Task) = withContext(Dispatchers.IO) {
        taskDao.updateTask(task)
    }

    suspend fun deleteTask(task: Task) = withContext(Dispatchers.IO) {
        taskDao.deleteTask(task)
    }

    suspend fun deleteTaskById(id: Long) = withContext(Dispatchers.IO) {
        taskDao.deleteTaskById(id)
    }

    suspend fun resetOverdueDailyTasks() = withContext(Dispatchers.IO) {
        try {
            val startOfToday = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis

            val allTasksList = taskDao.getAllTasksList()
            allTasksList.forEach { task ->
                if (task.isDailyRepeat && task.isCompleted && task.dueDate != null && task.dueDate < startOfToday) {
                    val oldCal = java.util.Calendar.getInstance().apply { timeInMillis = task.dueDate }
                    val newCal = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, oldCal.get(java.util.Calendar.HOUR_OF_DAY))
                        set(java.util.Calendar.MINUTE, oldCal.get(java.util.Calendar.MINUTE))
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                        if (before(java.util.Calendar.getInstance())) {
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }
                    }
                    taskDao.updateTask(task.copy(isCompleted = false, dueDate = newCal.timeInMillis))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Settings operations
    val isAlarmEnabled: Flow<Boolean> = settingsDataStore.isAlarmEnabledFlow
    val alarmMode: Flow<String> = settingsDataStore.alarmModeFlow
    val fixedHour: Flow<Int> = settingsDataStore.fixedHourFlow
    val fixedMinute: Flow<Int> = settingsDataStore.fixedMinuteFlow
    val intervalMinutes: Flow<Int> = settingsDataStore.intervalMinutesFlow
    val unlockWord: Flow<String> = settingsDataStore.unlockWordFlow
    val useRandomWord: Flow<Boolean> = settingsDataStore.useRandomWordFlow
    val alarmSoundUri: Flow<String> = settingsDataStore.alarmSoundUriFlow

    suspend fun setAlarmEnabled(enabled: Boolean) = settingsDataStore.setAlarmEnabled(enabled)
    suspend fun setAlarmMode(mode: String) = settingsDataStore.setAlarmMode(mode)
    suspend fun setFixedTime(hour: Int, minute: Int) = settingsDataStore.setFixedTime(hour, minute)
    suspend fun setIntervalMinutes(minutes: Int) = settingsDataStore.setIntervalMinutes(minutes)
    suspend fun setUnlockWord(word: String) = settingsDataStore.setUnlockWord(word)
    suspend fun setUseRandomWord(useRandom: Boolean) = settingsDataStore.setUseRandomWord(useRandom)
    suspend fun setAlarmSoundUri(uri: String) = settingsDataStore.setAlarmSoundUri(uri)
}
