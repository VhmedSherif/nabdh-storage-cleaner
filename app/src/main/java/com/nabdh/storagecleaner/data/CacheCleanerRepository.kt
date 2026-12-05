package com.nabdh.storagecleaner.data

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import com.nabdh.storagecleaner.model.AnalyzedFileItem
import com.nabdh.storagecleaner.model.AppCacheInfo
import com.nabdh.storagecleaner.model.CacheAnalysisReport
import com.nabdh.storagecleaner.model.DeleteResult
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * مستودع حساب حجم الكاش للتطبيقات وتنفيذ التنظيف المباشر والنظامي المتاح في أندرويد الحديث.
 */
class CacheCleanerRepository(private val context: Context) {

    /**
     * تحليل كاش التطبيق الحالي + كاش جميع التطبيقات المثبتة عبر StorageStatsManager.
     */
    suspend fun analyzeAppsCache(sharedTempBytes: Long): CacheAnalysisReport = withContext(Dispatchers.IO) {
        val ownCacheBytes = calculateOwnCacheBytes()
        val hasUsageAccess = PermissionHelper.hasUsageStatsPermission(context)

        if (!hasUsageAccess) {
            return@withContext CacheAnalysisReport(
                ownAppCacheBytes = ownCacheBytes,
                sharedTempFilesBytes = sharedTempBytes,
                totalAppsCacheBytes = ownCacheBytes,
                appsWithCache = emptyList(),
                allScannedAppsCount = 0,
                usageAccessGranted = false
            )
        }

        val pm = context.packageManager
        val storageStatsManager =
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val userHandle = Process.myUserHandle()

        val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(0)
        }

        val appCacheList = mutableListOf<AppCacheInfo>()
        var totalAppsCache = 0L

        for (appInfo in installedApps) {
            currentCoroutineContext().ensureActive()
            runCatching {
                val storageUuid = appInfo.storageUuid
                val stats = storageStatsManager.queryStatsForPackage(
                    storageUuid,
                    appInfo.packageName,
                    userHandle
                )
                val cacheBytes = stats.cacheBytes.coerceAtLeast(0L)
                totalAppsCache += cacheBytes

                if (cacheBytes > 0L) {
                    val label = pm.getApplicationLabel(appInfo)?.toString()
                        ?.takeIf { it.isNotBlank() } ?: appInfo.packageName
                    val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

                    appCacheList.add(
                        AppCacheInfo(
                            packageName = appInfo.packageName,
                            appName = label,
                            cacheBytes = cacheBytes,
                            dataBytes = stats.dataBytes.coerceAtLeast(0L),
                            appBytes = stats.appBytes.coerceAtLeast(0L),
                            isSystemApp = isSystem,
                            icon = icon
                        )
                    )
                }
            }
        }

        CacheAnalysisReport(
            ownAppCacheBytes = ownCacheBytes,
            sharedTempFilesBytes = sharedTempBytes,
            totalAppsCacheBytes = totalAppsCache.coerceAtLeast(ownCacheBytes),
            appsWithCache = appCacheList.sortedByDescending { it.cacheBytes },
            allScannedAppsCount = installedApps.size,
            usageAccessGranted = true
        )
    }

    /**
     * حساب حجم الكاش الداخلي والخارجي الخاص بتطبيق نبض التخزين نفسه.
     */
    fun calculateOwnCacheBytes(): Long {
        val dirs = buildList {
            add(context.cacheDir)
            add(context.codeCacheDir)
            context.externalCacheDirs?.filterNotNull()?.let { addAll(it) }
        }.distinctBy { it.absolutePath }

        return dirs.sumOf { folderSize(it) }
    }

    /**
     * تنظيف الكاش المتاح برمجياً بشكل مباشر (كاش التطبيق نفسه + الملفات المؤقتة المحددة في التخزين المشترك).
     */
    suspend fun cleanDirectCacheAndTempFiles(
        tempFilesToDelete: List<AnalyzedFileItem>
    ): DeleteResult = withContext(Dispatchers.IO) {
        val beforeOwnCache = calculateOwnCacheBytes()
        val ownDirs = buildList {
            add(context.cacheDir)
            add(context.codeCacheDir)
            context.externalCacheDirs?.filterNotNull()?.let { addAll(it) }
        }.distinctBy { it.absolutePath }

        var cleanedOwnDir = false
        for (dir in ownDirs) {
            if (deleteChildrenOnly(dir)) {
                cleanedOwnDir = true
            }
        }
        val afterOwnCache = calculateOwnCacheBytes()
        val freedFromOwnCache = (beforeOwnCache - afterOwnCache).coerceAtLeast(0L)

        var deletedFilesCount = if (cleanedOwnDir && freedFromOwnCache > 0L) 1 else 0
        var freedTotal = freedFromOwnCache
        var failedCount = 0

        for (tempItem in tempFilesToDelete) {
            currentCoroutineContext().ensureActive()
            val deleted = runCatching {
                when {
                    tempItem.absolutePath != null -> File(tempItem.absolutePath).delete()
                    tempItem.contentUri != null ->
                        context.contentResolver.delete(tempItem.contentUri, null, null) > 0
                    else -> false
                }
            }.getOrDefault(false)

            if (deleted) {
                deletedFilesCount++
                freedTotal += tempItem.sizeBytes
            } else {
                failedCount++
            }
        }

        DeleteResult(
            deletedCount = deletedFilesCount,
            freedBytes = freedTotal,
            failedCount = failedCount
        )
    }

    /**
     * إنشاء Intent رسمي لطلب مسح الكاش على مستوى النظام:
     * - في أندرويد 11+ (API 30+): يستدعي نافذة النظام الرسمية ACTION_CLEAR_APP_CACHE لمسح كاش جميع التطبيقات بموافقة المستخدم.
     * - في الإصدارات الأقدم أو عند عدم دعم الروم: ينتقل إلى مدير التخزين الرسمي ACTION_MANAGE_STORAGE.
     */
    fun buildSystemClearAllCacheIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val clearAllIntent = Intent(StorageManager.ACTION_CLEAR_APP_CACHE)
            if (clearAllIntent.resolveActivity(context.packageManager) != null) {
                return clearAllIntent
            }
        }
        val manageStorageIntent = Intent(StorageManager.ACTION_MANAGE_STORAGE)
        if (manageStorageIntent.resolveActivity(context.packageManager) != null) {
            return manageStorageIntent
        }
        return Intent(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
    }

    private fun folderSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        val children = dir.listFiles() ?: return 0L
        var total = 0L
        for (child in children) {
            total += if (child.isDirectory) folderSize(child) else child.length()
        }
        return total
    }

    private fun deleteChildrenOnly(dir: File?): Boolean {
        if (dir == null || !dir.exists() || !dir.isDirectory) return false
        val children = dir.listFiles() ?: return false
        var anyDeleted = false
        for (child in children) {
            if (child.isDirectory) {
                deleteChildrenOnly(child)
            }
            if (runCatching { child.delete() }.getOrDefault(false)) {
                anyDeleted = true
            }
        }
        return anyDeleted
    }
}
