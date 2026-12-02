package com.sitecheck.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Inspection::class,
        ChecklistItem::class,
        CustomTemplate::class,
        CustomTemplateItem::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(SiteCheckConverters::class)
abstract class SiteCheckDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
    abstract fun customTemplateDao(): CustomTemplateDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN severity TEXT NOT NULL DEFAULT 'MEDIUM'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inspections ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE inspections ADD COLUMN longitude REAL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN remediationWindow TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN assigneeName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_template_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        templateId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        FOREIGN KEY(templateId) REFERENCES custom_templates(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_template_items_templateId ON custom_template_items(templateId)")
            }
        }

        fun getInstance(context: Context): SiteCheckDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SiteCheckDatabase::class.java,
                    "sitecheck.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}