package com.sitecheck.app.ui.detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.RemediationWindow
import com.sitecheck.app.data.location.LocationProvider
import com.sitecheck.app.data.pdf.InspectionPdfGenerator
import com.sitecheck.app.data.repository.InspectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PdfExportUiState(
    val isGenerating: Boolean = false,
    val exportedUri: Uri? = null,
    val errorMessage: String? = null
)

class InspectionDetailViewModel(
    private val inspectionId: Long,
    private val repository: InspectionRepository,
    private val pdfGenerator: InspectionPdfGenerator
) : ViewModel() {

    val inspectionDetail: StateFlow<InspectionWithItems?> =
        repository.observeInspectionDetail(inspectionId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = null
            )

    private val _pdfExportState = MutableStateFlow(PdfExportUiState())
    val pdfExportState: StateFlow<PdfExportUiState> = _pdfExportState.asStateFlow()

    fun addCustomItem(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addCustomChecklistItem(inspectionId, title)
        }
    }

    fun deleteChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            repository.deleteChecklistItem(item)
        }
    }

    fun setItemStatus(item: ChecklistItem, status: ChecklistItemStatus) {
        viewModelScope.launch {
            repository.updateChecklistItemStatus(item, status)
        }
    }

    fun setItemSeverity(item: ChecklistItem, severity: DefectSeverity) {
        viewModelScope.launch {
            repository.updateChecklistItemSeverity(item, severity)
        }
    }

    fun setItemRemediationWindow(item: ChecklistItem, window: RemediationWindow) {
        viewModelScope.launch {
            repository.updateChecklistItemRemediation(
                item = item,
                remediationWindow = window,
                assigneeName = item.assigneeName
            )
        }
    }

    fun updateItemAssignee(item: ChecklistItem, assigneeName: String) {
        viewModelScope.launch {
            repository.updateChecklistItemRemediation(
                item = item,
                remediationWindow = item.remediationWindow,
                assigneeName = assigneeName
            )
        }
    }

    fun updateItemNotes(item: ChecklistItem, notes: String) {
        viewModelScope.launch {
            repository.updateChecklistItemNotes(item, notes)
        }
    }

    fun attachItemPhoto(itemId: Long, filePath: String) {
        viewModelScope.launch {
            _pdfExportState.update { it.copy(errorMessage = null) }
            repository.updateChecklistItemPhoto(itemId, filePath)
        }
    }

    fun applyPhotoAnnotation(item: ChecklistItem, annotatedFilePath: String) {
        viewModelScope.launch {
            repository.replaceChecklistItemPhotoWithAnnotated(item, annotatedFilePath)
        }
    }

    fun removeItemPhoto(item: ChecklistItem) {
        viewModelScope.launch {
            item.photoFilePath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            }
            repository.updateChecklistItemPhoto(item.id, null)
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

    fun saveManagerSignaturePath(filePath: String) {
        viewModelScope.launch {
            repository.updateManagerSignatureFilePath(inspectionId, filePath)
        }
    }

    fun clearManagerSignaturePath() {
        viewModelScope.launch {
            repository.updateManagerSignatureFilePath(inspectionId, null)
        }
    }

    fun updateManagerRemarks(remarks: String) {
        viewModelScope.launch {
            repository.updateManagerRemarks(inspectionId, remarks)
        }
    }

    fun captureGpsLocation(locationProvider: LocationProvider) {
        viewModelScope.launch {
            val coords = locationProvider.getCurrentCoordinates() ?: return@launch
            repository.updateCoordinates(inspectionId, coords.latitude, coords.longitude)
        }
    }

    fun reInspectCurrent(locationProvider: LocationProvider, onDuplicated: (Long) -> Unit) {
        val current = inspectionDetail.value ?: return
        viewModelScope.launch {
            val coords = locationProvider.getCurrentCoordinates()
            val newId = repository.duplicateForReInspection(
                source = current,
                latitude = coords?.latitude,
                longitude = coords?.longitude
            )
            onDuplicated(newId)
        }
    }

    fun generatePdfReport() {
        val currentDetail = inspectionDetail.value ?: return
        if (_pdfExportState.value.isGenerating) return

        val missingPhotoCount = currentDetail.itemsMissingRequiredPhoto().size
        if (missingPhotoCount > 0) {
            _pdfExportState.update {
                it.copy(
                    errorMessage = "Photo required on every PASS or FAIL item ($missingPhotoCount missing) before exporting."
                )
            }
            return
        }

        viewModelScope.launch {
            _pdfExportState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val uri = pdfGenerator.generateReport(currentDetail)
                _pdfExportState.update {
                    it.copy(isGenerating = false, exportedUri = uri)
                }
            } catch (ex: Exception) {
                _pdfExportState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = "PDF generation failed: ${ex.message}"
                    )
                }
            }
        }
    }

    fun consumeExportedPdfUri() {
        _pdfExportState.update { it.copy(exportedUri = null) }
    }

    companion object {
        fun provideFactory(
            inspectionId: Long,
            repository: InspectionRepository,
            pdfGenerator: InspectionPdfGenerator
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InspectionDetailViewModel(inspectionId, repository, pdfGenerator) as T
            }
        }
    }
}