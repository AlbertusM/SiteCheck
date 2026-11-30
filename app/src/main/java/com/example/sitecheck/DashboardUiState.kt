package com.sitecheck.app.ui.dashboard

import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.repository.AuditTemplate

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
    val totalCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val isSyncQueuedOrRunning: Boolean = false,
    val syncStatusMessage: String? = null,
    val formState: NewInspectionFormState = NewInspectionFormState()
)