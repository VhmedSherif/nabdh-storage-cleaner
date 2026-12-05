package com.nabdh.storagecleaner.data

import android.app.usage.StorageStatsManager
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.nabdh.storagecleaner.model.AnalyzedFileItem
import com.nabdh.storagecleaner.model.CategorySummary
import com.nabdh.storagecleaner.model.DeleteResult
import com.nabdh.storagecleaner.model.FileCategory
import com.nabdh.storagecleaner.model.ScanProgress
import com.nabdh.storagecleaner.model.ScanSourceMode
import com.nabdh.storagecleaner.model.StorageOverview
import com.nabdh.storagecleaner.model.StorageScanReport
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.util.FileFormatUtils
import com.nabdh.storagecleaner.util.HashUtils
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files

class StorageAnalyzerRepository(private val context: Context) {

    fun readStorageOverview(): StorageOverview {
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

    suspend fun analyzeStorage(
        safTreeUri: Uri?,
        largeFileMinBytes: Long = 10L * 1024L * 1024L,
        onProgress: suspend (ScanProgress) -> Unit
    ): StorageScanReport = withContext(Dispatchers.IO) {
        val overview = readStorageOverview()

        val (scanMode, folderLabel, collectedFiles) = when {
            PermissionHelper.hasFullStorageAccess(context) -> {
                val rootDir = Environment.getExternalStorageDirectory()
                val items = scanFileSystemRoot(rootDir, onProgress)
                Triple(ScanSourceMode.FULL_STORAGE, rootDir.absolutePath, items)
            }
            safTreeUri != null -> {
                val treeDoc = DocumentFile.fromTreeUri(context, safTreeUri)
                val label = treeDoc?.name ?: safTreeUri.lastPathSegment ?: "SAF"
                val items = if (treeDoc != null) scanSafTree(treeDoc, label, onProgress) else emptyList()
                Triple(ScanSourceMode.SAF_FOLDER, label, items)
            }
            PermissionHelper.hasPartialMediaAccess(context) -> {
                val items = scanMediaStoreFallback(onProgress)
                Triple(ScanSourceMode.MEDIA_ONLY, "MediaStore", items)
            }
            else -> {
                Triple(ScanSourceMode.NONE, "-", emptyList())
            }
        }

        currentCoroutineContext().ensureActive()
        onProgress(
            ScanProgress(
                stage = BilingualText(
                    en = "Matching SHA-256 hashes to find duplicate files...",
                    ar = "جارٍ مطابقة بصمات SHA-256 لاكتشاف الملفات المكررة..."
                ),
                scannedCount = collectedFiles.size
            )
        )

        val duplicateGroups = HashUtils.findDuplicateGroups(
            items = collectedFiles,
            minFileSizeBytes = 1024L,
            streamOpener = { item ->
                item.contentUri?.let { uri -> context.contentResolver.openInputStream(uri) }
            },
            onProgress = { count, fileName ->
                if (count % 15 == 0) {
                    onProgress(
                        ScanProgress(
                            stage = BilingualText(
                                en = "Computing SHA-256 digest for same-size candidates...",
                                ar = "فحص التجزئة (SHA-256) للملفات المتشابهة بالحجم..."
                            ),
                            scannedCount = count,
                            currentItem = fileName
                        )
                    )
                }
            }
        )

        val totalScannedBytes = collectedFiles.sumOf { it.sizeBytes }
        val groupedByCategory = collectedFiles.groupBy { it.category }
            .mapValues { (_, list) -> list.sortedByDescending { it.sizeBytes } }

        val categories = FileCategory.entries.map { category ->
            val list = groupedByCategory[category].orEmpty()
            val catBytes = list.sumOf { it.sizeBytes }
            val share = if (totalScannedBytes > 0L) {
                (catBytes.toDouble() / totalScannedBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            CategorySummary(
                category = category,
                fileCount = list.size,
                totalBytes = catBytes,
                shareOfScanned = share
            )
        }.sortedByDescending { it.totalBytes }

        val largeFiles = collectedFiles
            .filter { it.sizeBytes >= largeFileMinBytes }
            .sortedByDescending { it.sizeBytes }
            .take(250)

        StorageScanReport(
            overview = overview,
            scanMode = scanMode,
            scannedFolderLabel = folderLabel,
            totalScannedFiles = collectedFiles.size,
            totalScannedBytes = totalScannedBytes,
            categories = categories,
            allFilesByCategory = groupedByCategory,
            largeFiles = largeFiles,
            duplicateGroups = duplicateGroups
        )
    }

    private suspend fun scanFileSystemRoot(
        rootDir: File,
        onProgress: suspend (ScanProgress) -> Unit
    ): List<AnalyzedFileItem> {
        val results = ArrayList<AnalyzedFileItem>(2048)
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
                val children = runCatching { current.listFiles() }.getOrNull() ?: continue
                for (child in children) {
                    stack.addLast(child)
                }
            } else if (current.isFile) {
                val length = current.length()
                val relPath = current.absolutePath.removePrefix(rootPathPrefix).ifEmpty { "/${current.name}" }
                val category = FileFormatUtils.classifyFile(current.name, relPath)
                results.add(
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
                if (results.size % 120 == 0) {
                    onProgress(
                        ScanProgress(
                            stage = BilingualText(
                                en = "Indexing & classifying files...",
                                ar = "جارٍ مسح الملفات وتصنيفها..."
                            ),
                            scannedCount = results.size,
                            currentItem = relPath
                        )
                    )
                }
            }
        }
        return results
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
                val category = FileFormatUtils.classifyFile(name, currentPath)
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

    suspend fun deleteFilesSafely(items: List<AnalyzedFileItem>): DeleteResult = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var freedBytes = 0L
        var failedCount = 0

        for (item in items) {
            currentCoroutineContext().ensureActive()
            val deleted = runCatching {
                when {
                    item.absolutePath != null -> {
                        val file = File(item.absolutePath)
                        if (!file.exists()) false else file.delete()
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
