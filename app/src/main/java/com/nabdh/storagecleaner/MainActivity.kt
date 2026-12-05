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
import com.nabdh.storagecleaner.ui.screens.MainAppScaffold
import com.nabdh.storagecleaner.ui.theme.NabdhStorageCleanerTheme
import com.nabdh.storagecleaner.ui.viewmodel.MainViewModel
import com.nabdh.storagecleaner.util.PermissionHelper

/**
 * نقطة الدخول الرئيسية للتطبيق:
 * تربط مشغلات الصلاحيات وأنشطة النظام بـ MainViewModel مع إعادة التحقق التلقائي عند العودة للتطبيق.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NabdhStorageCleanerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                // مشغل الصلاحيات التشغيلية القياسية (أندرويد 8-10، أو وسائط أندرويد 13+)
                val runtimePermissionsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { resultMap ->
                    viewModel.onRuntimePermissionResult(resultMap)
                }

                // مشغل شاشات إعدادات النظام (MANAGE_EXTERNAL_STORAGE / Usage Access / مسح كاش النظام)
                val settingsActivityLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshPermissionsAndData()
                }

                // مشغل اختيار مجلد عبر Storage Access Framework عند رفض صلاحية كل الملفات
                val safTreeLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    viewModel.onSafFolderSelected(treeUri)
                }

                // تحديث الصلاحيات تلقائياً عند العودة من شاشة الإعدادات الخارجية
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
                                "تعذر فتح نافذة تنظيف كاش النظام على هذا الجهاز.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onOpenSingleAppSettings = { pkg ->
                        Toast.makeText(
                            this,
                            "اختر «التخزين وذاكرة التخزين المؤقت» ثم «مسح التخزين المؤقت»",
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
