package com.example.recuerdameahora.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.recuerdameahora.AlarmRingActivity
import com.example.recuerdameahora.alarm.AlarmScheduler
import com.example.recuerdameahora.alarm.AlarmService
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.Task
import com.example.recuerdameahora.data.TaskRepository
import com.example.recuerdameahora.widget.TaskWidgetProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val application: Application
) : AndroidViewModel(application) {

    private val repository: TaskRepository
    private val alarmScheduler: AlarmScheduler

    init {
        val database = AppDatabase.getDatabase(application)
        val settings = SettingsDataStore(application)
        repository = TaskRepository(database.taskDao(), settings)
        alarmScheduler = AlarmScheduler(application)

        viewModelScope.launch {
            repository.resetOverdueDailyTasks()
        }
    }

    val tasks: StateFlow<List<Task>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val isAlarmEnabled: StateFlow<Boolean> = repository.isAlarmEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val alarmMode: StateFlow<String> = repository.alarmMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsDataStore.MODE_FIXED_TIME
    )

    val fixedHour: StateFlow<Int> = repository.fixedHour.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 8
    )

    val fixedMinute: StateFlow<Int> = repository.fixedMinute.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 30
    )

    val intervalMinutes: StateFlow<Int> = repository.intervalMinutes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 120
    )

    val unlockWord: StateFlow<String> = repository.unlockWord.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "COMPROMISO"
    )

    val useRandomWord: StateFlow<Boolean> = repository.useRandomWord.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val alarmSoundUri: StateFlow<String> = repository.alarmSoundUri.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    fun addTask(title: String, description: String, dueDate: Long?, isDailyRepeat: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val newTask = Task(
                title = title.trim(),
                description = description.trim(),
                dueDate = dueDate,
                isDailyRepeat = isDailyRepeat
            )
            repository.insertTask(newTask)
            alarmScheduler.scheduleNextAlarm()
            TaskWidgetProvider.notifyWidgetDataChanged(application)
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
            alarmScheduler.scheduleNextAlarm()
            TaskWidgetProvider.notifyWidgetDataChanged(application)
        }
    }

    fun toggleTaskCompleted(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isCompleted = !task.isCompleted))
            alarmScheduler.scheduleNextAlarm()
            TaskWidgetProvider.notifyWidgetDataChanged(application)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            alarmScheduler.scheduleNextAlarm()
            TaskWidgetProvider.notifyWidgetDataChanged(application)
        }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(enabled)
            alarmScheduler.scheduleNextAlarm()
        }
    }

    fun setAlarmMode(mode: String) {
        viewModelScope.launch {
            repository.setAlarmMode(mode)
            alarmScheduler.scheduleNextAlarm()
        }
    }

    fun setFixedTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setFixedTime(hour, minute)
            alarmScheduler.scheduleNextAlarm()
        }
    }

    fun setIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setIntervalMinutes(minutes)
            alarmScheduler.scheduleNextAlarm()
        }
    }

    fun setUnlockWord(word: String) {
        viewModelScope.launch {
            repository.setUnlockWord(word)
        }
    }

    fun setUseRandomWord(useRandom: Boolean) {
        viewModelScope.launch {
            repository.setUseRandomWord(useRandom)
        }
    }

    fun setAlarmSoundUri(uri: String) {
        viewModelScope.launch {
            repository.setAlarmSoundUri(uri)
        }
    }

    fun triggerTestAlarm(context: Context) {
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_ALARM
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        context.startActivity(ringIntent)
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application) as T
        }
    }
}
