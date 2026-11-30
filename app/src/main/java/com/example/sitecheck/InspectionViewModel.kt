package com.sitecheck.app.ui.inspection

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.sitecheck.app.data.local.Inspection
import com.sitecheck.app.data.local.SyncStatus
import com.sitecheck.app.data.repository.AuditTemplate
import com.sitecheck.app.data.repository.InspectionRepository
import com.sitecheck.app.data.sync.InspectionSyncWorker
import com.sitecheck.app.ui.dashboard.DashboardFilter
import com.sitecheck.app.ui.dashboard.DashboardUiState
import com.sitecheck.app.ui.dashboard.NewInspectionFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class SyncTrackerState(
    val isActive: Boolean = false,
    val message: String? = null
)

class InspectionViewModel(
    private val appContext: Context,
    private val repository: InspectionRepository
) : ViewModel() {

    private val _formState = MutableStateFlow(NewInspectionFormState())
    private val _syncTracker = MutableStateFlow(SyncTrackerState())
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(DashboardFilter.ALL)

    init {
        viewModelScope.launch {
            InspectionSyncWorker.observeWorkInfos(appContext).collect { workInfos ->
                val latest = workInfos.firstOrNull()
                val active = InspectionSyncWorker.isSyncRunning(workInfos)
                val statusMessage = when (latest?.state) {
                    WorkInfo.State.ENQUEUED -> "Queued sync (waiting for network)..."
                    WorkInfo.State.RUNNING -> "Syncing pending inspections..."
                    WorkInfo.State.SUCCEEDED -> "Pending inspections synced."
                    WorkInfo.State.FAILED -> "Sync failed after retries."
                    WorkInfo.State.CANCELLED -> "Sync cancelled."
                    WorkInfo.State.BLOCKED, null -> null
                }
                _syncTracker.value = SyncTrackerState(
                    isActive = active,
                    message = statusMessage
                )
            }
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeInspections(),
        _formState,
        _syncTracker,
        _searchQuery,
        _activeFilter
    ) { inspections, form, sync, query, filter ->
        DashboardUiState(
            inspections = inspections,
            filteredInspections = DashboardUiState.computeFiltered(inspections, query, filter),
            searchQuery = query,
            activeFilter = filter,
            totalCount = inspections.size,
            pendingSyncCount = inspections.count { it.inspection.syncStatus == SyncStatus.PENDING },
            criticalDefectCount = DashboardUiState.countCriticalDefects(inspections),
            isSyncQueuedOrRunning = sync.isActive,
            syncStatusMessage = sync.message,
            formState = form
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: DashboardFilter) {
        _activeFilter.value = filter
    }

    fun onSiteNameChange(value: String) {
        _formState.update { it.copy(siteName = value, errorMessage = null) }
    }

    fun onSiteAddressChange(value: String) {
        _formState.update { it.copy(siteAddress = value, errorMessage = null) }
    }

    fun onInspectorNameChange(value: String) {
        _formState.update { it.copy(inspectorName = value, errorMessage = null) }
    }

    fun onSiteManagerNameChange(value: String) {
        _formState.update { it.copy(siteManagerName = value, errorMessage = null) }
    }

    fun onSiteManagerContactChange(value: String) {
        _formState.update { it.copy(siteManagerContact = value, errorMessage = null) }
    }

    fun onTemplateSelected(template: AuditTemplate) {
        _formState.update { it.copy(selectedTemplate = template, errorMessage = null) }
    }

    fun saveInspection(onCreated: (Long) -> Unit = {}) {
        val current = _formState.value
        if (current.siteName.isBlank()) {
            _formState.update { it.copy(errorMessage = "Site name is required.") }
            return
        }
        if (current.siteAddress.isBlank()) {
            _formState.update { it.copy(errorMessage = "Site address is required.") }
            return
        }
        if (current.inspectorName.isBlank()) {
            _formState.update { it.copy(errorMessage = "Inspector name is required.") }
            return
        }
        if (current.siteManagerName.isBlank()) {
            _formState.update { it.copy(errorMessage = "Site manager / supervisor name is required.") }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null) }
            val createdId = repository.createInspection(
                siteName = current.siteName,
                siteAddress = current.siteAddress,
                inspectorName = current.inspectorName,
                siteManagerName = current.siteManagerName,
                siteManagerContact = current.siteManagerContact,
                template = current.selectedTemplate
            )
            _formState.value = NewInspectionFormState()
            onCreated(createdId)
        }
    }

    fun triggerBackgroundSync() {
        InspectionSyncWorker.enqueueSync(appContext)
    }

    fun toggleSyncStatus(inspection: Inspection) {
        viewModelScope.launch {
            repository.toggleSyncStatus(inspection)
        }
    }

    fun deleteInspection(inspectionId: Long) {
        viewModelScope.launch {
            repository.deleteInspection(inspectionId)
        }
    }

    companion object {
        fun provideFactory(
            appContext: Context,
            repository: InspectionRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InspectionViewModel(appContext.applicationContext, repository) as T
            }
        }
    }
}