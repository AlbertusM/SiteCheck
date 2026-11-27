package com.sitecheck.app.ui.inspection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sitecheck.app.data.local.Inspection
import com.sitecheck.app.data.local.SyncStatus
import com.sitecheck.app.data.repository.InspectionRepository
import com.sitecheck.app.ui.dashboard.DashboardUiState
import com.sitecheck.app.ui.dashboard.NewInspectionFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InspectionViewModel(
    private val repository: InspectionRepository
) : ViewModel() {

    private val _formState = MutableStateFlow(NewInspectionFormState())

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeInspections(),
        _formState
    ) { inspections, form ->
        DashboardUiState(
            inspections = inspections,
            totalCount = inspections.size,
            pendingSyncCount = inspections.count { it.inspection.syncStatus == SyncStatus.PENDING },
            formState = form
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState()
    )

    fun onSiteNameChange(value: String) {
        _formState.update { it.copy(siteName = value, errorMessage = null) }
    }

    fun onSiteAddressChange(value: String) {
        _formState.update { it.copy(siteAddress = value, errorMessage = null) }
    }

    fun onInspectorNameChange(value: String) {
        _formState.update { it.copy(inspectorName = value, errorMessage = null) }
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

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null) }
            val createdId = repository.createInspection(
                siteName = current.siteName,
                siteAddress = current.siteAddress,
                inspectorName = current.inspectorName
            )
            _formState.value = NewInspectionFormState()
            onCreated(createdId)
        }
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
        fun provideFactory(repository: InspectionRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InspectionViewModel(repository) as T
                }
            }
    }
}