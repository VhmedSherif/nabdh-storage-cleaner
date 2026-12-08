package com.nabdh.storagecleaner.data.repository
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
class DeviceBoosterRepositoryImpl(
  private val context: Context
) : DeviceBoosterRepository {
  override fun readRamStatus(): RamStatus {
    return runCatching {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
      val memInfo = ActivityManager.MemoryInfo()
      am.getMemoryInfo(memInfo)
      val total = memInfo.totalMem.coerceAtLeast(1L)
      val avail = memInfo.availMem.coerceIn(0L, total)
      RamStatus(
        totalRamBytes = total,
        usedRamBytes = (total - avail).coerceAtLeast(0L),
        availableRamBytes = avail,
        isLowMemory = memInfo.lowMemory
      )
    }.getOrDefault(RamStatus())
  }
  override suspend fun performQuickBoost(protectedPaths: Set<String>): BoostReport = withContext(Dispatchers.IO) {
    val ramBefore = readRamStatus()
    // 1. Safely stop idle background processes of user & non-critical apps using official Android API
    val stoppedCount = trimBackgroundAppProcesses()
    // 2. Clean own internal/external cache + safe disposable temp junk (respecting Whitelist Shield)
    val (cacheFreedBytes, cleanedCount) = sweepDisposableCacheAndTemp(protectedPaths)
    // 3. Encourage VM heap compaction and give ActivityManager a brief window to update memory pages
    runCatching { Runtime.getRuntime().gc() }
    delay(280L)
    val ramAfter = readRamStatus()
    val ramFreed = (ramAfter.availableRamBytes - ramBefore.availableRamBytes).coerceAtLeast(0L)
    BoostReport(
      ramBefore = ramBefore,
      ramAfter = ramAfter,
      ramFreedBytes = ramFreed,
      stoppedBackgroundPackagesCount = stoppedCount,
      cacheAndTempFreedBytes = cacheFreedBytes,
      cleanedTempCount = cleanedCount
    )
  }
  private fun trimBackgroundAppProcesses(): Int {
    return runCatching {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
      val pm = context.packageManager
      val homePackages = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        pm.queryIntentActivities(homeIntent, 0)
          .mapNotNull { it.activityInfo?.packageName }
          .toSet()
      }.getOrDefault(emptySet())
      val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(0)
      }
      var targeted = 0
      for (app in installedApps) {
        val pkg = app.packageName
        if (pkg == context.packageName || pkg in homePackages) continue
        if (CRITICAL_SYSTEM_PREFIXES.any { pkg.startsWith(it) }) continue
        val isCorePureSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
          (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0 &&
          (app.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
        if (isCorePureSystem) continue
        val isUserOrUpdatedApp = (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
          (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        if (isUserOrUpdatedApp) {
          runCatching {
            am.killBackgroundProcesses(pkg)
            targeted++
          }
        }
      }
      targeted
    }.getOrDefault(0)
  }
  private fun sweepDisposableCacheAndTemp(protectedPaths: Set<String>): Pair<Long, Int> {
    var freedBytes = 0L
    var cleanedCount = 0
    // A. Own app internal & external cache directories
    val ownCacheDirs = buildList {
      add(context.cacheDir)
      add(context.codeCacheDir)
      context.externalCacheDirs?.filterNotNull()?.let { addAll(it) }
    }.distinctBy { it.absolutePath }
    for (dir in ownCacheDirs) {
      val before = folderBytes(dir)
      if (deleteChildrenSafely(dir)) {
        val after = folderBytes(dir)
        val delta = (before - after).coerceAtLeast(0L)
        if (delta > 0L) {
          freedBytes += delta
          cleanedCount++
        }
      }
    }
    // B. Fast bounded sweep of safe disposable temp files (.tmp, .cache, .exo, .crdownload, .thumbdata)
    // when All-Files Access is granted — strictly skipping any protected whitelist path!
    if (PermissionHelper.hasFullStorageAccess(context)) {
      runCatching {
        val root = Environment.getExternalStorageDirectory()
        val rootPrefix = root.absolutePath.trimEnd('/')
        val quickTargets = listOf(
          File(root, "DCIM/.thumbnails"),
          File(root, "Pictures/.thumbnails"),
          File(root, "Download"),
          File(root, "Temp"),
          File(root, "temp")
        )
        for (folder in quickTargets) {
          if (!folder.exists() || !folder.isDirectory) continue
          val children = folder.listFiles() ?: continue
          for (child in children) {
            if (!child.isFile) continue
            val relPath = child.absolutePath.removePrefix(rootPrefix)
            if (isPathProtected(relPath, protectedPaths)) continue
            val lower = child.name.lowercase(Locale.ROOT)
            val ext = lower.substringAfterLast('.', "")
            val isSafeDisposable = lower.startsWith(".thumbdata") ||
              lower == "thumbs.db" ||
              ext in FAST_DISPOSABLE_EXTENSIONS
            if (isSafeDisposable) {
              val len = child.length()
              if (runCatching { child.delete() }.getOrDefault(false)) {
                freedBytes += len
                cleanedCount++
              }
            }
          }
        }
      }
    }
    return freedBytes to cleanedCount
  }
  private fun isPathProtected(displayPath: String, protectedKeys: Set<String>): Boolean {
    if (displayPath in protectedKeys || "file:$displayPath" in protectedKeys) return true
    return protectedKeys.any { rule ->
      rule.startsWith("/") && rule.length > 1 && displayPath.startsWith("$rule/")
    }
  }
  private fun folderBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    val children = dir.listFiles() ?: return 0L
    var sum = 0L
    for (c in children) {
      sum += if (c.isDirectory) folderBytes(c) else c.length()
    }
    return sum
  }
  private fun deleteChildrenSafely(dir: File?): Boolean {
    if (dir == null || !dir.exists() || !dir.isDirectory) return false
    val children = dir.listFiles() ?: return false
    var any = false
    for (c in children) {
      if (c.isDirectory) deleteChildrenSafely(c)
      if (runCatching { c.delete() }.getOrDefault(false)) any = true
    }
    return any
  }
  companion object {
    private val FAST_DISPOSABLE_EXTENSIONS = setOf(
      "tmp", "temp", "cache", "exo", "crdownload", "part"
    )
    private val CRITICAL_SYSTEM_PREFIXES = listOf(
      "android",
      "com.android.systemui",
      "com.android.phone",
      "com.android.settings",
      "com.android.inputmethod",
      "com.google.android.inputmethod",
      "com.samsung.android.honeyboard",
      "com.google.android.gms",
      "com.google.android.gsf",
      "com.android.providers."
    )
  }
}
