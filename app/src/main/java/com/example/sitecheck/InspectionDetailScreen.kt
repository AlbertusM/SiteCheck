package com.sitecheck.app.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sitecheck.app.data.local.ChecklistItem
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.InspectionWithItems
import com.sitecheck.app.ui.theme.AuditFailRed
import com.sitecheck.app.ui.theme.AuditPassGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectionDetailScreen(
    detail: InspectionWithItems?,
    onNavigateBack: () -> Unit,
    onItemStatusChange: (ChecklistItem, ChecklistItemStatus) -> Unit,
    onItemNotesChange: (ChecklistItem, String) -> Unit,
    onSignatureSaved: (String) -> Unit,
    onClearSignature: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.inspection?.siteName ?: "Audit Checklist",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    }
                }
            }

            items(
                items = detail.items,
                key = { it.id }
            ) { item ->
                ChecklistItemCard(
                    item = item,
                    onStatusSelected = { status -> onItemStatusChange(item, status) },
                    onNotesChanged = { notes -> onItemNotesChange(item, notes) }
                )
            }

            item(key = "signature_pad") {
                Spacer(modifier = Modifier.height(4.dp))
                SignaturePadSection(
                    inspectionId = detail.inspection.id,
                    savedSignaturePath = detail.inspection.signatureFilePath,
                    onSignatureSaved = onSignatureSaved,
                    onClearSavedSignature = onClearSignature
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

@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    onStatusSelected: (ChecklistItemStatus) -> Unit,
    onNotesChanged: (String) -> Unit
) {
    var draftNotes by remember(item.id) { mutableStateOf(item.notes) }

    LaunchedEffect(item.notes) {
        if (item.notes != draftNotes) {
            draftNotes = item.notes
        }
    }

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
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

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

            OutlinedTextField(
                value = draftNotes,
                onValueChange = { updated ->
                    draftNotes = updated
                    onNotesChanged(updated)
                },
                label = { Text("Observation / Defect Notes") },
                placeholder = { Text("Add findings or corrective actions...") },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}