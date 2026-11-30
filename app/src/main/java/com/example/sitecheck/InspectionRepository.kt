package com.sitecheck.app.data.repository

import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.Inspection
import com.sitecheck.app.data.local.InspectionDao
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.io.File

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
        template: AuditTemplate = AuditTemplate.GENERAL_SAFETY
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
        if (template.defaultItems.isNotEmpty()) {
            val items = template.defaultItems.map { title ->
                ChecklistItem(
                    inspectionId = inspectionId,
                    title = title,
                    status = ChecklistItemStatus.NA,
                    severity = DefectSeverity.MEDIUM,
                    notes = ""
                )
            }
            inspectionDao.insertChecklistItems(items)
        }
        return inspectionId
    }

    suspend fun addCustomChecklistItem(inspectionId: Long, title: String): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Checklist item title cannot be blank." }
        return inspectionDao.insertChecklistItem(
            ChecklistItem(
                inspectionId = inspectionId,
                title = cleanTitle,
                status = ChecklistItemStatus.NA,
                severity = DefectSeverity.MEDIUM,
                notes = ""
            )
        )
    }

    suspend fun deleteChecklistItem(item: ChecklistItem) {
        item.photoFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
        inspectionDao.deleteChecklistItemById(item.id)
    }

    suspend fun updateChecklistItemStatus(item: ChecklistItem, newStatus: ChecklistItemStatus) {
        inspectionDao.updateChecklistItem(item.copy(status = newStatus))
    }

    suspend fun updateChecklistItemSeverity(item: ChecklistItem, newSeverity: DefectSeverity) {
        inspectionDao.updateChecklistItem(item.copy(severity = newSeverity))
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
}