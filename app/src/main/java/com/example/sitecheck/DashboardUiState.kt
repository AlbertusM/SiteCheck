package com.sitecheck.app.ui.dashboard

import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.SyncStatus
import com.sitecheck.app.data.repository.AuditTemplate

enum class DashboardFilter(val label: String) {
    ALL("All"),
    PENDING_SYNC("Pending Sync"),
    HAS_FAILURES("Has Failures")
}

data class NewInspectionFormState(
    val siteName: String = "",
    val siteAddress: String = "",
    val inspectorName: String = "",
    val siteManagerName: String = "",
    val siteManagerContact: String = "",
    val selectedTemplate: AuditTemplate = AuditTemplate.GENERAL_SAFETY,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

data class DashboardUiState(
    val inspections: List<InspectionWithItems> = emptyList(),
    val filteredInspections: List<InspectionWithItems> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: DashboardFilter = DashboardFilter.ALL,
    val totalCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val criticalDefectCount: Int = 0,
    val isSyncQueuedOrRunning: Boolean = false,
    val syncStatusMessage: String? = null,
    val formState: NewInspectionFormState = NewInspectionFormState()
) {
    companion object {
        fun computeFiltered(
            inspections: List<InspectionWithItems>,
            query: String,
            filter: DashboardFilter
        ): List<InspectionWithItems> {
            val cleanQuery = query.trim().lowercase()
            return inspections.filter { record ->
                val matchesFilter = when (filter) {
                    DashboardFilter.ALL -> true
                    DashboardFilter.PENDING_SYNC -> record.inspection.syncStatus == SyncStatus.PENDING
                    DashboardFilter.HAS_FAILURES -> record.items.any { it.status == ChecklistItemStatus.FAIL }
                }
                if (!matchesFilter) return@filter false

                if (cleanQuery.isEmpty()) return@filter true

                record.inspection.siteName.lowercase().contains(cleanQuery) ||
                        record.inspection.siteAddress.lowercase().contains(cleanQuery) ||
                        record.inspection.inspectorName.lowercase().contains(cleanQuery) ||
                        record.inspection.siteManagerName.lowercase().contains(cleanQuery)
            }
        }

        fun countCriticalDefects(inspections: List<InspectionWithItems>): Int =
            inspections.sumOf { record ->
                record.items.count {
                    it.status == ChecklistItemStatus.FAIL && it.severity == DefectSeverity.CRITICAL
                }
            }
    }
}