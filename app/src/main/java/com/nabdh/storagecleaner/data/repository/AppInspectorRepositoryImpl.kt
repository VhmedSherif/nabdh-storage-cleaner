package com.nabdh.storagecleaner.data.repository
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
class AppInspectorRepositoryImpl(private val context: Context) : AppInspectorRepository {
  override fun getInstalledPackageVersions(): Map<String, Pair<String, Long>> {
    val pm = context.packageManager
    val packages: List<PackageInfo> = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(0)
      }
    }.getOrDefault(emptyList())
    val map = HashMap<String, Pair<String, Long>>(packages.size)
    for (pkg in packages) {
      val verName = pkg.versionName ?: "1.0"
      val verCode = PackageInfoCompat.getLongVersionCode(pkg)
      map[pkg.packageName] = verName to verCode
    }
    return map
  }
  override fun inspectApkFile(
    filePath: String,
    installedMap: Map<String, Pair<String, Long>>
  ): ApkMetadata? {
    val file = File(filePath)
    if (!file.exists() || !file.isFile) return null
    val pm = context.packageManager
    val archiveInfo: PackageInfo? = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageArchiveInfo(filePath, PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(filePath, 0)
      }
    }.getOrNull()
    if (archiveInfo == null) {
      return ApkMetadata(
        appLabel = file.nameWithoutExtension,
        packageName = "corrupt.or.incomplete.apk",
        versionName = "-",
        versionCode = 0L,
        minSdk = 0,
        targetSdk = 0,
        installStatus = ApkInstallStatus.CORRUPT_ARCHIVE
      )
    }
    val appInfo = archiveInfo.applicationInfo
    appInfo?.apply {
      sourceDir = filePath
      publicSourceDir = filePath
    }
    val label = appInfo?.let {
      runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
    }?.takeIf { it.isNotBlank() } ?: archiveInfo.packageName
    val apkVerCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
    val apkVerName = archiveInfo.versionName ?: "$apkVerCode"
    val installed = installedMap[archiveInfo.packageName]
    val status = when {
      installed == null -> ApkInstallStatus.NOT_INSTALLED
      apkVerCode < installed.second -> ApkInstallStatus.OLDER_THAN_INSTALLED
      apkVerCode == installed.second -> ApkInstallStatus.INSTALLED_SAME
      else -> ApkInstallStatus.NEWER_UPDATE
    }
    val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && appInfo != null) {
      appInfo.minSdkVersion
    } else {
      0
    }
    return ApkMetadata(
      appLabel = label,
      packageName = archiveInfo.packageName,
      versionName = apkVerName,
      versionCode = apkVerCode,
      minSdk = minSdk,
      targetSdk = appInfo?.targetSdkVersion ?: 0,
      installStatus = status,
      installedVersionName = installed?.first
    )
  }
  override suspend fun analyzeCacheAndUnusedApps(sharedTempBytes: Long, minUnusedDays: Int): CacheAnalysisReport = withContext(Dispatchers.IO) {
    val ownCacheBytes = calculateOwnCacheBytes()
    val hasUsageAccess = PermissionHelper.hasUsageStatsPermission(context)
    if (!hasUsageAccess) {
      return@withContext CacheAnalysisReport(
        ownAppCacheBytes = ownCacheBytes,
        sharedTempFilesBytes = sharedTempBytes,
        totalAppsCacheBytes = ownCacheBytes,
        appsWithCache = emptyList(),
        unusedApps = emptyList(),
        allScannedAppsCount = 0,
        usageAccessGranted = false
      )
    }
    val pm = context.packageManager
    val storageStatsManager =
      context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
    val usageStatsManager =
      context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    val userHandle = Process.myUserHandle()
    val now = System.currentTimeMillis()
    val oneYearAgo = now - 365L * DAY_MILLIS
    val usageMap = runCatching {
      usageStatsManager?.queryAndAggregateUsageStats(oneYearAgo, now).orEmpty()
    }.getOrDefault(emptyMap())
    val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
    } else {
      @Suppress("DEPRECATION")
      pm.getInstalledApplications(0)
    }
    val appCacheList = mutableListOf<AppCacheInfo>()
    val unusedAppsList = mutableListOf<UnusedAppInfo>()
    var totalAppsCache = 0L
    for (appInfo in installedApps) {
      currentCoroutineContext().ensureActive()
      runCatching {
        val stats = storageStatsManager.queryStatsForPackage(
          appInfo.storageUuid,
          appInfo.packageName,
          userHandle
        )
        val cacheBytes = stats.cacheBytes.coerceAtLeast(0L)
        val dataBytes = stats.dataBytes.coerceAtLeast(0L)
        val appBytes = stats.appBytes.coerceAtLeast(0L)
        totalAppsCache += cacheBytes
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
          (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        val label by lazy {
          pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
            ?: appInfo.packageName
        }
        val icon by lazy {
          runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
        }
        if (cacheBytes > 0L) {
          appCacheList.add(
            AppCacheInfo(
              packageName = appInfo.packageName,
              appName = label,
              cacheBytes = cacheBytes,
              dataBytes = dataBytes,
              appBytes = appBytes,
              isSystemApp = isSystem,
              icon = icon
            )
          )
        }
        if (!isSystem && appInfo.packageName != context.packageName && pm.getLaunchIntentForPackage(appInfo.packageName) != null) {
          val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(appInfo.packageName, PackageManager.PackageInfoFlags.of(0L))
          } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(appInfo.packageName, 0)
          }
          val lastUsed = usageMap[appInfo.packageName]?.lastTimeUsed ?: 0L
          val effectiveLastTouch = maxOf(lastUsed, pkgInfo.firstInstallTime)
          val daysInactive = ((now - effectiveLastTouch).coerceAtLeast(0L) / DAY_MILLIS).toInt()
          if (daysInactive >= minUnusedDays) {
            val totalOccupied = appBytes + dataBytes
            unusedAppsList.add(
              UnusedAppInfo(
                packageName = appInfo.packageName,
                appName = label,
                totalBytes = totalOccupied.coerceAtLeast(cacheBytes),
                appBytes = appBytes,
                dataBytes = dataBytes,
                cacheBytes = cacheBytes,
                daysSinceLastUse = daysInactive,
                neverOpenedInWindow = lastUsed <= 0L,
                icon = icon
              )
            )
          }
        }
      }
    }
    CacheAnalysisReport(
      ownAppCacheBytes = ownCacheBytes,
      sharedTempFilesBytes = sharedTempBytes,
      totalAppsCacheBytes = totalAppsCache.coerceAtLeast(ownCacheBytes),
      appsWithCache = appCacheList.sortedByDescending { it.cacheBytes },
      unusedApps = unusedAppsList.sortedByDescending { it.totalBytes },
      allScannedAppsCount = installedApps.size,
      usageAccessGranted = true
    )
  }
  override fun calculateOwnCacheBytes(): Long {
    val dirs = buildList {
      add(context.cacheDir)
      add(context.codeCacheDir)
      context.externalCacheDirs?.filterNotNull()?.let { addAll(it) }
    }.distinctBy { it.absolutePath }
    return dirs.sumOf { folderSize(it) }
  }
  override suspend fun cleanDirectCacheAndTempFiles(tempFilesToDelete: List<AnalyzedFileItem>): DeleteResult = withContext(Dispatchers.IO) {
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
  override fun buildSystemClearAllCacheIntent(): Intent {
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
    return Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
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
  companion object {
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
  }
}
