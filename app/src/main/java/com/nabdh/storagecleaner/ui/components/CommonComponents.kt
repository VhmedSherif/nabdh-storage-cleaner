package com.nabdh.storagecleaner.ui.components
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.theme.CategoryApksColor
import com.nabdh.storagecleaner.ui.theme.CategoryAudioColor
import com.nabdh.storagecleaner.ui.theme.CategoryDocsColor
import com.nabdh.storagecleaner.ui.theme.CategoryImagesColor
import com.nabdh.storagecleaner.ui.theme.CategoryOtherColor
import com.nabdh.storagecleaner.ui.theme.CategoryTempColor
import com.nabdh.storagecleaner.ui.theme.CategoryVideosColor
import com.nabdh.storagecleaner.util.FileFormatUtils
fun FileCategory.accentColor(): Color = when (this) {
  FileCategory.IMAGES -> CategoryImagesColor
  FileCategory.VIDEOS -> CategoryVideosColor
  FileCategory.AUDIO -> CategoryAudioColor
  FileCategory.DOCUMENTS -> CategoryDocsColor
  FileCategory.APKS -> CategoryApksColor
  FileCategory.TEMP -> CategoryTempColor
  FileCategory.OTHER -> CategoryOtherColor
}
fun FileCategory.iconVector(): ImageVector = when (this) {
  FileCategory.IMAGES -> Icons.Outlined.Image
  FileCategory.VIDEOS -> Icons.Outlined.VideoFile
  FileCategory.AUDIO -> Icons.Outlined.AudioFile
  FileCategory.DOCUMENTS -> Icons.Outlined.Description
  FileCategory.APKS -> Icons.Outlined.Android
  FileCategory.TEMP -> Icons.Outlined.CleaningServices
  FileCategory.OTHER -> Icons.Outlined.Folder
}
@Composable
fun StorageGaugeCard(
  overview: StorageOverview,
  scanModeLabel: String,
  modifier: Modifier = Modifier
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val primaryColor = MaterialTheme.colorScheme.primary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val usedPercent = (overview.usedFraction * 100f).toInt()
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
      Box(
        modifier = Modifier.size(108.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.size(98.dp)) {
          val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
          drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
          )
          drawArc(
            color = primaryColor,
            startAngle = -90f,
            sweepAngle = 360f * overview.usedFraction,
            useCenter = false,
            style = stroke
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "$usedPercent%",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = strings.usedShort,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.storageSummaryTitle,
          style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        StorageMetricRow(
          label = strings.usedSpaceLabel,
          value = FileFormatUtils.formatSize(overview.usedBytes, lang)
        )
        StorageMetricRow(
          label = strings.freeSpaceLabel,
          value = FileFormatUtils.formatSize(overview.availableBytes, lang)
        )
        StorageMetricRow(
          label = strings.totalSpaceLabel,
          value = FileFormatUtils.formatSize(overview.totalBytes, lang)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = scanModeLabel,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}
@Composable
fun LifetimeSavedCard(history: CleaningHistoryStats) {
  if (history.totalSessionsCount <= 0 && history.lifetimeFreedBytes <= 0L) return
  val strings = LocalAppStrings.current
  val lang = strings.language
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Outlined.Verified,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp)
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.lifetimeSavedTitle,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
          text = strings.lifetimeSavedSubtitle(history.lifetimeCleanedItems, history.totalSessionsCount),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Text(
        text = FileFormatUtils.formatSize(history.lifetimeFreedBytes, lang),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}
@Composable
fun SearchAndSortBar(
  searchQuery: String,
  onSearchChange: (String) -> Unit,
  sortOption: FileSortOption,
  onSortChange: (FileSortOption) -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchChange,
      modifier = Modifier.fillMaxWidth(),
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      placeholder = { Text(strings.searchFilesPlaceholder) },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchChange("") }) {
            Icon(Icons.Outlined.Close, contentDescription = strings.clearSearchTooltip)
          }
        }
      }
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FileSortOption.entries.forEach { opt ->
        FilterChip(
          selected = sortOption == opt,
          onClick = { onSortChange(opt) },
          label = { Text(opt.label(lang)) }
        )
      }
    }
  }
}
@Composable
private fun StorageMetricRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold
    )
  }
}
@Composable
fun FileThumbnailAvatar(
  item: AnalyzedFileItem,
  size: Dp = 46.dp,
  getCachedThumbnail: ((String) -> Bitmap?)? = null,
  loadThumbnail: (suspend (AnalyzedFileItem) -> Bitmap?)? = null,
  onClick: (() -> Unit)? = null
) {
  val accent = item.category.accentColor()
  var bitmap by remember(item.id) { mutableStateOf(getCachedThumbnail?.invoke(item.id)) }
  LaunchedEffect(item.id) {
    if (bitmap == null && loadThumbnail != null && !item.isDirectory) {
      bitmap = loadThumbnail(item)
    }
  }
  val boxMod = Modifier
    .size(size)
    .clip(RoundedCornerShape(12.dp))
    .background(accent.copy(alpha = 0.14f))
    .let { m -> if (onClick != null) m.clickable { onClick() } else m }
  Box(modifier = boxMod, contentAlignment = Alignment.Center) {
    val bmp = bitmap
    if (bmp != null) {
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = item.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    } else {
      Icon(
        imageVector = if (item.isDirectory) Icons.Outlined.Folder else item.category.iconVector(),
        contentDescription = item.name,
        tint = accent,
        modifier = Modifier.size(size * 0.52f)
      )
    }
  }
}
@Composable
fun SelectableFileRow(
  item: AnalyzedFileItem,
  isSelected: Boolean,
  isProtected: Boolean = false,
  badgeText: String? = null,
  getCachedThumbnail: ((String) -> Bitmap?)? = null,
  loadThumbnail: (suspend (AnalyzedFileItem) -> Bitmap?)? = null,
  onPreview: (() -> Unit)? = null,
  onToggle: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val catTitle = item.category.title(lang)
  val effectiveBadge = when {
    isProtected -> strings.protectedBadge
    badgeText != null -> badgeText
    item.apkMetadata != null -> item.apkMetadata.installStatus.badge(lang)
    item.ownerOrphanPackage != null -> strings.orphanPackageBadge(item.ownerOrphanPackage)
    else -> null
  }
  Card(
    onClick = onToggle,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        isProtected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surface
      }
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (isProtected) {
        Icon(
          imageVector = Icons.Outlined.Shield,
          contentDescription = strings.protectedBadge,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .padding(horizontal = 10.dp)
            .size(22.dp)
        )
      } else {
        Checkbox(checked = isSelected, onCheckedChange = { onToggle() })
      }
      Spacer(modifier = Modifier.width(4.dp))
      FileThumbnailAvatar(
        item = item,
        size = 46.dp,
        getCachedThumbnail = getCachedThumbnail,
        loadThumbnail = loadThumbnail,
        onClick = onPreview
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        if (effectiveBadge != null) {
          Text(
            text = effectiveBadge,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .padding(vertical = 2.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(MaterialTheme.colorScheme.primaryContainer)
              .padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
        Text(
          text = item.displayPath,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "$catTitle • ${FileFormatUtils.formatDate(item.lastModifiedMillis, lang)}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = FileFormatUtils.formatSize(item.sizeBytes, lang),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
        if (onPreview != null) {
          IconButton(
            onClick = onPreview,
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.RemoveRedEye,
              contentDescription = strings.previewFileTooltip,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }
  }
}
