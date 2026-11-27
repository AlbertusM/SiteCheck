package com.sitecheck.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.repository.InspectionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InspectionDetailViewModel(
    private val inspectionId: Long,
    private val repository: InspectionRepository
) : ViewModel() {

    val inspectionDetail: StateFlow<InspectionWithItems?> =
        repository.observeInspectionDetail(inspectionId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = null
            )

    fun setItemStatus(item: ChecklistItem, status: ChecklistItemStatus) {
        viewModelScope.launch {
            repository.updateChecklistItemStatus(item, status)
        }
    }

    fun updateItemNotes(item: ChecklistItem, notes: String) {
        viewModelScope.launch {
            repository.updateChecklistItemNotes(item, notes)
        }
    }

    fun saveSignaturePath(filePath: String) {
        viewModelScope.launch {
            repository.updateSignatureFilePath(inspectionId, filePath)
        }
    }

    fun clearSignaturePath() {
        viewModelScope.launch {
            repository.updateSignatureFilePath(inspectionId, null)
        }
    }

    companion object {
        fun provideFactory(
            inspectionId: Long,
            repository: InspectionRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InspectionDetailViewModel(inspectionId, repository) as T
            }
        }
    }
}