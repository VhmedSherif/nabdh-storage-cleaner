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
import com.nabdh.storagecleaner.ui.viewmodel.MainUiState
import com.nabdh.storagecleaner.util.FileFormatUtils

/**
 * شاشة تنظيف الكاش:
 * تعرض حجم الكاش الإجمالي ولكل تطبيق، وتتيح التنظيف المباشر، التنظيف الشامل عبر حوار النظام،
 * أو فتح شاشة تخزين تطبيق بعينه، مع شرح صريح لقيود أندرويد الحديثة.
 */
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
    val cacheReport = uiState.cacheReport
    val directCleanableBytes = (cacheReport?.ownAppCacheBytes ?: 0L) + (cacheReport?.sharedTempFilesBytes ?: 0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // بطاقة ملخص الكاش وأزرار التنظيف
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
                                text = "إجمالي كاش التطبيقات المكتشف",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FileFormatUtils.formatSizeAr(cacheReport?.totalAppsCacheBytes ?: 0L),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onRefreshCache, enabled = !uiState.isScanningCache) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث الكاش")
                        }
                    }

                    Text(
                        text = "قابلة للتنظيف المباشر الفوري (كاش التطبيق + الملفات المؤقتة المشتركة): ${FileFormatUtils.formatSizeAr(directCleanableBytes)}",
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
                            Text("مسح كاش كل التطبيقات")
                        }
                        OutlinedButton(
                            onClick = onCleanDirectCacheAndTemp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تنظيف المباشر")
                        }
                    }
                }
            }
        }

        // بطاقة التوضيح التقني الصريح لما يسمح به أندرويد وما يقيده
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
                            text = "ما يمكن وما لا يمكن تنظيفه في أندرويد الحديث",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "• ما ينظف مباشرةً بتأكيدك: كاش التطبيق الحالي وجميع الملفات المؤقتة (.tmp/.log/.bak) في المساحة المشتركة.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• كاش كل التطبيقات دفعة واحدة: يستدعي نافذة أندرويد الرسمية (ACTION_CLEAR_APP_CACHE في أندرويد 11+) لمسح الكاش المؤقت بأمان عبر النظام.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• كاش تطبيق بعينه: يمنع أندرويد 6.0+ أي تطبيق خارجي من حذف مجلد الكاش الخاص بالتطبيقات الأخرى مباشرةً لحماية الخصوصية، لذا يفتح لك زر التطبيق شاشة التخزين الخاصة به لمسحه بنقرة واحدة.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // طلب صلاحية إحصاءات الاستخدام إذا لم تكن ممنوحة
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
                                text = "مطلوب إذن «بيانات الاستخدام» لعرض كاش كل تطبيق",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "يفرِض نظام أندرويد 8.0+ صلاحية PACKAGE_USAGE_STATS للسماح بقراءة حجم الكاش لكل تطبيق عبر خدمة StorageStatsManager دون الوصول لبياناتك الشخصية.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onRequestUsagePermission) {
                            Text("تفعيل إذن إحصاءات الاستخدام")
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
                        text = "التطبيقات الأعلى استهلاكاً للكاش (${displayedApps.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FilterChip(
                        selected = uiState.hideSystemAppsInCache,
                        onClick = { onToggleHideSystemApps(!uiState.hideSystemAppsInCache) },
                        label = { Text("إخفاء تطبيقات النظام") }
                    )
                }
            }

            if (displayedApps.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = "لا توجد تطبيقات تحتوي على كاش مؤقت ملحوظ حالياً (تم فحص ${cacheReport.allScannedAppsCount} تطبيق).",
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
                    text = "كاش مؤقت: ${FileFormatUtils.formatSizeAr(app.cacheBytes)} • التطبيق: ${FileFormatUtils.formatSizeAr(app.appBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(onClick = onOpenSettings) {
                Text("تنظيف")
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
