package com.sitecheck.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Inspection::class, ChecklistItem::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(SiteCheckConverters::class)
abstract class SiteCheckDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao

    companion object {
        @Volatile
        private var INSTANCE: SiteCheckDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inspections ADD COLUMN siteManagerName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE inspections ADD COLUMN siteManagerContact TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE inspections ADD COLUMN managerRemarks TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE inspections ADD COLUMN managerSignatureFilePath TEXT")
            }
        }

        fun getInstance(context: Context): SiteCheckDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SiteCheckDatabase::class.java,
                    "sitecheck.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}