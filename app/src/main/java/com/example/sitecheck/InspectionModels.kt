package com.sitecheck.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter

enum class SyncStatus {
    PENDING,
    SYNCED
}

enum class ChecklistItemStatus {
    PASS,
    FAIL,
    NA
}

enum class DefectSeverity {
    LOW,
    MEDIUM,
    CRITICAL
}

enum class RemediationWindow(val label: String, val durationMs: Long?) {
    NONE("No Due Date", null),
    HOURS_24("24 Hours", 24L * 60L * 60L * 1000L),
    DAYS_7("7 Days", 7L * 24L * 60L * 60L * 1000L),
    DAYS_30("30 Days", 30L * 24L * 60L * 60L * 1000L)
}

@Entity(tableName = "inspections")
data class Inspection(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val siteName: String,
    val siteAddress: String,
    val inspectorName: String,
    val siteManagerName: String = "",
    val siteManagerContact: String = "",
    val managerRemarks: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val signatureFilePath: String? = null,
    val managerSignatureFilePath: String? = null
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = Inspection::class,
            parentColumns = ["id"],
            childColumns = ["inspectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("inspectionId")]
)
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val inspectionId: Long,
    val title: String,
    val status: ChecklistItemStatus = ChecklistItemStatus.NA,
    val severity: DefectSeverity = DefectSeverity.MEDIUM,
    val remediationWindow: RemediationWindow = RemediationWindow.NONE,
    val assigneeName: String = "",
    val notes: String = "",
    val photoFilePath: String? = null
) {
    fun requiresPhotoEvidence(): Boolean =
        status == ChecklistItemStatus.PASS || status == ChecklistItemStatus.FAIL

    fun isMissingRequiredPhoto(): Boolean =
        requiresPhotoEvidence() && photoFilePath.isNullOrBlank()

    fun dueDateEpochMs(inspectionCreatedAtEpochMs: Long): Long? =
        remediationWindow.durationMs?.let { inspectionCreatedAtEpochMs + it }
}

data class InspectionWithItems(
    @Embedded val inspection: Inspection,
    @Relation(
        parentColumn = "id",
        entityColumn = "inspectionId"
    )
    val items: List<ChecklistItem>
) {
    fun itemsMissingRequiredPhoto(): List<ChecklistItem> =
        items.filter { it.isMissingRequiredPhoto() }

    fun hasRequiredPhotosForSubmission(): Boolean =
        itemsMissingRequiredPhoto().isEmpty()
}

class SiteCheckConverters {
    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)

    @TypeConverter
    fun fromChecklistItemStatus(value: ChecklistItemStatus): String = value.name

    @TypeConverter
    fun toChecklistItemStatus(value: String): ChecklistItemStatus = ChecklistItemStatus.valueOf(value)

    @TypeConverter
    fun fromDefectSeverity(value: DefectSeverity): String = value.name

    @TypeConverter
    fun toDefectSeverity(value: String): DefectSeverity = DefectSeverity.valueOf(value)

    @TypeConverter
    fun fromRemediationWindow(value: RemediationWindow): String = value.name

    @TypeConverter
    fun toRemediationWindow(value: String): RemediationWindow = RemediationWindow.valueOf(value)
}