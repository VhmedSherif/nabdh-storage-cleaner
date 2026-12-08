package com.nabdh.storagecleaner
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nabdh.storagecleaner.ui.i18n.stringsFor
import com.nabdh.storagecleaner.ui.screens.MainAppScaffold
import com.nabdh.storagecleaner.ui.theme.NabdhStorageCleanerTheme
import com.nabdh.storagecleaner.ui.viewmodel.MainViewModel
import com.nabdh.storagecleaner.ui.widget.NabdhWidgetController
import com.nabdh.storagecleaner.util.PermissionHelper
class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels {
    MainViewModel.provideFactory((application as NabdhApplication).container)
  }
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      LaunchedEffect(
        uiState.language,
        uiState.ramStatus,
        uiState.storageOverview,
        uiState.lastBoostBadge
      ) {
        NabdhWidgetController.refreshAllWidgets(this@MainActivity, isBoosting = uiState.isBoostingDevice)
      }
      NabdhStorageCleanerTheme(language = uiState.language) {
        val strings = stringsFor(uiState.language)
        val lifecycleOwner = LocalLifecycleOwner.current
        val runtimePermissionsLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { resultMap ->
          viewModel.onRuntimePermissionResult(resultMap)
        }
        val settingsActivityLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.StartActivityForResult()
        ) {
          viewModel.refreshPermissionsAndData()
        }
        val safTreeLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocumentTree()
        ) { treeUri ->
          viewModel.onSafFolderSelected(treeUri)
        }
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshPermissionsAndData()
              NabdhWidgetController.refreshAllWidgets(this@MainActivity)
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        MainAppScaffold(
          uiState = uiState,
          sortAndFilterUseCase = viewModel.sortAndFilterFilesUseCase,
          isItemProtected = { viewModel.isItemProtected(it) },
          getCachedThumbnail = { viewModel.getCachedThumbnail(it) },
          loadThumbnail = { viewModel.loadThumbnail(it) },
          onToggleLanguage = { viewModel.toggleLanguage() },
          onSearchChange = { viewModel.setSearchQuery(it) },
          onSortChange = { viewModel.setSortOption(it) },
          onRunQuickBoost = { viewModel.runQuickDeviceBoost() },
          onPinCompactWidget = {
            val ok = NabdhWidgetController.requestPinWidgetToHomeScreen(this, compact = true)
            val msg = if (ok) strings.widgetPinRequestedToast else strings.widgetPinManualFallbackToast
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
          },
          onPinDashboardWidget = {
            val ok = NabdhWidgetController.requestPinWidgetToHomeScreen(this, compact = false)
            val msg = if (ok) strings.widgetPinRequestedToast else strings.widgetPinManualFallbackToast
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
          },
          onPreviewItem = { viewModel.openFilePreview(it) },
          onClosePreview = { viewModel.closeFilePreview() },
          onComputePreviewSha256 = { viewModel.computePreviewSha256() },
          onOpenPreviewExternally = { item ->
            val intent = viewModel.buildExternalViewIntent(item)
            if (intent == null) {
              Toast.makeText(this, strings.openExternalFailedToast, Toast.LENGTH_SHORT).show()
            } else {
              runCatching { startActivity(intent) }.onFailure {
                Toast.makeText(this, strings.openExternalFailedToast, Toast.LENGTH_SHORT).show()
              }
            }
          },
          onToggleProtectItem = { viewModel.toggleItemProtection(it) },
          onRemoveProtectedPath = { viewModel.removeProtectedPath(it) },
          onRequestFullStoragePermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              runCatching {
                settingsActivityLauncher.launch(
                  PermissionHelper.buildAllFilesAccessIntent(this)
                )
              }.onFailure {
                settingsActivityLauncher.launch(
                  PermissionHelper.buildFallbackAllFilesAccessIntent()
                )
              }
            } else {
              runtimePermissionsLauncher.launch(
                PermissionHelper.runtimeStoragePermissionsForCurrentSdk()
              )
            }
          },
          onRequestRuntimeMediaPermission = {
            runtimePermissionsLauncher.launch(
              PermissionHelper.runtimeStoragePermissionsForCurrentSdk()
            )
          },
          onRequestSafFolder = {
            safTreeLauncher.launch(null)
          },
          onRequestUsagePermission = {
            runCatching {
              settingsActivityLauncher.launch(
                PermissionHelper.buildUsageAccessSettingsIntent(this)
              )
            }.onFailure {
              settingsActivityLauncher.launch(
                PermissionHelper.buildFallbackUsageAccessSettingsIntent()
              )
            }
          },
          onStartStorageScan = { viewModel.startStorageAnalysis() },
          onRefreshCache = { viewModel.refreshCacheAnalysis() },
          onSelectCategory = { viewModel.selectCategoryForInspection(it) },
          onThresholdChange = { viewModel.setLargeFileThresholdMb(it) },
          onToggleFileSelection = { viewModel.toggleFileSelection(it) },
          onClearSelection = { viewModel.clearSelection() },
          onSelectSmartCluster = { viewModel.selectSmartCluster(it) },
          onAutoSelectSafeSmartRecommendations = { viewModel.autoSelectAllSafeSmartRecommendations() },
          onAutoSelectDuplicates = { viewModel.autoSelectDuplicateExtras() },
          onRequestDeleteSelected = { viewModel.requestDeleteSelectedFiles() },
          onRemoveItemFromPendingDelete = { viewModel.removeSingleItemFromPendingDelete(it) },
          onRequestCleanDirectCache = { viewModel.requestCleanDirectCacheAndTemp() },
          onLaunchSystemClearAllCache = {
            runCatching {
              settingsActivityLauncher.launch(
                viewModel.buildSystemClearAllCacheIntent()
              )
            }.onFailure {
              Toast.makeText(
                this,
                strings.clearAllSystemFailedToast,
                Toast.LENGTH_LONG
              ).show()
            }
          },
          onOpenSingleAppSettings = { pkg ->
            Toast.makeText(
              this,
              strings.openAppCacheGuideToast,
              Toast.LENGTH_LONG
            ).show()
            runCatching {
              startActivity(PermissionHelper.buildAppSettingsIntent(pkg))
            }
          },
          onUninstallUnusedApp = { pkg ->
            runCatching {
              settingsActivityLauncher.launch(
                PermissionHelper.buildUninstallAppIntent(pkg)
              )
            }
          },
          onToggleHideSystemApps = { viewModel.setHideSystemAppsInCache(it) },
          onConfirmDeletion = { viewModel.confirmPendingDeletion() },
          onDismissDeletion = { viewModel.dismissDeleteConfirmation() },
          onDismissBanners = { viewModel.dismissBannerMessages() }
        )
      }
    }
  }
}
