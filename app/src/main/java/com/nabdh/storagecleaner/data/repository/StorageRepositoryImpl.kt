package com.nabdh.storagecleaner.data.repository
import android.app.usage.StorageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.file.Files
class StorageRepositoryImpl(
  private val context: Context,
  private val classifyFileUseCase: ClassifyFileUseCase
) : StorageRepository {
  override fun readPermissionsStatus(safTreeUri: Uri?): AppPermissionsStatus {
    val safLabel = safTreeUri?.let {
      DocumentFile.fromTreeUri(context, it)?.name ?: it.lastPathSegment
    }
    return AppPermissionsStatus(
      hasFullFileAccess = PermissionHelper.hasFullStorageAccess(context),
      hasMediaAccess = PermissionHelper.hasPartialMediaAccess(context),
      hasSafTreeAccess = safTreeUri != null,
      safTreeLabel = safLabel,
      hasUsageStatsAccess = PermissionHelper.hasUsageStatsPermission(context)
    )
  }
  override fun readStorageOverview(): StorageOverview {
    return runCatching {
      val storageStatsManager =
        context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
      val total = storageStatsManager.getTotalBytes(StorageManager.UUID_DEFAULT)
      val free = storageStatsManager.getFreeBytes(StorageManager.UUID_DEFAULT)
      StorageOverview(
        totalBytes = total,
        usedBytes = (total - free).coerceAtLeast(0L),
        availableBytes = free.coerceAtLeast(0L)
      )
    }.getOrElse {
      val statFs = StatFs(Environment.getDataDirectory().absolutePath)
      val total = statFs.totalBytes
      val avail = statFs.availableBytes
      StorageOverview(
        totalBytes = total,
        usedBytes = (total - avail).coerceAtLeast(0L),
        availableBytes = avail.coerceAtLeast(0L)
      )
    }
  }
  override fun persistSafUriPermission(uri: Uri): String {
    runCatching {
      val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      context.contentResolver.takePersistableUriPermission(uri, takeFlags)
    }
    return DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment ?: "SAF"
  }
  override fun openItemStream(item: AnalyzedFileItem): InputStream? {
    return runCatching {
      when {
        item.absolutePath != null -> File(item.absolutePath).inputStream()
        item.contentUri != null -> context.contentResolver.openInputStream(item.contentUri)
        else -> null
      }
    }.getOrNull()
  }
  override suspend fun scanRawStorage(
    safTreeUri: Uri?,
    installedPackages: Set<String>,
    onProgress: suspend (ScanProgress) -> Unit
  ): RawStorageScanData = withContext(Dispatchers.IO) {
    val overview = readStorageOverview()
    when {
      PermissionHelper.hasFullStorageAccess(context) -> {
        val rootDir = Environment.getExternalStorageDirectory()
        val fsScan = scanFileSystemRoot(rootDir, installedPackages, onProgress)
        RawStorageScanData(
          overview = overview,
          scanMode = ScanSourceMode.FULL_STORAGE,
          scannedFolderLabel = rootDir.absolutePath,
          files = fsScan.files,
          emptyDirectories = fsScan.emptyDirs,
          orphanRemnantDirectories = fsScan.orphanDirs
        )
      }
      safTreeUri != null -> {
        val treeDoc = DocumentFile.fromTreeUri(context, safTreeUri)
        val label = treeDoc?.name ?: safTreeUri.lastPathSegment ?: "SAF"
        val items = if (treeDoc != null) scanSafTree(treeDoc, label, onProgress) else emptyList()
        RawStorageScanData(
          overview = overview,
          scanMode = ScanSourceMode.SAF_FOLDER,
          scannedFolderLabel = label,
          files = items,
          emptyDirectories = emptyList(),
          orphanRemnantDirectories = emptyList()
        )
      }
      PermissionHelper.hasPartialMediaAccess(context) -> {
        val items = scanMediaStoreFallback(onProgress)
        RawStorageScanData(
          overview = overview,
          scanMode = ScanSourceMode.MEDIA_ONLY,
          scannedFolderLabel = "MediaStore",
          files = items,
          emptyDirectories = emptyList(),
          orphanRemnantDirectories = emptyList()
        )
      }
      else -> RawStorageScanData(
        overview = overview,
        scanMode = ScanSourceMode.NONE,
        scannedFolderLabel = "-",
        files = emptyList(),
        emptyDirectories = emptyList(),
        orphanRemnantDirectories = emptyList()
      )
    }
  }
  private data class FileSystemWalkResult(
    val files: List<AnalyzedFileItem>,
    val emptyDirs: List<AnalyzedFileItem>,
    val orphanDirs: List<AnalyzedFileItem>
  )
  private suspend fun scanFileSystemRoot(
    rootDir: File,
    installedPackages: Set<String>,
    onProgress: suspend (ScanProgress) -> Unit
  ): FileSystemWalkResult {
    val files = ArrayList<AnalyzedFileItem>(2048)
    val emptyDirs = ArrayList<AnalyzedFileItem>(128)
    val orphanDirs = ArrayList<AnalyzedFileItem>(32)
    val stack = ArrayDeque<File>()
    stack.addLast(rootDir)
    val rootPathPrefix = rootDir.absolutePath.trimEnd('/')
    while (stack.isNotEmpty()) {
      currentCoroutineContext().ensureActive()
      val current = stack.removeLast()
      val isSymlink = runCatching { Files.isSymbolicLink(current.toPath()) }.getOrDefault(false)
      if (isSymlink) continue
      if (current.isDirectory) {
        val relPath = current.absolutePath.removePrefix(rootPathPrefix)
        if (
          relPath.equals("/Android/data", ignoreCase = true) ||
          relPath.equals("/Android/obb", ignoreCase = true)
        ) {
          continue
        }
        if (relPath.isNotEmpty()) {
          val orphanPkg = classifyFileUseCase.detectOrphanPackageFolder(current.name, installedPackages)
          if (orphanPkg != null) {
            val dirBytes = calculateDirectoryBytesBounded(current, maxDepth = 4)
            orphanDirs.add(
              AnalyzedFileItem(
                id = "orphan:${current.absolutePath}",
                name = current.name,
                displayPath = relPath,
                sizeBytes = dirBytes,
                lastModifiedMillis = current.lastModified(),
                category = FileCategory.TEMP,
                absolutePath = current.absolutePath,
                isDirectory = true,
                ownerOrphanPackage = orphanPkg
              )
            )
          }
        }
        val children = runCatching { current.listFiles() }.getOrNull() ?: continue
        if (children.isEmpty() && relPath.isNotEmpty() && !isStandardSystemFolder(relPath)) {
          emptyDirs.add(
            AnalyzedFileItem(
              id = "emptydir:${current.absolutePath}",
              name = current.name,
              displayPath = relPath,
              sizeBytes = 0L,
              lastModifiedMillis = current.lastModified(),
              category = FileCategory.TEMP,
              absolutePath = current.absolutePath,
              isDirectory = true
            )
          )
        } else {
          for (child in children) {
            stack.addLast(child)
          }
        }
      } else if (current.isFile) {
        val length = current.length()
        val relPath = current.absolutePath.removePrefix(rootPathPrefix).ifEmpty { "/${current.name}" }
        val category = classifyFileUseCase.classify(current.name, relPath)
        files.add(
          AnalyzedFileItem(
            id = "file:${current.absolutePath}",
            name = current.name,
            displayPath = relPath,
            sizeBytes = length,
            lastModifiedMillis = current.lastModified(),
            category = category,
            absolutePath = current.absolutePath
          )
        )
        if (files.size % 120 == 0) {
          onProgress(
            ScanProgress(
              stage = BilingualText(en = "Indexing & classifying files...", ar = "جارٍ مسح الملفات وتصنيفها..."),
              scannedCount = files.size,
              currentItem = relPath
            )
          )
        }
      }
    }
    return FileSystemWalkResult(files = files, emptyDirs = emptyDirs, orphanDirs = orphanDirs)
  }
  private fun isStandardSystemFolder(relPath: String): Boolean {
    return relPath.lowercase() in setOf(
      "/dcim", "/pictures", "/download", "/downloads", "/movies",
      "/music", "/documents", "/podcasts", "/ringtones", "/alarms",
      "/notifications", "/audiobooks", "/android", "/android/media"
    )
  }
  private fun calculateDirectoryBytesBounded(dir: File, maxDepth: Int): Long {
    if (maxDepth < 0 || !dir.exists()) return 0L
    val children = dir.listFiles() ?: return 0L
    var sum = 0L
    for (child in children) {
      sum += if (child.isDirectory) {
        calculateDirectoryBytesBounded(child, maxDepth - 1)
      } else {
        child.length()
      }
    }
    return sum
  }
  private suspend fun scanSafTree(
    rootDoc: DocumentFile,
    rootLabel: String,
    onProgress: suspend (ScanProgress) -> Unit
  ): List<AnalyzedFileItem> {
    val results = mutableListOf<AnalyzedFileItem>()
    val stack = ArrayDeque<Pair<DocumentFile, String>>()
    stack.addLast(rootDoc to "/$rootLabel")
    while (stack.isNotEmpty()) {
      currentCoroutineContext().ensureActive()
      val (doc, currentPath) = stack.removeLast()
      if (doc.isDirectory) {
        val children = runCatching { doc.listFiles() }.getOrDefault(emptyArray())
        for (child in children) {
          val childName = child.name ?: "item"
          stack.addLast(child to "$currentPath/$childName")
        }
      } else if (doc.isFile) {
        val name = doc.name ?: "unnamed_file"
        val size = doc.length()
        val category = classifyFileUseCase.classify(name, currentPath)
        results.add(
          AnalyzedFileItem(
            id = "saf:${doc.uri}",
            name = name,
            displayPath = currentPath,
            sizeBytes = size,
            lastModifiedMillis = doc.lastModified(),
            category = category,
            contentUri = doc.uri,
            isSafDocument = true
          )
        )
        if (results.size % 40 == 0) {
          onProgress(
            ScanProgress(
              stage = BilingualText(
                en = "Scanning selected SAF folder...",
                ar = "جارٍ تحليل المجلد المختار عبر SAF..."
              ),
              scannedCount = results.size,
              currentItem = currentPath
            )
          )
        }
      }
    }
    return results
  }
  private suspend fun scanMediaStoreFallback(
    onProgress: suspend (ScanProgress) -> Unit
  ): List<AnalyzedFileItem> {
    val results = mutableListOf<AnalyzedFileItem>()
    val queries = listOf(
      Triple(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, FileCategory.IMAGES, BilingualText("Images", "الصور")),
      Triple(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, FileCategory.VIDEOS, BilingualText("Videos", "الفيديوهات")),
      Triple(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, FileCategory.AUDIO, BilingualText("Audio", "الصوتيات"))
    )
    val projection = arrayOf(
      MediaStore.MediaColumns._ID,
      MediaStore.MediaColumns.DISPLAY_NAME,
      MediaStore.MediaColumns.SIZE,
      MediaStore.MediaColumns.DATE_MODIFIED,
      MediaStore.MediaColumns.RELATIVE_PATH
    )
    for ((collectionUri, defaultCategory, label) in queries) {
      currentCoroutineContext().ensureActive()
      onProgress(
        ScanProgress(
          stage = BilingualText(
            en = "Scanning ${label.en}...",
            ar = "جارٍ فحص ${label.ar}..."
          ),
          scannedCount = results.size
        )
      )
      runCatching {
        context.contentResolver.query(
          collectionUri,
          projection,
          null,
          null,
          "${MediaStore.MediaColumns.SIZE} DESC"
        )?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
          val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
          val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
          val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
          val relCol = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
          while (cursor.moveToNext()) {
            currentCoroutineContext().ensureActive()
            val id = cursor.getLong(idCol)
            val name = cursor.getString(nameCol) ?: "media_$id"
            val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
            val modifiedSec = cursor.getLong(dateCol)
            val relPath = if (relCol >= 0) cursor.getString(relCol).orEmpty() else ""
            val itemUri = ContentUris.withAppendedId(collectionUri, id)
            results.add(
              AnalyzedFileItem(
                id = "media:$itemUri",
                name = name,
                displayPath = "/$relPath$name",
                sizeBytes = size,
                lastModifiedMillis = modifiedSec * 1000L,
                category = defaultCategory,
                contentUri = itemUri,
                isSafDocument = false
              )
            )
          }
        }
      }
    }
    return results
  }
  override suspend fun deleteItemsSafely(items: List<AnalyzedFileItem>): DeleteResult = withContext(Dispatchers.IO) {
    var deletedCount = 0
    var freedBytes = 0L
    var failedCount = 0
    for (item in items) {
      currentCoroutineContext().ensureActive()
      val deleted = runCatching {
        when {
          item.absolutePath != null -> {
            val target = File(item.absolutePath)
            when {
              !target.exists() -> false
              item.isDirectory && item.ownerOrphanPackage != null -> target.deleteRecursively()
              item.isDirectory -> {
                target.listFiles()?.isEmpty() == true && target.delete()
              }
              else -> target.delete()
            }
          }
          item.isSafDocument && item.contentUri != null -> {
            DocumentFile.fromSingleUri(context, item.contentUri)?.delete() == true
          }
          item.contentUri != null -> {
            context.contentResolver.delete(item.contentUri, null, null) > 0
          }
          else -> false
        }
      }.getOrDefault(false)
      if (deleted) {
        deletedCount++
        freedBytes += item.sizeBytes
      } else {
        failedCount++
      }
    }
    DeleteResult(
      deletedCount = deletedCount,
      freedBytes = freedBytes,
      failedCount = failedCount
    )
  }
}
