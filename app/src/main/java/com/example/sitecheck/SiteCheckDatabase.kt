package com.sitecheck.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Inspection::class, ChecklistItem::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(SiteCheckConverters::class)
abstract class SiteCheckDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao

    companion object {
        @Volatile
        private var INSTANCE: SiteCheckDatabase? = null

        fun getInstance(context: Context): SiteCheckDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SiteCheckDatabase::class.java,
                    "sitecheck.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}