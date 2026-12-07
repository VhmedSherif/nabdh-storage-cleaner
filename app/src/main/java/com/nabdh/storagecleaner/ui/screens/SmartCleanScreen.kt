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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
fun SmartCleanScreen(
  uiState: MainUiState,
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onToggleFileSelection: (String) -> Unit,
  onSelectCluster: (SmartCleanCluster) -> Unit,
  onAutoSelectSafeRecommendations: () -> Unit,
  onRemoveProtectedPath: (String) -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val report = uiState.scanReport
  var expandedClusterName by rememberSaveable { mutableStateOf<String?>(null) }
  val classifier = ClassifyFileUseCase()
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.smartCleanHeaderTitle,
              style = MaterialTheme.typography.titleLarge
            )
          }
          Text(
            text = strings.smartCleanHeaderSubtitle,
            style = MaterialTheme.typography.bodyMedium
          )
          if (report != null && report.smartClusters.any { it.type.safeAutoSelectRecommended }) {
            Button(
              onClick = onAutoSelectSafeRecommendations,
              modifier = Modifier.fillMaxWidth()
            ) {
              Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.selectSafeRecommendationBtn)
            }
          }
        }
      }
    }
    if (report == null) {
      item {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
          Text(
            text = strings.runScanFirstMsg,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp)
          )
        }
      }
    } else if (report.smartClusters.isEmpty()) {
      item {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
          Text(
            text = strings.smartCleanAllGoodMsg,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp)
          )
        }
      }
    } else {
      items(report.smartClusters, key = { it.type.name }) { cluster ->
        val isExpanded = expandedClusterName == cluster.type.name
        SmartClusterCard(
          cluster = cluster,
          isExpanded = isExpanded,
          selectedIds = uiState.selectedFileIds,
          classifier = classifier,
          isItemProtected = isItemProtected,
          getCachedThumbnail = getCachedThumbnail,
          loadThumbnail = loadThumbnail,
          onToggleExpand = {
            expandedClusterName = if (isExpanded) null else cluster.type.name
          },
          onSelectCluster = { onSelectCluster(cluster) },
          onPreviewItem = onPreviewItem,
          onToggleFileSelection = onToggleFileSelection
        )
      }
    }
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${strings.whitelistSectionTitle} (${uiState.protectedPaths.size})",
              style = MaterialTheme.typography.titleMedium
            )
          }
          if (uiState.protectedPaths.isEmpty()) {
            Text(
              text = strings.whitelistEmptyDesc,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            uiState.protectedPaths.sorted().forEach { pathKey ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = pathKey,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onRemoveProtectedPath(pathKey) }) {
                  Text(strings.unprotectBtn)
                }
              }
            }
          }
        }
      }
    }
  }
}
@Composable
private fun SmartClusterCard(
  cluster: SmartCleanCluster,
  isExpanded: Boolean,
  selectedIds: Set<String>,
  classifier: ClassifyFileUseCase,
  isItemProtected: (AnalyzedFileItem) -> Boolean,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onToggleExpand: () -> Unit,
  onSelectCluster: () -> Unit,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onToggleFileSelection: (String) -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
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
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = cluster.type.iconVector(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = cluster.type.title(lang),
            style = MaterialTheme.typography.titleMedium
          )
          Text(
            text = cluster.type.subtitle(lang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = if (cluster.type == SmartClusterType.EMPTY_FOLDERS) {
              strings.itemCountValue(cluster.items.size)
            } else {
              FileFormatUtils.formatSize(cluster.totalBytes, lang)
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = strings.itemCountValue(cluster.items.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onToggleExpand,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (isExpanded) strings.collapseItemsBtn else strings.inspectItemsBtn)
        }
        Button(
          onClick = onSelectCluster,
          modifier = Modifier.weight(1f)
        ) {
          Text(strings.selectAllInClusterBtn)
        }
      }
      if (isExpanded) {
        Spacer(modifier = Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          cluster.items.take(60).forEach { item ->
            val customBadge = if (
              cluster.type == SmartClusterType.MESSENGER_MEDIA &&
              classifier.isMessengerSentCopy(item.displayPath)
            ) {
              strings.sentCopyBadge
            } else {
              null
            }
            SelectableFileRow(
              item = item,
              isSelected = item.id in selectedIds,
              isProtected = isItemProtected(item),
              badgeText = customBadge,
              getCachedThumbnail = getCachedThumbnail,
              loadThumbnail = loadThumbnail,
              onPreview = { onPreviewItem(item) },
              onToggle = { onToggleFileSelection(item.id) }
            )
          }
        }
      }
    }
  }
}
private fun SmartClusterType.iconVector(): ImageVector = when (this) {
  SmartClusterType.REDUNDANT_APKS -> Icons.Outlined.Android
  SmartClusterType.CORPSE_AND_RESIDUALS -> Icons.Outlined.CleaningServices
  SmartClusterType.EMPTY_FOLDERS -> Icons.Outlined.FolderOff
  SmartClusterType.OLD_DOWNLOADS -> Icons.Outlined.History
  SmartClusterType.SCREENSHOTS -> Icons.Outlined.Screenshot
  SmartClusterType.MESSENGER_MEDIA -> Icons.Outlined.Forum
}
