@file:Suppress("ALL")

package com.example.recuerdameahora.data

import androidx.room.DatabaseConfiguration
import androidx.room.InvalidationTracker
import androidx.room.RoomOpenHelper
import androidx.room.util.TableInfo
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper

class AppDatabase_Impl : AppDatabase() {

    @Volatile
    private var _taskDao: TaskDao? = null

    override fun createOpenHelper(config: DatabaseConfiguration): SupportSQLiteOpenHelper {
        val callback = RoomOpenHelper(
            config,
            object : RoomOpenHelper.Delegate(3) {
                override fun createAllTables(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `tasks` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`title` TEXT NOT NULL, " +
                                "`description` TEXT NOT NULL, " +
                                "`isCompleted` INTEGER NOT NULL, " +
                                "`createdAt` INTEGER NOT NULL, " +
                                "`dueDate` INTEGER, " +
                                "`isDailyRepeat` INTEGER NOT NULL)"
                    )
                    db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                    db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'recuerdame_ahora_hash')")
                }

                override fun dropAllTables(db: SupportSQLiteDatabase) {
                    db.execSQL("DROP TABLE IF EXISTS `tasks`")
                }

                override fun onCreate(db: SupportSQLiteDatabase) {
                    config.callbacks?.forEach { it.onCreate(db) }
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    mDatabase = db
                    internalInitInvalidationTracker(db)
                    config.callbacks?.forEach { it.onOpen(db) }
                }

                override fun onPreMigrate(db: SupportSQLiteDatabase) {}
                override fun onPostMigrate(db: SupportSQLiteDatabase) {}

                override fun onValidateSchema(db: SupportSQLiteDatabase): RoomOpenHelper.ValidationResult {
                    val columns = HashMap<String, TableInfo.Column>()
                    columns["id"] = TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["title"] = TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["description"] = TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["isCompleted"] = TableInfo.Column("isCompleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["createdAt"] = TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["dueDate"] = TableInfo.Column("dueDate", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY)
                    columns["isDailyRepeat"] = TableInfo.Column("isDailyRepeat", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY)

                    val foreignKeys = HashSet<TableInfo.ForeignKey>()
                    val indices = HashSet<TableInfo.Index>()
                    val expectedTable = TableInfo("tasks", columns, foreignKeys, indices)
                    val existingTable = TableInfo.read(db, "tasks")

                    return if (expectedTable != existingTable) {
                        RoomOpenHelper.ValidationResult(false, "tasks(com.example.recuerdameahora.data.Task).\n" +
                                " Expected:\n" + expectedTable + "\n Found:\n" + existingTable)
                    } else {
                        RoomOpenHelper.ValidationResult(true, null)
                    }
                }
            },
            "recuerdame_ahora_hash",
            "recuerdame_ahora_legacy_hash"
        )
        val openHelperConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context)
            .name(config.name)
            .callback(callback)
            .build()
        return config.sqliteOpenHelperFactory.create(openHelperConfig)
    }

    override fun createInvalidationTracker(): InvalidationTracker {
        val shadowTablesMap = HashMap<String, String>(0)
        val viewTables = HashMap<String, Set<String>>(0)
        return InvalidationTracker(this, shadowTablesMap, viewTables, "tasks")
    }

    override fun clearAllTables() {
        super.assertNotMainThread()
        val db = super.openHelper.writableDatabase
        try {
            super.beginTransaction()
            db.execSQL("DELETE FROM `tasks`")
            super.setTransactionSuccessful()
        } finally {
            super.endTransaction()
            db.query("PRAGMA wallpaper_checkpoint(FULL)").close()
            if (!db.inTransaction()) {
                db.execSQL("VACUUM")
            }
        }
    }

    override fun taskDao(): TaskDao {
        return _taskDao ?: synchronized(this) {
            _taskDao ?: TaskDao_Impl(this).also { _taskDao = it }
        }
    }
}
