package com.nabdh.storagecleaner.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.model.CategorySummary
import com.nabdh.storagecleaner.model.FileCategory
import com.nabdh.storagecleaner.ui.components.SelectableFileRow
import com.nabdh.storagecleaner.ui.components.StorageGaugeCard
import com.nabdh.storagecleaner.ui.components.accentColor
import com.nabdh.storagecleaner.ui.components.iconVector
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils

/**
 * شاشة تحليل التخزين وتوزيع الفئات السبع مع إمكانية استعراض ملفات أي فئة وتحديدها للحذف الآمن.
 */
@Composable
fun OverviewScreen(
    uiState: MainUiState,
    onRequestFullStoragePermission: () -> Unit,
    onRequestSafFolder: () -> Unit,
    onStartScan: () -> Unit,
    onSelectCategory: (FileCategory?) -> Unit,
    onToggleFileSelection: (String) -> Unit
) {
    val report = uiState.scanReport
    val hasAnyReadAccess = uiState.permissions.hasFullFileAccess ||
        uiState.permissions.hasSafTreeAccess ||
        uiState.permissions.hasMediaAccess

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StorageGaugeCard(
                overview = uiState.storageOverview,
                scanModeLabel = report?.scanMode?.labelAr
                    ?: if (hasAnyReadAccess) "جاهز لبدء الفحص الشامل" else "يتطلب صلاحية وصول لتحليل الفئات"
            )
        }

        if (!hasAnyReadAccess) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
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
                                text = "اختر طريقة الوصول للملفات المناسبة لك",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "لتحليل جميع فئات الملفات واكتشاف المكررات بدقة، يوصى بمنح صلاحية إدارة الملفات. وإذا فضلت عدم منح وصول كامل، يمكنك اختيار مجلد واحد فقط عبر إطار الوصول الآمن (SAF).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestFullStoragePermission,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("منح وصول كامل")
                            }
                            OutlinedButton(
                                onClick = onRequestSafFolder,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اختيار مجلد (SAF)")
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
                        Text(if (report == null) "بدء تحليل الملفات" else "إعادة فحص التخزين")
                    }
                    OutlinedButton(
                        onClick = onRequestSafFolder,
                        enabled = !uiState.isScanningStorage
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مجلد SAF")
                    }
                }
            }
        }

        if (report != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تحليل الفئات (${report.totalScannedFiles} ملف • ${FileFormatUtils.formatSizeAr(report.totalScannedBytes)})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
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
                val categoryFiles = report.allFilesByCategory[inspectedCategory].orEmpty()
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ملفات فئة ${inspectedCategory.titleAr} (${categoryFiles.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { onSelectCategory(null) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "إغلاق الفئة")
                        }
                    }
                }

                if (categoryFiles.isEmpty()) {
                    item {
                        Text(
                            text = "لا توجد ملفات ضمن هذه الفئة في نطاق الفحص الحالي.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(categoryFiles.take(100), key = { it.id }) { fileItem ->
                        SelectableFileRow(
                            item = fileItem,
                            isSelected = fileItem.id in uiState.selectedFileIds,
                            onToggle = { onToggleFileSelection(fileItem.id) }
                        )
                    }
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
    val accent = summary.category.accentColor()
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
                        contentDescription = summary.category.titleAr,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.category.titleAr,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${summary.fileCount} ملف • ${summary.category.descriptionAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FileFormatUtils.formatSizeAr(summary.totalBytes),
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
