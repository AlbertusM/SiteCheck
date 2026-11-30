package com.sitecheck.app.data.repository

import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.Inspection
import com.sitecheck.app.data.local.InspectionDao
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.SyncStatus
import kotlinx.coroutines.flow.Flow

class InspectionRepository(
    private val inspectionDao: InspectionDao
) {
    fun observeInspections(): Flow<List<InspectionWithItems>> =
        inspectionDao.observeInspectionsWithItems()

    fun observeInspectionDetail(inspectionId: Long): Flow<InspectionWithItems?> =
        inspectionDao.observeInspectionWithItems(inspectionId)

    suspend fun getPendingInspectionsForSync(): List<InspectionWithItems> =
        inspectionDao.getPendingInspectionsWithItems()

    suspend fun createInspection(
        siteName: String,
        siteAddress: String,
        inspectorName: String,
        siteManagerName: String,
        siteManagerContact: String,
        defaultChecklistTitles: List<String> = DEFAULT_SAFETY_CHECKLIST
    ): Long {
        val inspection = Inspection(
            siteName = siteName.trim(),
            siteAddress = siteAddress.trim(),
            inspectorName = inspectorName.trim(),
            siteManagerName = siteManagerName.trim(),
            siteManagerContact = siteManagerContact.trim(),
            createdAtEpochMs = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        val inspectionId = inspectionDao.insertInspection(inspection)
        val items = defaultChecklistTitles.map { title ->
            ChecklistItem(
                inspectionId = inspectionId,
                title = title,
                status = ChecklistItemStatus.NA,
                notes = ""
            )
        }
        inspectionDao.insertChecklistItems(items)
        return inspectionId
    }

    suspend fun updateChecklistItemStatus(item: ChecklistItem, newStatus: ChecklistItemStatus) {
        inspectionDao.updateChecklistItem(item.copy(status = newStatus))
    }

    suspend fun updateChecklistItemNotes(item: ChecklistItem, notes: String) {
        inspectionDao.updateChecklistItem(item.copy(notes = notes))
    }

    suspend fun updateChecklistItemPhoto(itemId: Long, photoFilePath: String?) {
        inspectionDao.updateChecklistItemPhoto(itemId, photoFilePath)
    }

    suspend fun updateSignatureFilePath(inspectionId: Long, signatureFilePath: String?) {
        inspectionDao.updateSignaturePath(inspectionId, signatureFilePath)
    }

    suspend fun updateManagerSignatureFilePath(inspectionId: Long, managerSignatureFilePath: String?) {
        inspectionDao.updateManagerSignaturePath(inspectionId, managerSignatureFilePath)
    }

    suspend fun updateManagerRemarks(inspectionId: Long, remarks: String) {
        inspectionDao.updateManagerRemarks(inspectionId, remarks)
    }

    suspend fun markInspectionSynced(inspectionId: Long) {
        inspectionDao.updateSyncStatus(inspectionId, SyncStatus.SYNCED)
    }

    suspend fun toggleSyncStatus(inspection: Inspection) {
        val nextStatus = when (inspection.syncStatus) {
            SyncStatus.PENDING -> SyncStatus.SYNCED
            SyncStatus.SYNCED -> SyncStatus.PENDING
        }
        inspectionDao.updateInspection(inspection.copy(syncStatus = nextStatus))
    }

    suspend fun deleteInspection(inspectionId: Long) {
        inspectionDao.deleteInspectionById(inspectionId)
    }

    companion object {
        val DEFAULT_SAFETY_CHECKLIST = listOf(
            "Emergency exits unobstructed & clearly signed",
            "Fire extinguishers inspected, tagged & accessible",
            "Electrical panels & circuit breakers labeled and enclosed",
            "Walkways, stairs & handrails free of slip/trip hazards",
            "First-aid kit stocked & site safety signage visible"
        )
    }
}