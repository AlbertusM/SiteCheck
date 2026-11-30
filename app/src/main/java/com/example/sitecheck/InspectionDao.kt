package com.sitecheck.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {

    @Transaction
    @Query("SELECT * FROM inspections ORDER BY createdAtEpochMs DESC")
    fun observeInspectionsWithItems(): Flow<List<InspectionWithItems>>

    @Transaction
    @Query("SELECT * FROM inspections WHERE id = :inspectionId LIMIT 1")
    fun observeInspectionWithItems(inspectionId: Long): Flow<InspectionWithItems?>

    @Query("SELECT * FROM inspections WHERE id = :inspectionId LIMIT 1")
    suspend fun getInspectionById(inspectionId: Long): Inspection?

    @Transaction
    @Query("SELECT * FROM inspections WHERE syncStatus = 'PENDING' ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingInspectionsWithItems(): List<InspectionWithItems>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInspection(inspection: Inspection): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItem>)

    @Update
    suspend fun updateInspection(inspection: Inspection)

    @Query("UPDATE inspections SET syncStatus = :syncStatus WHERE id = :inspectionId")
    suspend fun updateSyncStatus(inspectionId: Long, syncStatus: SyncStatus)

    @Query("UPDATE inspections SET signatureFilePath = :signatureFilePath WHERE id = :inspectionId")
    suspend fun updateSignaturePath(inspectionId: Long, signatureFilePath: String?)

    @Query("UPDATE inspections SET managerSignatureFilePath = :managerSignatureFilePath WHERE id = :inspectionId")
    suspend fun updateManagerSignaturePath(inspectionId: Long, managerSignatureFilePath: String?)

    @Query("UPDATE inspections SET managerRemarks = :managerRemarks WHERE id = :inspectionId")
    suspend fun updateManagerRemarks(inspectionId: Long, managerRemarks: String)

    @Update
    suspend fun updateChecklistItem(item: ChecklistItem)

    @Query("UPDATE checklist_items SET photoFilePath = :photoFilePath WHERE id = :itemId")
    suspend fun updateChecklistItemPhoto(itemId: Long, photoFilePath: String?)

    @Query("DELETE FROM checklist_items WHERE id = :itemId")
    suspend fun deleteChecklistItemById(itemId: Long)

    @Delete
    suspend fun deleteInspection(inspection: Inspection)

    @Query("DELETE FROM inspections WHERE id = :inspectionId")
    suspend fun deleteInspectionById(inspectionId: Long)
}