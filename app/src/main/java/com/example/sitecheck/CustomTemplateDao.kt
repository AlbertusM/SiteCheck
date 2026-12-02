package com.sitecheck.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomTemplateDao {

    @Transaction
    @Query("SELECT * FROM custom_templates ORDER BY name ASC")
    fun observeTemplatesWithItems(): Flow<List<CustomTemplateWithItems>>

    @Transaction
    @Query("SELECT * FROM custom_templates WHERE id = :templateId LIMIT 1")
    suspend fun getTemplateWithItems(templateId: Long): CustomTemplateWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: CustomTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateItems(items: List<CustomTemplateItem>)

    @Query("DELETE FROM custom_templates WHERE id = :templateId")
    suspend fun deleteTemplateById(templateId: Long)
}