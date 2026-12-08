package com.nabdh.storagecleaner.ui.screens
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.components.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils
@Composable
fun OverviewScreen(
  uiState: MainUiState,
  sortAndFilterUseCase: SortAndFilterFilesUseCase,
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onSearchChange: (String) -> Unit,
  onSortChange: (FileSortOption) -> Unit,
  onRunQuickBoost: () -> Unit,
  onPinCompactWidget: () -> Unit,
  onPinDashboardWidget: () -> Unit,
  onRequestFullStoragePermission: () -> Unit,
  onRequestSafFolder: () -> Unit,
  onStartScan: () -> Unit,
  onSelectCategory: (FileCategory?) -> Unit,
  onToggleFileSelection: (String) -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val report = uiState.scanReport
  val hasAnyReadAccess = uiState.permissions.hasFullFileAccess ||
    uiState.permissions.hasSafTreeAccess ||
    uiState.permissions.hasMediaAccess
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      StorageGaugeCard(
        overview = uiState.storageOverview,
        scanModeLabel = report?.scanMode?.label(lang)
          ?: if (hasAnyReadAccess) strings.readyToScan else strings.permissionRequiredForCategories
      )
    }
    item {
      TurboBoosterAndWidgetCard(
        ramStatus = uiState.ramStatus,
        isBoosting = uiState.isBoostingDevice,
        lastBoostBadge = uiState.lastBoostBadge?.get(lang),
        onBoostNow = onRunQuickBoost,
        onPinCompactWidget = onPinCompactWidget,
        onPinDashboardWidget = onPinDashboardWidget
      )
    }
    item {
      LifetimeSavedCard(history = uiState.cleaningHistory)
    }
    if (!hasAnyReadAccess) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.chooseAccessMethodTitle,
                style = MaterialTheme.typography.titleMedium
              )
            }
            Text(
              text = strings.chooseAccessMethodDesc,
              style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = onRequestFullStoragePermission,
                modifier = Modifier.weight(1f)
              ) {
                Text(strings.grantFullAccessBtn)
              }
              OutlinedButton(
                onClick = onRequestSafFolder,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.pickSafFolderBtn)
              }
            }
          }
        }
      }
    } else {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = onStartScan,
            enabled = !uiState.isScanningStorage,
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (report == null) strings.startAnalysisBtn else strings.rescanStorageBtn)
          }
          OutlinedButton(onClick = onRequestSafFolder, enabled = !uiState.isScanningStorage) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.safFolderShortBtn)
          }
        }
      }
    }
    if (report != null) {
      item {
        Text(
          text = strings.categoryHeader(
            report.totalScannedFiles,
            FileFormatUtils.formatSize(report.totalScannedBytes, lang)
          ),
          style = MaterialTheme.typography.titleMedium
        )
      }
      items(report.categories, key = { it.category.name }) { summary ->
        CategorySummaryCard(
          summary = summary,
          isSelected = uiState.selectedCategoryFilter == summary.category,
          onClick = {
            val next = if (uiState.selectedCategoryFilter == summary.category) null else summary.category
            onSelectCategory(next)
          }
        )
      }
      val inspectedCategory = uiState.selectedCategoryFilter
      if (inspectedCategory != null) {
        val rawCategoryFiles = report.allFilesByCategory[inspectedCategory].orEmpty()
        val displayedFiles = sortAndFilterUseCase.execute(
          rawCategoryFiles,
          uiState.searchQuery,
          uiState.sortOption
        )
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = strings.categoryFilesHeader(inspectedCategory.title(lang), displayedFiles.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
              )
              IconButton(onClick = { onSelectCategory(null) }) {
                Icon(Icons.Outlined.Close, contentDescription = strings.closeCategoryTooltip)
              }
            }
            SearchAndSortBar(
              searchQuery = uiState.searchQuery,
              onSearchChange = onSearchChange,
              sortOption = uiState.sortOption,
              onSortChange = onSortChange
            )
          }
        }
        if (displayedFiles.isEmpty()) {
          item {
            Text(
              text = strings.emptyCategoryMsg,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        } else {
          items(displayedFiles.take(150), key = { it.id }) { fileItem ->
            SelectableFileRow(
              item = fileItem,
              isSelected = fileItem.id in uiState.selectedFileIds,
              isProtected = isItemProtected(fileItem),
              getCachedThumbnail = getCachedThumbnail,
              loadThumbnail = loadThumbnail,
              onPreview = { onPreviewItem(fileItem) },
              onToggle = { onToggleFileSelection(fileItem.id) }
            )
          }
        }
      }
    }
  }
}
@Composable
private fun TurboBoosterAndWidgetCard(
  ramStatus: RamStatus,
  isBoosting: Boolean,
  lastBoostBadge: String?,
  onBoostNow: () -> Unit,
  onPinCompactWidget: () -> Unit,
  onPinDashboardWidget: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val freeRamStr = FileFormatUtils.formatSize(ramStatus.availableRamBytes, lang)
  val totalRamStr = FileFormatUtils.formatSize(ramStatus.totalRamBytes, lang)
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Bolt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.boosterCardTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          if (lastBoostBadge != null) {
            Text(
              text = lastBoostBadge,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
      Text(
        text = strings.boosterCardDesc,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      if (ramStatus.totalRamBytes > 0L) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = strings.ramTelemetryLine(ramStatus.usedPercent, freeRamStr, totalRamStr),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
          )
          LinearProgressIndicator(
            progress = { ramStatus.usedFraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
        }
      }
      Button(
        onClick = onBoostNow,
        enabled = !isBoosting,
        modifier = Modifier.fillMaxWidth()
      ) {
        if (isBoosting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
          )
        } else {
          Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (isBoosting) strings.boostingNowBtn else strings.boostNowBtn)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilledTonalButton(
          onClick = onPinCompactWidget,
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.pinCompactWidgetBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onPinDashboardWidget,
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.pinDashboardWidgetBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}
@Composable
private fun CategorySummaryCard(
  summary: CategorySummary,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val accent = summary.category.accentColor()
  val title = summary.category.title(lang)
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.15f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = summary.category.iconVector(),
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(22.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium
          )
          Text(
            text = strings.fileCountWithDesc(summary.fileCount, summary.category.description(lang)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = FileFormatUtils.formatSize(summary.totalBytes, lang),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
          )
          Text(
            text = "${(summary.shareOfScanned * 100f).toInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { summary.shareOfScanned },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = accent,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
      )
    }
  }
}
