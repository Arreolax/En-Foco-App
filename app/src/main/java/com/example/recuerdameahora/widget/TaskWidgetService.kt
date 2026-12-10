package com.example.recuerdameahora.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.recuerdameahora.R
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.Task
import com.example.recuerdameahora.data.TaskRepository
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskWidgetFactory(applicationContext)
    }
}

class TaskWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var pendingTasks: List<Task> = emptyList()
    private val dateTimeFormat = SimpleDateFormat("EEE, MMM d, HH:mm", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        try {
            val database = AppDatabase.getDatabase(context)
            val settings = SettingsDataStore(context)
            val repository = TaskRepository(database.taskDao(), settings)

            runBlocking {
                repository.resetOverdueDailyTasks()
                pendingTasks = database.taskDao().getPendingTasksList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            pendingTasks = emptyList()
        }
    }

    override fun onDestroy() {
        pendingTasks = emptyList()
    }

    override fun getCount(): Int = pendingTasks.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position < 0 || position >= pendingTasks.size) return null

        val task = pendingTasks[position]
        val views = RemoteViews(context.packageName, R.layout.task_widget_item)

        views.setTextViewText(R.id.item_task_title, task.title)

        if (task.dueDate != null) {
            val dateStr = if (task.isDailyRepeat) {
                "Diario a las ${timeFormat.format(Date(task.dueDate))}"
            } else {
                dateTimeFormat.format(Date(task.dueDate))
            }
            views.setTextViewText(R.id.item_task_datetime, dateStr)
            views.setViewVisibility(R.id.item_task_datetime_container, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.item_task_datetime_container, View.GONE)
        }

        val fillInIntent = Intent().apply {
            putExtra(TaskWidgetProvider.EXTRA_TASK_ID, task.id)
        }
        views.setOnClickFillInIntent(R.id.item_task_check, fillInIntent)
        views.setOnClickFillInIntent(R.id.item_task_title, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return if (position in pendingTasks.indices) pendingTasks[position].id else position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
