package com.nabdh.storagecleaner.domain.repository
import android.content.Intent
import com.nabdh.storagecleaner.domain.model.*
interface AppInspectorRepository {
  fun getInstalledPackageVersions(): Map<String, Pair<String, Long>>
  fun inspectApkFile(filePath: String, installedMap: Map<String, Pair<String, Long>>): ApkMetadata?
  fun calculateOwnCacheBytes(): Long
  fun buildSystemClearAllCacheIntent(): Intent
  suspend fun analyzeCacheAndUnusedApps(sharedTempBytes: Long, minUnusedDays: Int = 30): CacheAnalysisReport
  suspend fun cleanDirectCacheAndTempFiles(tempFilesToDelete: List<AnalyzedFileItem>): DeleteResult
}
