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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nabdh.storagecleaner.ui.i18n.stringsFor
import com.nabdh.storagecleaner.ui.screens.MainAppScaffold
import com.nabdh.storagecleaner.ui.theme.NabdhStorageCleanerTheme
import com.nabdh.storagecleaner.ui.viewmodel.MainViewModel
import com.nabdh.storagecleaner.util.PermissionHelper

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                MainAppScaffold(
                    uiState = uiState,
                    onToggleLanguage = { viewModel.toggleLanguage() },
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
                    onAutoSelectDuplicates = { viewModel.autoSelectDuplicateExtras() },
                    onRequestDeleteSelected = { viewModel.requestDeleteSelectedFiles() },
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
                    onToggleHideSystemApps = { viewModel.setHideSystemAppsInCache(it) },
                    onConfirmDeletion = { viewModel.confirmPendingDeletion() },
                    onDismissDeletion = { viewModel.dismissDeleteConfirmation() },
                    onDismissBanners = { viewModel.dismissBannerMessages() }
                )
            }
        }
    }
}
