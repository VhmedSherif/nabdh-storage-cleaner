package com.nabdh.storagecleaner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.ui.components.SafeDeleteConfirmationDialog
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    uiState: MainUiState,
    onToggleLanguage: () -> Unit,
    onRequestFullStoragePermission: () -> Unit,
    onRequestRuntimeMediaPermission: () -> Unit,
    onRequestSafFolder: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onStartStorageScan: () -> Unit,
    onRefreshCache: () -> Unit,
    onSelectCategory: (com.nabdh.storagecleaner.model.FileCategory?) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onToggleFileSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onAutoSelectDuplicates: () -> Unit,
    onRequestDeleteSelected: () -> Unit,
    onRequestCleanDirectCache: () -> Unit,
    onLaunchSystemClearAllCache: () -> Unit,
    onOpenSingleAppSettings: (String) -> Unit,
    onToggleHideSystemApps: (Boolean) -> Unit,
    onConfirmDeletion: () -> Unit,
    onDismissDeletion: () -> Unit,
    onDismissBanners: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    var selectedNavIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedBytes = rememberSelectedBytes(uiState)

    if (uiState.pendingDeleteSummary != null) {
        SafeDeleteConfirmationDialog(
            summary = uiState.pendingDeleteSummary,
            onConfirm = onConfirmDeletion,
            onDismiss = onDismissDeletion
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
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
                        label = { Text(strings.navOverview) }
                    )
                    NavigationBarItem(
                        selected = selectedNavIndex == 1,
                        onClick = { selectedNavIndex = 1 },
                        icon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        label = { Text(strings.navLargeAndDuplicates) }
                    )
                    NavigationBarItem(
                        selected = selectedNavIndex == 2,
                        onClick = { selectedNavIndex = 2 },
                        icon = { Icon(Icons.Outlined.CleaningServices, contentDescription = null) },
                        label = { Text(strings.navCacheCleaner) }
                    )
                    NavigationBarItem(
                        selected = selectedNavIndex == 3,
                        onClick = { selectedNavIndex = 3 },
                        icon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
                        label = { Text(strings.navPermissions) }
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
                        onRequestFullStoragePermission = onRequestFullStoragePermission,
                        onRequestSafFolder = onRequestSafFolder,
                        onStartScan = onStartStorageScan,
                        onSelectCategory = onSelectCategory,
                        onToggleFileSelection = onToggleFileSelection
                    )
                    1 -> LargeAndDuplicatesScreen(
                        uiState = uiState,
                        onThresholdChange = onThresholdChange,
                        onToggleFileSelection = onToggleFileSelection,
                        onAutoSelectDuplicates = onAutoSelectDuplicates
                    )
                    2 -> CacheCleanerScreen(
                        uiState = uiState,
                        onRequestUsagePermission = onRequestUsagePermission,
                        onRefreshCache = onRefreshCache,
                        onCleanDirectCacheAndTemp = onRequestCleanDirectCache,
                        onLaunchSystemClearAllCache = onLaunchSystemClearAllCache,
                        onOpenSingleAppCacheSettings = onOpenSingleAppSettings,
                        onToggleHideSystemApps = onToggleHideSystemApps
                    )
                    3 -> PermissionsScreen(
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

@Composable
private fun rememberSelectedBytes(uiState: MainUiState): Long {
    val report = uiState.scanReport ?: return 0L
    if (uiState.selectedFileIds.isEmpty()) return 0L
    val map = report.allFilesByCategory.values.flatten().associateBy { it.id }
    return uiState.selectedFileIds.sumOf { map[it]?.sizeBytes ?: 0L }
}
