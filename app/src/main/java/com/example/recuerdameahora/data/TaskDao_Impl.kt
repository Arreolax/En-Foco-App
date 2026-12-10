@file:Suppress("ALL")

package com.example.recuerdameahora.data

import android.database.Cursor
import androidx.room.EntityDeletionOrUpdateAdapter
import androidx.room.EntityInsertionAdapter
import androidx.room.InvalidationTracker
import androidx.room.RoomDatabase
import androidx.room.RoomSQLiteQuery
import androidx.room.SharedSQLiteStatement
import androidx.sqlite.db.SupportSQLiteStatement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

class TaskDao_Impl(private val __db: RoomDatabase) : TaskDao {

    private val __insertionAdapterOfTask: EntityInsertionAdapter<Task> =
        object : EntityInsertionAdapter<Task>(__db) {
            override fun createQuery(): String {
                return "INSERT OR REPLACE INTO `tasks` (`id`,`title`,`description`,`isCompleted`,`createdAt`,`dueDate`,`isDailyRepeat`) VALUES (nullif(?, 0),?,?,?,?,?,?)"
            }

            override fun bind(stmt: SupportSQLiteStatement, value: Task) {
                stmt.bindLong(1, value.id)
                stmt.bindString(2, value.title)
                stmt.bindString(3, value.description)
                stmt.bindLong(4, if (value.isCompleted) 1L else 0L)
                stmt.bindLong(5, value.createdAt)
                if (value.dueDate == null) {
                    stmt.bindNull(6)
                } else {
                    stmt.bindLong(6, value.dueDate)
                }
                stmt.bindLong(7, if (value.isDailyRepeat) 1L else 0L)
            }
        }

    private val __deletionAdapterOfTask: EntityDeletionOrUpdateAdapter<Task> =
        object : EntityDeletionOrUpdateAdapter<Task>(__db) {
            override fun createQuery(): String {
                return "DELETE FROM `tasks` WHERE `id` = ?"
            }

            override fun bind(stmt: SupportSQLiteStatement, value: Task) {
                stmt.bindLong(1, value.id)
            }
        }

    private val __updateAdapterOfTask: EntityDeletionOrUpdateAdapter<Task> =
        object : EntityDeletionOrUpdateAdapter<Task>(__db) {
            override fun createQuery(): String {
                return "UPDATE OR ABORT `tasks` SET `id` = ?,`title` = ?,`description` = ?,`isCompleted` = ?,`createdAt` = ?,`dueDate` = ?,`isDailyRepeat` = ? WHERE `id` = ?"
            }

            override fun bind(stmt: SupportSQLiteStatement, value: Task) {
                stmt.bindLong(1, value.id)
                stmt.bindString(2, value.title)
                stmt.bindString(3, value.description)
                stmt.bindLong(4, if (value.isCompleted) 1L else 0L)
                stmt.bindLong(5, value.createdAt)
                if (value.dueDate == null) {
                    stmt.bindNull(6)
                } else {
                    stmt.bindLong(6, value.dueDate)
                }
                stmt.bindLong(7, if (value.isDailyRepeat) 1L else 0L)
                stmt.bindLong(8, value.id)
            }
        }

    private val __preparedStmtOfDeleteTaskById: SharedSQLiteStatement =
        object : SharedSQLiteStatement(__db) {
            override fun createQuery(): String {
                return "DELETE FROM tasks WHERE id = ?"
            }
        }

    private fun queryAllTasks(): List<Task> {
        val sql = "SELECT * FROM tasks ORDER BY isCompleted ASC, createdAt DESC"
        val query = RoomSQLiteQuery.acquire(sql, 0)
        val cursor: Cursor = __db.query(query)
        return try {
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val titleIndex = cursor.getColumnIndexOrThrow("title")
            val descriptionIndex = cursor.getColumnIndexOrThrow("description")
            val isCompletedIndex = cursor.getColumnIndexOrThrow("isCompleted")
            val createdAtIndex = cursor.getColumnIndexOrThrow("createdAt")
            val dueDateIndex = cursor.getColumnIndexOrThrow("dueDate")
            val isDailyRepeatIndex = cursor.getColumnIndexOrThrow("isDailyRepeat")
            val result = ArrayList<Task>(cursor.count)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val title = cursor.getString(titleIndex)
                val description = cursor.getString(descriptionIndex)
                val isCompleted = cursor.getInt(isCompletedIndex) != 0
                val createdAt = cursor.getLong(createdAtIndex)
                val dueDate = if (cursor.isNull(dueDateIndex)) null else cursor.getLong(dueDateIndex)
                val isDailyRepeat = cursor.getInt(isDailyRepeatIndex) != 0
                result.add(Task(id, title, description, isCompleted, createdAt, dueDate, isDailyRepeat))
            }
            result
        } finally {
            cursor.close()
            query.release()
        }
    }

    private fun queryPendingTasks(): List<Task> {
        val sql = "SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY createdAt DESC"
        val query = RoomSQLiteQuery.acquire(sql, 0)
        val cursor: Cursor = __db.query(query)
        return try {
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val titleIndex = cursor.getColumnIndexOrThrow("title")
            val descriptionIndex = cursor.getColumnIndexOrThrow("description")
            val isCompletedIndex = cursor.getColumnIndexOrThrow("isCompleted")
            val createdAtIndex = cursor.getColumnIndexOrThrow("createdAt")
            val dueDateIndex = cursor.getColumnIndexOrThrow("dueDate")
            val isDailyRepeatIndex = cursor.getColumnIndexOrThrow("isDailyRepeat")
            val result = ArrayList<Task>(cursor.count)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val title = cursor.getString(titleIndex)
                val description = cursor.getString(descriptionIndex)
                val isCompleted = cursor.getInt(isCompletedIndex) != 0
                val createdAt = cursor.getLong(createdAtIndex)
                val dueDate = if (cursor.isNull(dueDateIndex)) null else cursor.getLong(dueDateIndex)
                val isDailyRepeat = cursor.getInt(isDailyRepeatIndex) != 0
                result.add(Task(id, title, description, isCompleted, createdAt, dueDate, isDailyRepeat))
            }
            result
        } finally {
            cursor.close()
            query.release()
        }
    }

    override fun getAllTasks(): Flow<List<Task>> {
        return callbackFlow {
            val observer = object : InvalidationTracker.Observer("tasks") {
                override fun onInvalidated(tables: Set<String>) {
                    trySend(queryAllTasks())
                }
            }
            __db.invalidationTracker.addObserver(observer)
            trySend(queryAllTasks())

            awaitClose {
                __db.invalidationTracker.removeObserver(observer)
            }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)
    }

    override suspend fun getAllTasksList(): List<Task> {
        return queryAllTasks()
    }

    override fun getPendingTasks(): Flow<List<Task>> {
        return callbackFlow {
            val observer = object : InvalidationTracker.Observer("tasks") {
                override fun onInvalidated(tables: Set<String>) {
                    trySend(queryPendingTasks())
                }
            }
            __db.invalidationTracker.addObserver(observer)
            trySend(queryPendingTasks())

            awaitClose {
                __db.invalidationTracker.removeObserver(observer)
            }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)
    }

    override suspend fun getPendingTasksList(): List<Task> {
        return queryPendingTasks()
    }

    override suspend fun getTaskById(id: Long): Task? {
        val sql = "SELECT * FROM tasks WHERE id = ?"
        val query = RoomSQLiteQuery.acquire(sql, 1)
        query.bindLong(1, id)
        __db.assertNotMainThread()
        val cursor: Cursor = __db.query(query)
        return try {
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val titleIndex = cursor.getColumnIndexOrThrow("title")
            val descriptionIndex = cursor.getColumnIndexOrThrow("description")
            val isCompletedIndex = cursor.getColumnIndexOrThrow("isCompleted")
            val createdAtIndex = cursor.getColumnIndexOrThrow("createdAt")
            val dueDateIndex = cursor.getColumnIndexOrThrow("dueDate")
            val isDailyRepeatIndex = cursor.getColumnIndexOrThrow("isDailyRepeat")
            if (cursor.moveToFirst()) {
                val taskId = cursor.getLong(idIndex)
                val title = cursor.getString(titleIndex)
                val description = cursor.getString(descriptionIndex)
                val isCompleted = cursor.getInt(isCompletedIndex) != 0
                val createdAt = cursor.getLong(createdAtIndex)
                val dueDate = if (cursor.isNull(dueDateIndex)) null else cursor.getLong(dueDateIndex)
                val isDailyRepeat = cursor.getInt(isDailyRepeatIndex) != 0
                Task(taskId, title, description, isCompleted, createdAt, dueDate, isDailyRepeat)
            } else {
                null
            }
        } finally {
            cursor.close()
            query.release()
        }
    }

    override suspend fun insertTask(task: Task): Long {
        __db.assertNotMainThread()
        __db.beginTransaction()
        return try {
            val result = __insertionAdapterOfTask.insertAndReturnId(task)
            __db.setTransactionSuccessful()
            __db.invalidationTracker.refreshVersionsAsync()
            result
        } finally {
            __db.endTransaction()
        }
    }

    override suspend fun updateTask(task: Task) {
        __db.assertNotMainThread()
        __db.beginTransaction()
        try {
            __updateAdapterOfTask.handle(task)
            __db.setTransactionSuccessful()
            __db.invalidationTracker.refreshVersionsAsync()
        } finally {
            __db.endTransaction()
        }
    }

    override suspend fun deleteTask(task: Task) {
        __db.assertNotMainThread()
        __db.beginTransaction()
        try {
            __deletionAdapterOfTask.handle(task)
            __db.setTransactionSuccessful()
            __db.invalidationTracker.refreshVersionsAsync()
        } finally {
            __db.endTransaction()
        }
    }

    override suspend fun deleteTaskById(id: Long) {
        __db.assertNotMainThread()
        val stmt = __preparedStmtOfDeleteTaskById.acquire()
        stmt.bindLong(1, id)
        __db.beginTransaction()
        try {
            stmt.executeUpdateDelete()
            __db.setTransactionSuccessful()
            __db.invalidationTracker.refreshVersionsAsync()
        } finally {
            __db.endTransaction()
            __preparedStmtOfDeleteTaskById.release(stmt)
        }
    }
}
