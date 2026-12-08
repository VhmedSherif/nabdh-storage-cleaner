package com.nabdh.storagecleaner.ui.screens
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.components.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
  uiState: MainUiState,
  sortAndFilterUseCase: SortAndFilterFilesUseCase,
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onToggleLanguage: () -> Unit,
  onSearchChange: (String) -> Unit,
  onSortChange: (FileSortOption) -> Unit,
  onRunQuickBoost: () -> Unit,
  onPinCompactWidget: () -> Unit,
  onPinDashboardWidget: () -> Unit,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onClosePreview: () -> Unit,
  onComputePreviewSha256: () -> Unit,
  onOpenPreviewExternally: (AnalyzedFileItem) -> Unit,
  onToggleProtectItem: (AnalyzedFileItem) -> Unit,
  onRemoveProtectedPath: (String) -> Unit,
  onRequestFullStoragePermission: () -> Unit,
  onRequestRuntimeMediaPermission: () -> Unit,
  onRequestSafFolder: () -> Unit,
  onRequestUsagePermission: () -> Unit,
  onStartStorageScan: () -> Unit,
  onRefreshCache: () -> Unit,
  onSelectCategory: (FileCategory?) -> Unit,
  onThresholdChange: (Int) -> Unit,
  onToggleFileSelection: (String) -> Unit,
  onClearSelection: () -> Unit,
  onSelectSmartCluster: (SmartCleanCluster) -> Unit,
  onAutoSelectSafeSmartRecommendations: () -> Unit,
  onAutoSelectDuplicates: () -> Unit,
  onRequestDeleteSelected: () -> Unit,
  onRemoveItemFromPendingDelete: (String) -> Unit,
  onRequestCleanDirectCache: () -> Unit,
  onLaunchSystemClearAllCache: () -> Unit,
  onOpenSingleAppSettings: (String) -> Unit,
  onUninstallUnusedApp: (String) -> Unit,
  onToggleHideSystemApps: (Boolean) -> Unit,
  onConfirmDeletion: () -> Unit,
  onDismissDeletion: () -> Unit,
  onDismissBanners: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  var selectedNavIndex by rememberSaveable { mutableIntStateOf(0) }
  val selectedBytes = remember(uiState.selectedFileIds, uiState.scanReport) {
    val report = uiState.scanReport
    if (report == null || uiState.selectedFileIds.isEmpty()) 0L
    else uiState.selectedFileIds.sumOf { report.findItemById(it)?.sizeBytes ?: 0L }
  }
  if (uiState.pendingDeleteSummary != null && uiState.previewTargetItem == null) {
    SafeDeleteConfirmationDialog(
      summary = uiState.pendingDeleteSummary,
      getCachedThumbnail = getCachedThumbnail,
      loadThumbnail = loadThumbnail,
      onPreviewItem = onPreviewItem,
      onRemoveItemFromBatch = onRemoveItemFromPendingDelete,
      onConfirm = onConfirmDeletion,
      onDismiss = onDismissDeletion
    )
  }
  val fileItem = uiState.previewTargetItem
  if (fileItem != null) {
    val itemProtected = isItemProtected(fileItem)
    val itemSelected = fileItem.id in uiState.selectedFileIds
    FilePreviewDialog(
      targetItem = fileItem,
      previewData = uiState.activeFilePreview,
      isLoading = uiState.isLoadingPreview,
      isComputingHash = uiState.isComputingPreviewHash,
      isSelectedForDelete = itemSelected,
      isProtected = itemProtected,
      onComputeSha256 = onComputePreviewSha256,
      onOpenExternally = { onOpenPreviewExternally(fileItem) },
      onToggleProtect = { onToggleProtectItem(fileItem) },
      onToggleSelectForDelete = {
        if (uiState.pendingDeleteSummary != null && itemSelected) {
          onRemoveItemFromPendingDelete(fileItem.id)
        } else {
          onToggleFileSelection(fileItem.id)
        }
      },
      onDismiss = onClosePreview
    )
  }
  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = strings.appTitle,
              style = MaterialTheme.typography.titleLarge
            )
            Text(
              text = strings.appSubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        actions = {
          FilledTonalButton(
            onClick = onToggleLanguage,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.padding(end = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Language,
              contentDescription = strings.switchLangTooltip,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = lang.switchTargetLabel,
              style = MaterialTheme.typography.labelLarge
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      Column {
        AnimatedVisibility(visible = uiState.selectedFileIds.isNotEmpty()) {
          Surface(
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.selectedFilesCountTitle(uiState.selectedFileIds.size),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = strings.expectedSpaceSubtitle(FileFormatUtils.formatSize(selectedBytes, lang)),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              OutlinedButton(onClick = onClearSelection) {
                Text(strings.cancelBtn)
              }
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = onRequestDeleteSelected,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.reviewAndDeleteBtn)
              }
            }
          }
        }
        NavigationBar {
          NavigationBarItem(
            selected = selectedNavIndex == 0,
            onClick = { selectedNavIndex = 0 },
            icon = { Icon(Icons.Outlined.PieChart, contentDescription = null) },
            label = { Text(strings.navOverview, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
          NavigationBarItem(
            selected = selectedNavIndex == 1,
            onClick = { selectedNavIndex = 1 },
            icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
            label = { Text(strings.navSmartClean, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
          NavigationBarItem(
            selected = selectedNavIndex == 2,
            onClick = { selectedNavIndex = 2 },
            icon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
            label = { Text(strings.navLargeAndDuplicates, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
          NavigationBarItem(
            selected = selectedNavIndex == 3,
            onClick = { selectedNavIndex = 3 },
            icon = { Icon(Icons.Outlined.CleaningServices, contentDescription = null) },
            label = { Text(strings.navCacheCleaner, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
          NavigationBarItem(
            selected = selectedNavIndex == 4,
            onClick = { selectedNavIndex = 4 },
            icon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
            label = { Text(strings.navPermissions, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
        }
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      if (uiState.isScanningStorage || uiState.isDeleting) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          val progressLabel = if (uiState.isDeleting) {
            strings.deletingProgressMsg
          } else {
            val p = uiState.scanProgress
            "${p?.stage?.get(lang).orEmpty()} (${p?.scannedCount ?: 0})"
          }
          Text(
            text = progressLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
          )
        }
      }
      val activeNotice = uiState.errorMessage
        ?: uiState.permissionDeniedNotice
        ?: uiState.userBannerMessage
      if (activeNotice != null) {
        val isError = uiState.errorMessage != null
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isError) {
              MaterialTheme.colorScheme.errorContainer
            } else {
              MaterialTheme.colorScheme.primaryContainer
            }
          )
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = activeNotice.get(lang),
              style = MaterialTheme.typography.bodyMedium,
              color = if (isError) {
                MaterialTheme.colorScheme.error
              } else {
                MaterialTheme.colorScheme.onPrimaryContainer
              },
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismissBanners) {
              Icon(Icons.Outlined.Close, contentDescription = strings.dismissNoticeTooltip)
            }
          }
        }
      }
      Box(modifier = Modifier.fillMaxSize()) {
        when (selectedNavIndex) {
          0 -> OverviewScreen(
            uiState = uiState,
            sortAndFilterUseCase = sortAndFilterUseCase,
            isItemProtected = isItemProtected,
            getCachedThumbnail = getCachedThumbnail,
            loadThumbnail = loadThumbnail,
            onPreviewItem = onPreviewItem,
            onSearchChange = onSearchChange,
            onSortChange = onSortChange,
            onRunQuickBoost = onRunQuickBoost,
            onPinCompactWidget = onPinCompactWidget,
            onPinDashboardWidget = onPinDashboardWidget,
            onRequestFullStoragePermission = onRequestFullStoragePermission,
            onRequestSafFolder = onRequestSafFolder,
            onStartScan = onStartStorageScan,
            onSelectCategory = onSelectCategory,
            onToggleFileSelection = onToggleFileSelection
          )
          1 -> SmartCleanScreen(
            uiState = uiState,
            isItemProtected = isItemProtected,
            getCachedThumbnail = getCachedThumbnail,
            loadThumbnail = loadThumbnail,
            onPreviewItem = onPreviewItem,
            onToggleFileSelection = onToggleFileSelection,
            onSelectCluster = onSelectSmartCluster,
            onAutoSelectSafeRecommendations = onAutoSelectSafeSmartRecommendations,
            onRemoveProtectedPath = onRemoveProtectedPath
          )
          2 -> LargeAndDuplicatesScreen(
            uiState = uiState,
            sortAndFilterUseCase = sortAndFilterUseCase,
            isItemProtected = isItemProtected,
            getCachedThumbnail = getCachedThumbnail,
            loadThumbnail = loadThumbnail,
            onPreviewItem = onPreviewItem,
            onSearchChange = onSearchChange,
            onSortChange = onSortChange,
            onThresholdChange = onThresholdChange,
            onToggleFileSelection = onToggleFileSelection,
            onAutoSelectDuplicates = onAutoSelectDuplicates
          )
          3 -> CacheCleanerScreen(
            uiState = uiState,
            onRequestUsagePermission = onRequestUsagePermission,
            onRefreshCache = onRefreshCache,
            onCleanDirectCacheAndTemp = onRequestCleanDirectCache,
            onLaunchSystemClearAllCache = onLaunchSystemClearAllCache,
            onOpenSingleAppCacheSettings = onOpenSingleAppSettings,
            onUninstallUnusedApp = onUninstallUnusedApp,
            onToggleHideSystemApps = onToggleHideSystemApps
          )
          4 -> PermissionsScreen(
            permissions = uiState.permissions,
            onRequestFullStorage = onRequestFullStoragePermission,
            onRequestRuntimeMedia = onRequestRuntimeMediaPermission,
            onRequestSafFolder = onRequestSafFolder,
            onRequestUsageStats = onRequestUsagePermission
          )
        }
      }
    }
  }
}
