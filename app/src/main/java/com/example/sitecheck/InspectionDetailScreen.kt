package com.sitecheck.app.ui.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.data.local.RemediationWindow
import com.sitecheck.app.ui.theme.AuditFailRed
import com.sitecheck.app.ui.theme.AuditPassGreen
import com.sitecheck.app.ui.theme.AuditPendingAmber
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectionDetailScreen(
    detail: InspectionWithItems?,
    pdfExportState: PdfExportUiState,
    onNavigateBack: () -> Unit,
    onAddCustomItem: (String) -> Unit,
    onDeleteChecklistItem: (ChecklistItem) -> Unit,
    onItemStatusChange: (ChecklistItem, ChecklistItemStatus) -> Unit,
    onItemSeverityChange: (ChecklistItem, DefectSeverity) -> Unit,
    onItemRemediationWindowChange: (ChecklistItem, RemediationWindow) -> Unit,
    onItemAssigneeChange: (ChecklistItem, String) -> Unit,
    onItemNotesChange: (ChecklistItem, String) -> Unit,
    onCapturePhotoClick: (ChecklistItem) -> Unit,
    onPhotoAnnotated: (ChecklistItem, String) -> Unit,
    onRemovePhotoClick: (ChecklistItem) -> Unit,
    onSignatureSaved: (String) -> Unit,
    onClearSignature: () -> Unit,
    onManagerSignatureSaved: (String) -> Unit,
    onClearManagerSignature: () -> Unit,
    onManagerRemarksChange: (String) -> Unit,
    onStampGpsClick: () -> Unit,
    onReInspectClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onConsumeExportedPdf: () -> Unit
) {
    val context = LocalContext.current
    var showAddItemDialog by remember { mutableStateOf(false) }
    var newItemTitle by remember { mutableStateOf("") }
    var itemBeingAnnotated by remember { mutableStateOf<ChecklistItem?>(null) }

    val activeAnnotationItem = itemBeingAnnotated
    val activeAnnotationPath = activeAnnotationItem?.photoFilePath
    if (activeAnnotationItem != null && !activeAnnotationPath.isNullOrBlank()) {
        PhotoMarkupDialog(
            photoFilePath = activeAnnotationPath,
            onDismiss = { itemBeingAnnotated = null },
            onSaved = { newPath ->
                onPhotoAnnotated(activeAnnotationItem, newPath)
                itemBeingAnnotated = null
            }
        )
    }

    LaunchedEffect(pdfExportState.exportedUri) {
        val uri = pdfExportState.exportedUri ?: return@LaunchedEffect
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Inspection Report PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        onConsumeExportedPdf()
    }

    if (showAddItemDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddItemDialog = false
                newItemTitle = ""
            },
            title = { Text("Add Custom Check Item", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newItemTitle,
                    onValueChange = { newItemTitle = it },
                    label = { Text("Inspection Checkpoint") },
                    placeholder = { Text("e.g., Perimeter gate lock & lighting intact") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newItemTitle.isNotBlank()) {
                            onAddCustomItem(newItemTitle)
                            newItemTitle = ""
                            showAddItemDialog = false
                        }
                    },
                    enabled = newItemTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text("Add Item")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddItemDialog = false
                        newItemTitle = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.inspection?.siteName ?: "Audit Checklist",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    if (detail != null) {
                        IconButton(onClick = { showAddItemDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add Custom Check Item"
                            )
                        }
                        IconButton(
                            onClick = onExportPdfClick,
                            enabled = !pdfExportState.isGenerating && detail.hasRequiredPhotosForSubmission()
                        ) {
                            if (pdfExportState.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = "Export PDF Report",
                                    tint = if (detail.hasRequiredPhotosForSubmission()) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val passCount = detail.items.count { it.status == ChecklistItemStatus.PASS }
        val failCount = detail.items.count { it.status == ChecklistItemStatus.FAIL }
        val naCount = detail.items.count { it.status == ChecklistItemStatus.NA }
        val missingPhotoCount = detail.itemsMissingRequiredPhoto().size
        val canSubmitReport = missingPhotoCount == 0
        val managerDisplayName = detail.inspection.siteManagerName.ifBlank { "Unassigned" }
        val managerContactSuffix = if (detail.inspection.siteManagerContact.isNotBlank()) {
            " (${detail.inspection.siteManagerContact})"
        } else {
            ""
        }
        val gpsDisplay = if (detail.inspection.latitude != null && detail.inspection.longitude != null) {
            String.format(
                Locale.US,
                "GPS: %.5f, %.5f",
                detail.inspection.latitude,
                detail.inspection.longitude
            )
        } else {
            "GPS: Not recorded"
        }

        var draftManagerRemarks by remember(detail.inspection.id) {
            mutableStateOf(detail.inspection.managerRemarks)
        }
        var isEditingManagerRemarks by remember { mutableStateOf(false) }

        LaunchedEffect(detail.inspection.managerRemarks) {
            if (!isEditingManagerRemarks && detail.inspection.managerRemarks != draftManagerRemarks) {
                draftManagerRemarks = detail.inspection.managerRemarks
            }
        }
        LaunchedEffect(draftManagerRemarks, isEditingManagerRemarks) {
            if (isEditingManagerRemarks && draftManagerRemarks != detail.inspection.managerRemarks) {
                delay(250L)
                onManagerRemarksChange(draftManagerRemarks)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
        ) {
            item(key = "header_summary") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = detail.inspection.siteAddress,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Inspector: ${detail.inspection.inspectorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Site Manager: $managerDisplayName$managerContactSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = gpsDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onStampGpsClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Stamp GPS", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onReInspectClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Re-Inspect", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusCountBadge(
                                label = "PASS",
                                count = passCount,
                                tint = AuditPassGreen,
                                modifier = Modifier.weight(1f)
                            )
                            StatusCountBadge(
                                label = "FAIL",
                                count = failCount,
                                tint = AuditFailRed,
                                modifier = Modifier.weight(1f)
                            )
                            StatusCountBadge(
                                label = "N/A",
                                count = naCount,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!canSubmitReport) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Upload a photo on all PASS or FAIL items ($missingPhotoCount missing) to export/submit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = onExportPdfClick,
                            enabled = !pdfExportState.isGenerating && canSubmitReport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    pdfExportState.isGenerating -> "Generating PDF..."
                                    !canSubmitReport -> "Attach Photos to Export ($missingPhotoCount left)"
                                    else -> "Generate & Share PDF Report"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (pdfExportState.errorMessage != null) {
                            Text(
                                text = pdfExportState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            items(
                items = detail.items,
                key = { it.id },
                contentType = { "checklist_item" }
            ) { item ->
                ChecklistItemCard(
                    item = item,
                    inspectionCreatedAtEpochMs = detail.inspection.createdAtEpochMs,
                    onStatusSelected = { status -> onItemStatusChange(item, status) },
                    onSeveritySelected = { severity -> onItemSeverityChange(item, severity) },
                    onRemediationWindowSelected = { window -> onItemRemediationWindowChange(item, window) },
                    onAssigneeChanged = { assignee -> onItemAssigneeChange(item, assignee) },
                    onNotesChanged = { notes -> onItemNotesChange(item, notes) },
                    onCapturePhoto = { onCapturePhotoClick(item) },
                    onAnnotatePhoto = { itemBeingAnnotated = item },
                    onRemovePhoto = { onRemovePhotoClick(item) },
                    onDeleteItem = { onDeleteChecklistItem(item) }
                )
            }

            item(key = "add_custom_item_button") {
                OutlinedButton(
                    onClick = { showAddItemDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Custom Check Item",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            item(key = "inspector_signature_pad") {
                Spacer(modifier = Modifier.height(4.dp))
                SignaturePadSection(
                    inspectionId = detail.inspection.id,
                    title = "Lead Inspector Sign-Off",
                    signerSubtitle = detail.inspection.inspectorName,
                    filePrefix = "inspector",
                    savedSignaturePath = detail.inspection.signatureFilePath,
                    onSignatureSaved = onSignatureSaved,
                    onClearSavedSignature = onClearSignature
                )
            }

            item(key = "manager_acknowledgement") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Site Manager Acknowledgement",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = draftManagerRemarks,
                            onValueChange = { updated -> draftManagerRemarks = updated },
                            label = { Text("Site Manager Remarks / Action Commitment") },
                            placeholder = { Text("Enter supervisor comments or remediation timeline...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { state ->
                                    isEditingManagerRemarks = state.isFocused
                                    if (!state.isFocused && draftManagerRemarks != detail.inspection.managerRemarks) {
                                        onManagerRemarksChange(draftManagerRemarks)
                                    }
                                }
                        )
                    }
                }
            }

            item(key = "manager_signature_pad") {
                SignaturePadSection(
                    inspectionId = detail.inspection.id,
                    title = "Site Manager Sign-Off",
                    signerSubtitle = "$managerDisplayName$managerContactSuffix",
                    filePrefix = "manager",
                    savedSignaturePath = detail.inspection.managerSignatureFilePath,
                    onSignatureSaved = onManagerSignatureSaved,
                    onClearSavedSignature = onClearManagerSignature
                )
            }
        }
    }
}

@Composable
private fun StatusCountBadge(
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    inspectionCreatedAtEpochMs: Long,
    onStatusSelected: (ChecklistItemStatus) -> Unit,
    onSeveritySelected: (DefectSeverity) -> Unit,
    onRemediationWindowSelected: (RemediationWindow) -> Unit,
    onAssigneeChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onCapturePhoto: () -> Unit,
    onAnnotatePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onDeleteItem: () -> Unit
) {
    val context = LocalContext.current
    var draftNotes by remember(item.id) { mutableStateOf(item.notes) }
    var isEditingNotes by remember(item.id) { mutableStateOf(false) }

    var draftAssignee by remember(item.id) { mutableStateOf(item.assigneeName) }
    var isEditingAssignee by remember(item.id) { mutableStateOf(false) }

    val needsPhoto = item.isMissingRequiredPhoto()

    LaunchedEffect(item.notes) {
        if (!isEditingNotes && item.notes != draftNotes) {
            draftNotes = item.notes
        }
    }
    LaunchedEffect(draftNotes, isEditingNotes) {
        if (isEditingNotes && draftNotes != item.notes) {
            delay(250L)
            onNotesChanged(draftNotes)
        }
    }

    LaunchedEffect(item.assigneeName) {
        if (!isEditingAssignee && item.assigneeName != draftAssignee) {
            draftAssignee = item.assigneeName
        }
    }
    LaunchedEffect(draftAssignee, isEditingAssignee) {
        if (isEditingAssignee && draftAssignee != item.assigneeName) {
            delay(250L)
            onAssigneeChanged(draftAssignee)
        }
    }

    val dueDateText = remember(item.remediationWindow, inspectionCreatedAtEpochMs) {
        item.dueDateEpochMs(inspectionCreatedAtEpochMs)?.let { dueMs ->
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            "Target due: ${fmt.format(Date(dueMs))}"
        }
    }

    val photoRequest = remember(item.photoFilePath) {
        item.photoFilePath?.let { path ->
            ImageRequest.Builder(context)
                .data(File(path))
                .size(160)
                .crossfade(false)
                .build()
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = if (needsPhoto) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDeleteItem,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove checklist item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChecklistItemStatus.entries.forEach { status ->
                    val selected = item.status == status
                    val activeColor = when (status) {
                        ChecklistItemStatus.PASS -> AuditPassGreen
                        ChecklistItemStatus.FAIL -> AuditFailRed
                        ChecklistItemStatus.NA -> MaterialTheme.colorScheme.primary
                    }

                    FilterChip(
                        selected = selected,
                        onClick = { onStatusSelected(status) },
                        label = {
                            Text(
                                text = status.name,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeColor.copy(alpha = 0.16f),
                            selectedLabelColor = activeColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (item.status == ChecklistItemStatus.FAIL) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Defect Severity",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AuditFailRed
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DefectSeverity.entries.forEach { severity ->
                            val isSelected = item.severity == severity
                            val sevColor = when (severity) {
                                DefectSeverity.LOW -> MaterialTheme.colorScheme.primary
                                DefectSeverity.MEDIUM -> AuditPendingAmber
                                DefectSeverity.CRITICAL -> AuditFailRed
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSeveritySelected(severity) },
                                label = {
                                    Text(
                                        text = severity.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = sevColor.copy(alpha = 0.18f),
                                    selectedLabelColor = sevColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "Target Remediation Window",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RemediationWindow.entries.forEach { window ->
                            val selected = item.remediationWindow == window
                            FilterChip(
                                selected = selected,
                                onClick = { onRemediationWindowSelected(window) },
                                label = {
                                    Text(
                                        text = window.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }

                    if (dueDateText != null) {
                        Text(
                            text = dueDateText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    OutlinedTextField(
                        value = draftAssignee,
                        onValueChange = { updated -> draftAssignee = updated },
                        label = { Text("Responsible Assignee / Contractor") },
                        placeholder = { Text("e.g., Electrical Team / T. Khumalo") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                isEditingAssignee = state.isFocused
                                if (!state.isFocused && draftAssignee != item.assigneeName) {
                                    onAssigneeChanged(draftAssignee)
                                }
                            }
                    )
                }
            }

            OutlinedTextField(
                value = draftNotes,
                onValueChange = { updated -> draftNotes = updated },
                label = { Text("Observation / Defect Notes") },
                placeholder = { Text("Add findings or corrective actions...") },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        isEditingNotes = state.isFocused
                        if (!state.isFocused && draftNotes != item.notes) {
                            onNotesChanged(draftNotes)
                        }
                    }
            )

            if (photoRequest != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = photoRequest,
                        contentDescription = "Attached defect photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Photo evidence attached",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onAnnotatePhoto,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Annotate", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onCapturePhoto,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Retake", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = onRemovePhoto,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove photo",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onCapturePhoto,
                    border = if (needsPhoto) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
                    colors = if (needsPhoto) {
                        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.outlinedButtonColors()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (needsPhoto) {
                            "Required Photo (${item.status.name})"
                        } else {
                            "Attach Defect Photo"
                        }
                    )
                }
            }
        }
    }
}