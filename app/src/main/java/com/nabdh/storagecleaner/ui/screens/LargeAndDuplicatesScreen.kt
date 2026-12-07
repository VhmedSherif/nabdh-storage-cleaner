package com.nabdh.storagecleaner.ui.screens
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.components.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils
@Composable
fun LargeAndDuplicatesScreen(
  uiState: MainUiState,
  sortAndFilterUseCase: SortAndFilterFilesUseCase,
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onSearchChange: (String) -> Unit,
  onSortChange: (FileSortOption) -> Unit,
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
      val thresholdFiles = remember(report.largeFiles, minBytes, uiState.searchQuery, uiState.sortOption) {
        sortAndFilterUseCase.execute(
          items = report.largeFiles.filter { it.sizeBytes >= minBytes },
          searchQuery = uiState.searchQuery,
          sortOption = uiState.sortOption
        )
      }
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
      Spacer(modifier = Modifier.height(6.dp))
      SearchAndSortBar(
        searchQuery = uiState.searchQuery,
        onSearchChange = onSearchChange,
        sortOption = uiState.sortOption,
        onSortChange = onSortChange
      )
      Spacer(modifier = Modifier.height(8.dp))
      if (thresholdFiles.isEmpty()) {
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
          items(thresholdFiles, key = { it.id }) { file ->
            SelectableFileRow(
              item = file,
              isSelected = file.id in uiState.selectedFileIds,
              isProtected = isItemProtected(file),
              getCachedThumbnail = getCachedThumbnail,
              loadThumbnail = loadThumbnail,
              onPreview = { onPreviewItem(file) },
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
              isItemProtected = isItemProtected,
              getCachedThumbnail = getCachedThumbnail,
              loadThumbnail = loadThumbnail,
              onPreviewItem = onPreviewItem,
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
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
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
          isProtected = isItemProtected(fileItem),
          badgeText = if (index == 0) strings.originalKeepBadge else strings.duplicateCopyBadge,
          getCachedThumbnail = getCachedThumbnail,
          loadThumbnail = loadThumbnail,
          onPreview = { onPreviewItem(fileItem) },
          onToggle = { onToggleFile(fileItem.id) }
        )
      }
    }
  }
}
