package com.nabdh.storagecleaner.ui.components
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.util.FileFormatUtils
@Composable
fun SafeDeleteConfirmationDialog(
  summary: PendingDeleteSummary,
  getCachedThumbnail: (String) -> Bitmap?,
  loadThumbnail: suspend (AnalyzedFileItem) -> Bitmap?,
  onPreviewItem: (AnalyzedFileItem) -> Unit,
  onRemoveItemFromBatch: (String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val categoryBreakdown = summary.itemsToDelete
    .groupBy { it.category }
    .mapValues { (_, list) -> list.size to list.sumOf { it.sizeBytes } }
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Outlined.DeleteForever,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    title = {
      Text(
        text = summary.title.get(lang),
        style = MaterialTheme.typography.titleLarge
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(strings.totalSelectedItemsLabel, style = MaterialTheme.typography.bodyMedium)
            Text(
              strings.itemCountValue(summary.totalCount),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Bold
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(strings.expectedReclaimedLabel, style = MaterialTheme.typography.bodyMedium)
            Text(
              FileFormatUtils.formatSize(summary.expectedReclaimedBytes, lang),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
        if (summary.warningMessage != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.errorContainer)
              .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error
            )
            Text(
              text = summary.warningMessage.get(lang),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error
            )
          }
        }
        if (summary.extraCacheBytes > 0L) {
          Text(
            text = strings.ownCacheBullet(FileFormatUtils.formatSize(summary.extraCacheBytes, lang)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
        }
        if (categoryBreakdown.isNotEmpty()) {
          Text(
            text = strings.breakdownByCategoryLabel,
            style = MaterialTheme.typography.labelLarge
          )
          categoryBreakdown.forEach { (cat, pair) ->
            Text(
              text = strings.categoryBreakdownBullet(
                cat.title(lang),
                pair.first,
                FileFormatUtils.formatSize(pair.second, lang)
              ),
              style = MaterialTheme.typography.bodyMedium
            )
          }
        }
        if (summary.itemsToDelete.isNotEmpty()) {
          HorizontalDivider()
          Text(
            text = strings.filesPreviewLabel,
            style = MaterialTheme.typography.labelLarge
          )
          Text(
            text = strings.tapEyeToInspectHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
          )
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 195.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            items(summary.itemsToDelete.take(40), key = { it.id }) { file ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                FileThumbnailAvatar(
                  item = file,
                  size = 36.dp,
                  getCachedThumbnail = getCachedThumbnail,
                  loadThumbnail = loadThumbnail,
                  onClick = { onPreviewItem(file) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${FileFormatUtils.formatSize(file.sizeBytes, lang)} • ${file.displayPath}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                IconButton(
                  onClick = { onPreviewItem(file) },
                  modifier = Modifier.size(30.dp)
                ) {
                  Icon(
                    imageVector = Icons.Outlined.RemoveRedEye,
                    contentDescription = strings.previewFileTooltip,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                }
                IconButton(
                  onClick = { onRemoveItemFromBatch(file.id) },
                  modifier = Modifier.size(30.dp)
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.removeFromBatchTooltip,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
            if (summary.itemsToDelete.size > 40) {
              item {
                Text(
                  text = strings.moreFilesNote(summary.itemsToDelete.size - 40),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = strings.permanentDeleteWarning,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
      ) {
        Text(strings.confirmFinalDeleteBtn)
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(strings.cancelBtn)
      }
    }
  )
}
