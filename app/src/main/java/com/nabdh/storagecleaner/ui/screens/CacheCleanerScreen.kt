package com.nabdh.storagecleaner.ui.screens
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils
@Composable
fun CacheCleanerScreen(
  uiState: MainUiState,
  onRequestUsagePermission: () -> Unit,
  onRefreshCache: () -> Unit,
  onCleanDirectCacheAndTemp: () -> Unit,
  onLaunchSystemClearAllCache: () -> Unit,
  onOpenSingleAppCacheSettings: (String) -> Unit,
  onUninstallUnusedApp: (String) -> Unit,
  onToggleHideSystemApps: (Boolean) -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val cacheReport = uiState.cacheReport
  val directCleanableBytes = (cacheReport?.ownAppCacheBytes ?: 0L) + (cacheReport?.sharedTempFilesBytes ?: 0L)
  var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = activeSubTab == 0,
          onClick = { activeSubTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          icon = { Icon(Icons.Outlined.CleaningServices, contentDescription = null) }
        ) {
          Text(strings.tabAppCache)
        }
        SegmentedButton(
          selected = activeSubTab == 1,
          onClick = { activeSubTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          icon = { Icon(Icons.Outlined.AppsOutage, contentDescription = null) }
        ) {
          val dormantCount = cacheReport?.unusedApps?.size ?: 0
          Text("${strings.tabUnusedAppsPrefix} ($dormantCount)")
        }
      }
    }
    if (activeSubTab == 0) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = strings.totalDetectedCacheLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = FileFormatUtils.formatSize(cacheReport?.totalAppsCacheBytes ?: 0L, lang),
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              IconButton(onClick = onRefreshCache, enabled = !uiState.isScanningCache) {
                Icon(Icons.Outlined.Refresh, contentDescription = strings.refreshCacheTooltip)
              }
            }
            Text(
              text = strings.directCleanableSubtitle(FileFormatUtils.formatSize(directCleanableBytes, lang)),
              style = MaterialTheme.typography.bodyMedium
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Button(
                onClick = onLaunchSystemClearAllCache,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.clearAllAppsCacheBtn)
              }
              OutlinedButton(
                onClick = onCleanDirectCacheAndTemp,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.cleanDirectBtn)
              }
            }
          }
        }
      }
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
          )
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.androidCacheLimitsTitle,
                style = MaterialTheme.typography.titleMedium
              )
            }
            Text(text = strings.androidCacheBulletDirect, style = MaterialTheme.typography.bodyMedium)
            Text(text = strings.androidCacheBulletSystem, style = MaterialTheme.typography.bodyMedium)
            Text(text = strings.androidCacheBulletPerApp, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }
    if (cacheReport == null || !cacheReport.usageAccessGranted) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Lock, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.usageAccessRequiredTitle,
                style = MaterialTheme.typography.titleMedium
              )
            }
            Text(
              text = strings.usageAccessRequiredDesc,
              style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onRequestUsagePermission) {
              Text(strings.enableUsageAccessBtn)
            }
          }
        }
      }
    } else if (activeSubTab == 0) {
      val displayedApps = if (uiState.hideSystemAppsInCache) {
        cacheReport.appsWithCache.filterNot { it.isSystemApp }
      } else {
        cacheReport.appsWithCache
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = strings.topCacheAppsHeader(displayedApps.size),
            style = MaterialTheme.typography.titleMedium
          )
          FilterChip(
            selected = uiState.hideSystemAppsInCache,
            onClick = { onToggleHideSystemApps(!uiState.hideSystemAppsInCache) },
            label = { Text(strings.hideSystemAppsChip) }
          )
        }
      }
      if (displayedApps.isEmpty()) {
        item {
          Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text(
              text = strings.noAppsWithCacheMsg(cacheReport.allScannedAppsCount),
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(16.dp)
            )
          }
        }
      } else {
        items(displayedApps, key = { it.packageName }) { appItem ->
          AppCacheItemCard(
            app = appItem,
            onOpenSettings = { onOpenSingleAppCacheSettings(appItem.packageName) }
          )
        }
      }
    } else {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
          )
        ) {
          Text(
            text = strings.unusedAppsBannerDesc,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
      if (cacheReport.unusedApps.isEmpty()) {
        item {
          Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text(
              text = strings.noUnusedAppsMsg,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(16.dp)
            )
          }
        }
      } else {
        items(cacheReport.unusedApps, key = { it.packageName }) { dormant ->
          UnusedAppCard(
            app = dormant,
            onUninstall = { onUninstallUnusedApp(dormant.packageName) },
            onOpenInfo = { onOpenSingleAppCacheSettings(dormant.packageName) }
          )
        }
      }
    }
  }
}
@Composable
private fun AppCacheItemCard(
  app: AppCacheInfo,
  onOpenSettings: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val iconBitmap = remember(app.packageName, app.icon) {
    app.icon?.toSafeBitmap(96)?.asImageBitmap()
  }
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      AppIconOrInitial(iconBitmap = iconBitmap, appName = app.appName)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = app.appName,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = strings.appCacheLine(
            FileFormatUtils.formatSize(app.cacheBytes, lang),
            FileFormatUtils.formatSize(app.appBytes, lang)
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
        )
      }
      OutlinedButton(onClick = onOpenSettings) {
        Text(strings.cleanSingleAppBtn)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}
@Composable
private fun UnusedAppCard(
  app: UnusedAppInfo,
  onUninstall: () -> Unit,
  onOpenInfo: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  val iconBitmap = remember(app.packageName, app.icon) {
    app.icon?.toSafeBitmap(96)?.asImageBitmap()
  }
  Card(
    onClick = onOpenInfo,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      AppIconOrInitial(iconBitmap = iconBitmap, appName = app.appName)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = app.appName,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = strings.unusedAppStatsLine(
            days = app.daysSinceLastUse,
            totalSize = FileFormatUtils.formatSize(app.totalBytes, lang),
            dataSize = FileFormatUtils.formatSize(app.dataBytes, lang)
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
        )
      }
      Button(
        onClick = onUninstall,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
      ) {
        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.uninstallAppBtn)
      }
    }
  }
}
@Composable
private fun AppIconOrInitial(
  iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
  appName: String
) {
  if (iconBitmap != null) {
    Image(
      bitmap = iconBitmap,
      contentDescription = appName,
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(10.dp))
    )
  } else {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = appName.take(1),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer
      )
    }
  }
}
private fun Drawable.toSafeBitmap(maxPx: Int): Bitmap? {
  return runCatching {
    if (this is BitmapDrawable && bitmap != null) {
      return bitmap
    }
    val w = intrinsicWidth.coerceIn(1, maxPx)
    val h = intrinsicHeight.coerceIn(1, maxPx)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    bmp
  }.getOrNull()
}
