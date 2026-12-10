package com.zhengxu.snapreview.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Entry::class, ReviewEvent::class, AgentStepEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao
    abstract fun reviewEventDao(): ReviewEventDao
    abstract fun agentStepDao(): AgentStepDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Thread-safe Singleton (EE5415 L05/L06). */
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "snapreview.db"
                ).build().also { INSTANCE = it }
            }
    }
}
