package com.nabdh.storagecleaner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.model.DuplicateGroup
import com.nabdh.storagecleaner.ui.components.SelectableFileRow
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils

@Composable
fun LargeAndDuplicatesScreen(
    uiState: MainUiState,
    onThresholdChange: (Int) -> Unit,
    onToggleFileSelection: (String) -> Unit,
    onAutoSelectDuplicates: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val report = uiState.scanReport

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Outlined.Storage, contentDescription = null) }
            ) {
                Text(strings.tabLargeFiles)
            }
            SegmentedButton(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) }
            ) {
                val dupCount = report?.duplicateGroups?.size ?: 0
                Text("${strings.tabDuplicatesPrefix} ($dupCount)")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (report == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = strings.runScanFirstMsg,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(20.dp)
                )
            }
            return
        }

        if (activeTab == 0) {
            val minBytes = uiState.largeFileThresholdMb * 1024L * 1024L
            val filteredLargeFiles = report.largeFiles.filter { it.sizeBytes >= minBytes }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 50, 100, 500).forEach { thresholdMb ->
                    FilterChip(
                        selected = uiState.largeFileThresholdMb == thresholdMb,
                        onClick = { onThresholdChange(thresholdMb) },
                        label = { Text(strings.filterChipMb(thresholdMb)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredLargeFiles.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = strings.noLargeFilesAbove(uiState.largeFileThresholdMb),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLargeFiles, key = { it.id }) { file ->
                        SelectableFileRow(
                            item = file,
                            isSelected = file.id in uiState.selectedFileIds,
                            onToggle = { onToggleFileSelection(file.id) }
                        )
                    }
                }
            }
        } else {
            val groups = report.duplicateGroups
            val totalReclaimable = groups.sumOf { it.reclaimableBytes }

            if (groups.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = strings.noDuplicatesFoundMsg,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.duplicateSummaryHeader(
                                groups.size,
                                FileFormatUtils.formatSize(totalReclaimable, lang)
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = strings.sha256VerifiedDesc,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = onAutoSelectDuplicates) {
                            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.autoSelectDuplicatesBtn)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groups, key = { it.sha256Hash }) { group ->
                        DuplicateGroupCard(
                            group = group,
                            selectedIds = uiState.selectedFileIds,
                            onToggleFile = onToggleFileSelection
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedIds: Set<String>,
    onToggleFile: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.duplicateGroupHeader(group.files.size, group.sha256Hash.take(10)),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = strings.saveAmountBadge(FileFormatUtils.formatSize(group.reclaimableBytes, lang)),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            group.files.forEachIndexed { index, fileItem ->
                SelectableFileRow(
                    item = fileItem,
                    isSelected = fileItem.id in selectedIds,
                    badgeText = if (index == 0) strings.originalKeepBadge else strings.duplicateCopyBadge,
                    onToggle = { onToggleFile(fileItem.id) }
                )
            }
        }
    }
}
