package com.sitecheck.app.data.repository

import android.content.Context
import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.CustomTemplate
import com.sitecheck.app.data.local.CustomTemplateDao
import com.sitecheck.app.data.local.CustomTemplateItem
import com.sitecheck.app.data.local.CustomTemplateWithItems
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.Inspection
import com.sitecheck.app.data.local.InspectionDao
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.RemediationWindow
import com.sitecheck.app.data.local.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.io.File

class InspectionRepository(
    private val inspectionDao: InspectionDao,
    private val customTemplateDao: CustomTemplateDao,
    private val appContext: Context? = null
) {
    fun observeInspections(): Flow<List<InspectionWithItems>> =
        inspectionDao.observeInspectionsWithItems()

    fun observeInspectionDetail(inspectionId: Long): Flow<InspectionWithItems?> =
        inspectionDao.observeInspectionWithItems(inspectionId)

    fun observeCustomTemplates(): Flow<List<CustomTemplateWithItems>> =
        customTemplateDao.observeTemplatesWithItems()

    suspend fun createCustomTemplate(
        name: String,
        description: String,
        itemTitles: List<String>
    ): Long {
        val cleanName = name.trim()
        val cleanItems = itemTitles.map { it.trim() }.filter { it.isNotEmpty() }
        require(cleanName.isNotEmpty()) { "Template name cannot be blank." }
        require(cleanItems.isNotEmpty()) { "At least one checklist item is required." }

        val templateId = customTemplateDao.insertTemplate(
            CustomTemplate(
                name = cleanName,
                description = description.trim()
            )
        )
        customTemplateDao.insertTemplateItems(
            cleanItems.map { title ->
                CustomTemplateItem(
                    templateId = templateId,
                    title = title
                )
            }
        )
        return templateId
    }

    suspend fun deleteCustomTemplate(templateId: Long) {
        customTemplateDao.deleteTemplateById(templateId)
    }

    suspend fun getPendingInspectionsForSync(): List<InspectionWithItems> =
        inspectionDao.getPendingInspectionsWithItems()

    suspend fun createInspection(
        siteName: String,
        siteAddress: String,
        inspectorName: String,
        siteManagerName: String,
        siteManagerContact: String,
        latitude: Double? = null,
        longitude: Double? = null,
        template: AuditTemplate = AuditTemplate.GENERAL_SAFETY
    ): Long {
        val inspection = Inspection(
            siteName = siteName.trim(),
            siteAddress = siteAddress.trim(),
            inspectorName = inspectorName.trim(),
            siteManagerName = siteManagerName.trim(),
            siteManagerContact = siteManagerContact.trim(),
            latitude = latitude,
            longitude = longitude,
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
                    remediationWindow = RemediationWindow.NONE,
                    assigneeName = "",
                    notes = ""
                )
            }
            inspectionDao.insertChecklistItems(items)
        }
        return inspectionId
    }

    suspend fun createInspectionFromCustomTemplate(
        siteName: String,
        siteAddress: String,
        inspectorName: String,
        siteManagerName: String,
        siteManagerContact: String,
        latitude: Double? = null,
        longitude: Double? = null,
        customTemplateId: Long
    ): Long {
        val templateBundle = customTemplateDao.getTemplateWithItems(customTemplateId)
        val inspection = Inspection(
            siteName = siteName.trim(),
            siteAddress = siteAddress.trim(),
            inspectorName = inspectorName.trim(),
            siteManagerName = siteManagerName.trim(),
            siteManagerContact = siteManagerContact.trim(),
            latitude = latitude,
            longitude = longitude,
            createdAtEpochMs = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        val inspectionId = inspectionDao.insertInspection(inspection)
        if (templateBundle != null && templateBundle.items.isNotEmpty()) {
            val items = templateBundle.items.map { tmplItem ->
                ChecklistItem(
                    inspectionId = inspectionId,
                    title = tmplItem.title,
                    status = ChecklistItemStatus.NA,
                    severity = DefectSeverity.MEDIUM,
                    remediationWindow = RemediationWindow.NONE,
                    assigneeName = "",
                    notes = ""
                )
            }
            inspectionDao.insertChecklistItems(items)
        }
        return inspectionId
    }

    suspend fun duplicateForReInspection(
        source: InspectionWithItems,
        latitude: Double? = null,
        longitude: Double? = null
    ): Long {
        val newInspection = Inspection(
            siteName = source.inspection.siteName,
            siteAddress = source.inspection.siteAddress,
            inspectorName = source.inspection.inspectorName,
            siteManagerName = source.inspection.siteManagerName,
            siteManagerContact = source.inspection.siteManagerContact,
            latitude = latitude ?: source.inspection.latitude,
            longitude = longitude ?: source.inspection.longitude,
            createdAtEpochMs = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        val newId = inspectionDao.insertInspection(newInspection)
        if (source.items.isNotEmpty()) {
            val clonedItems = source.items.map { prev ->
                val carryNote = if (prev.status == ChecklistItemStatus.FAIL) {
                    if (prev.notes.isNotBlank()) "Prev FAIL (${prev.severity.name}): ${prev.notes}"
                    else "Prev FAIL (${prev.severity.name}) - verify fix"
                } else {
                    ""
                }
                ChecklistItem(
                    inspectionId = newId,
                    title = prev.title,
                    status = ChecklistItemStatus.NA,
                    severity = prev.severity,
                    remediationWindow = prev.remediationWindow,
                    assigneeName = prev.assigneeName,
                    notes = carryNote,
                    photoFilePath = null
                )
            }
            inspectionDao.insertChecklistItems(clonedItems)
        }
        return newId
    }

    suspend fun updateCoordinates(inspectionId: Long, latitude: Double, longitude: Double) {
        val existing = inspectionDao.getInspectionById(inspectionId) ?: return
        inspectionDao.updateInspection(
            existing.copy(latitude = latitude, longitude = longitude)
        )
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
                remediationWindow = RemediationWindow.NONE,
                assigneeName = "",
                notes = ""
            )
        )
    }

    suspend fun deleteChecklistItem(item: ChecklistItem) {
        deleteFileIfExists(item.photoFilePath)
        inspectionDao.deleteChecklistItemById(item.id)
    }

    suspend fun updateChecklistItemStatus(item: ChecklistItem, newStatus: ChecklistItemStatus) {
        inspectionDao.updateChecklistItem(item.copy(status = newStatus))
    }

    suspend fun updateChecklistItemSeverity(item: ChecklistItem, newSeverity: DefectSeverity) {
        inspectionDao.updateChecklistItem(item.copy(severity = newSeverity))
    }

    suspend fun updateChecklistItemRemediation(
        item: ChecklistItem,
        remediationWindow: RemediationWindow,
        assigneeName: String
    ) {
        inspectionDao.updateChecklistItem(
            item.copy(
                remediationWindow = remediationWindow,
                assigneeName = assigneeName.trim()
            )
        )
    }

    suspend fun updateChecklistItemNotes(item: ChecklistItem, notes: String) {
        inspectionDao.updateChecklistItem(item.copy(notes = notes))
    }

    suspend fun updateChecklistItemPhoto(itemId: Long, photoFilePath: String?) {
        inspectionDao.updateChecklistItemPhoto(itemId, photoFilePath)
    }

    suspend fun replaceChecklistItemPhotoWithAnnotated(item: ChecklistItem, newAnnotatedPath: String) {
        val oldPath = item.photoFilePath
        inspectionDao.updateChecklistItemPhoto(item.id, newAnnotatedPath)
        if (!oldPath.isNullOrBlank() && oldPath != newAnnotatedPath) {
            deleteFileIfExists(oldPath)
        }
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
        val existing = inspectionDao.getInspectionById(inspectionId)
        deleteFileIfExists(existing?.signatureFilePath)
        deleteFileIfExists(existing?.managerSignatureFilePath)

        appContext?.let { ctx ->
            val photosDir = File(ctx.filesDir, "photos")
            photosDir.listFiles { f -> f.name.startsWith("defect_${inspectionId}_") || f.name.startsWith("annotated_") }
                ?.forEach { it.delete() }

            val reportsDir = File(ctx.filesDir, "reports")
            reportsDir.listFiles { f -> f.name.startsWith("SiteCheck_Audit_${inspectionId}_") }
                ?.forEach { it.delete() }
        }

        inspectionDao.deleteInspectionById(inspectionId)
    }

    private fun deleteFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        if (file.exists()) {
            file.delete()
        }
    }
}