package com.nabdh.storagecleaner.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.model.AppCacheInfo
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
    onToggleHideSystemApps: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val cacheReport = uiState.cacheReport
    val directCleanableBytes = (cacheReport?.ownAppCacheBytes ?: 0L) + (cacheReport?.sharedTempFilesBytes ?: 0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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

        if (cacheReport == null || !cacheReport.usageAccessGranted) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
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
        } else {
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
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.appName,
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
                        text = app.appName.take(1),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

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
