package com.nabdh.storagecleaner.data.repository
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.util.FileFormatUtils
import com.nabdh.storagecleaner.util.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream
class FilePreviewRepositoryImpl(
  private val context: Context,
  private val appInspectorRepository: AppInspectorRepository,
  private val classifyFileUseCase: ClassifyFileUseCase
) : FilePreviewRepository {
  private val thumbnailCache = object : LruCache<String, Bitmap>(16 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int {
      return (value.allocationByteCount / 1024).coerceAtLeast(1)
    }
  }
  override fun getCachedThumbnail(itemId: String): Bitmap? {
    return thumbnailCache.get(itemId)
  }
  override suspend fun loadThumbnail(item: AnalyzedFileItem, maxDimensionPx: Int): Bitmap? = withContext(Dispatchers.IO) {
    if (item.isDirectory) return@withContext null
    thumbnailCache.get(item.id)?.let { return@withContext it }
    val decoded: Bitmap? = when (item.category) {
      FileCategory.IMAGES -> decodeSampledImage(item, maxDimensionPx).first
      FileCategory.VIDEOS -> extractVideoFrameAndMeta(item, maxDimensionPx).first
      FileCategory.APKS -> item.absolutePath?.let { extractApkIconBitmap(it, maxDimensionPx) }
      FileCategory.DOCUMENTS -> {
        if (classifyFileUseCase.isPdfDocument(item.name)) {
          renderPdfFirstPage(item, maxDimensionPx).first
        } else {
          null
        }
      }
      else -> null
    }
    if (decoded != null) {
      thumbnailCache.put(item.id, decoded)
    }
    decoded
  }
  override suspend fun buildRichPreview(item: AnalyzedFileItem): FilePreviewData = withContext(Dispatchers.IO) {
    val mime = resolveMimeType(item)
    if (item.isDirectory) {
      val childNames = runCatching {
        item.absolutePath?.let { path ->
          File(path).listFiles()?.take(25)?.map { f ->
            if (f.isDirectory) "📁 ${f.name}/" else "📄 ${f.name}"
          }
        }.orEmpty()
      }.getOrDefault(emptyList())
      return@withContext FilePreviewData(
        item = item,
        kind = PreviewKind.DIRECTORY_INFO,
        mimeType = "inode/directory",
        directoryChildrenPreview = childNames
      )
    }
    when {
      item.category == FileCategory.IMAGES -> {
        val (bmp, res) = decodeSampledImage(item, maxDimensionPx = 960)
        FilePreviewData(
          item = item,
          kind = PreviewKind.IMAGE,
          mimeType = mime,
          previewBitmap = bmp,
          resolution = res
        )
      }
      item.category == FileCategory.VIDEOS -> {
        val (poster, duration, res) = extractVideoFrameAndMeta(item, maxDimensionPx = 720)
        FilePreviewData(
          item = item,
          kind = PreviewKind.VIDEO,
          mimeType = mime,
          previewBitmap = poster,
          durationFormatted = duration,
          resolution = res
        )
      }
      item.category == FileCategory.AUDIO -> {
        val (duration, metaLine) = extractAudioMeta(item)
        FilePreviewData(
          item = item,
          kind = PreviewKind.AUDIO,
          mimeType = mime,
          durationFormatted = duration,
          audioMetadataLine = metaLine
        )
      }
      classifyFileUseCase.isPdfDocument(item.name) -> {
        val (pageBmp, pagesCount) = renderPdfFirstPage(item, maxDimensionPx = 960)
        FilePreviewData(
          item = item,
          kind = PreviewKind.PDF_DOCUMENT,
          mimeType = "application/pdf",
          previewBitmap = pageBmp,
          pdfPageCount = pagesCount
        )
      }
      item.category == FileCategory.APKS -> {
        val installedMap = appInspectorRepository.getInstalledPackageVersions()
        val apkMeta = item.apkMetadata ?: item.absolutePath?.let {
          appInspectorRepository.inspectApkFile(it, installedMap)
        }
        val iconBmp = item.absolutePath?.let { extractApkIconBitmap(it, 192) }
        FilePreviewData(
          item = item,
          kind = PreviewKind.APK_ARCHIVE,
          mimeType = "application/vnd.android.package-archive",
          previewBitmap = iconBmp,
          apkMetadata = apkMeta
        )
      }
      classifyFileUseCase.isTextPreviewable(item.name) -> {
        val snippet = readBoundedUtf8Snippet(item, maxBytes = 8192, maxChars = 3200)
        FilePreviewData(
          item = item,
          kind = if (snippet != null) PreviewKind.TEXT_SNIPPET else PreviewKind.GENERIC_BINARY,
          mimeType = mime,
          textSnippet = snippet
        )
      }
      classifyFileUseCase.isZipArchive(item.name) -> {
        val (entries, totalCount) = inspectZipEntries(item, maxListed = 25)
        FilePreviewData(
          item = item,
          kind = PreviewKind.ARCHIVE_ZIP,
          mimeType = mime,
          archiveEntries = entries,
          archiveTotalEntries = totalCount
        )
      }
      else -> {
        val maybeText = if (item.sizeBytes in 1L..(512L * 1024L)) {
          readBoundedUtf8Snippet(item, maxBytes = 4096, maxChars = 2000)
        } else {
          null
        }
        FilePreviewData(
          item = item,
          kind = if (maybeText != null) PreviewKind.TEXT_SNIPPET else PreviewKind.GENERIC_BINARY,
          mimeType = mime,
          textSnippet = maybeText
        )
      }
    }
  }
  override suspend fun computeItemSha256(item: AnalyzedFileItem): String? = withContext(Dispatchers.IO) {
    if (item.isDirectory) return@withContext null
    if (item.absolutePath != null) {
      HashUtils.sha256File(File(item.absolutePath))
    } else {
      HashUtils.sha256Stream { openStream(item) }
    }
  }
  override fun buildExternalViewIntent(item: AnalyzedFileItem): Intent? {
    if (item.isDirectory) return null
    val uri = runCatching {
      when {
        item.contentUri != null -> item.contentUri
        item.absolutePath != null -> {
          FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            File(item.absolutePath)
          )
        }
        else -> null
      }
    }.getOrNull() ?: return null
    val mime = resolveMimeType(item)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, mime)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }
  private fun openStream(item: AnalyzedFileItem): InputStream? {
    return runCatching {
      when {
        item.absolutePath != null -> File(item.absolutePath).inputStream()
        item.contentUri != null -> context.contentResolver.openInputStream(item.contentUri)
        else -> null
      }
    }.getOrNull()
  }
  private fun resolveMimeType(item: AnalyzedFileItem): String {
    item.contentUri?.let { uri ->
      context.contentResolver.getType(uri)?.let { return it }
    }
    val ext = item.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (ext.isNotEmpty()) {
      MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
    }
    return when (item.category) {
      FileCategory.IMAGES -> "image/*"
      FileCategory.VIDEOS -> "video/*"
      FileCategory.AUDIO -> "audio/*"
      FileCategory.DOCUMENTS -> "text/plain"
      FileCategory.APKS -> "application/vnd.android.package-archive"
      else -> "*/*"
    }
  }
  private fun decodeSampledImage(item: AnalyzedFileItem, maxDimensionPx: Int): Pair<Bitmap?, String?> {
    return runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      openStream(item)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
      val w = boundsOpts.outWidth
      val h = boundsOpts.outHeight
      if (w <= 0 || h <= 0) return null to null
      var sampleSize = 1
      while ((w / sampleSize) > maxDimensionPx * 2 || (h / sampleSize) > maxDimensionPx * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val bitmap = openStream(item)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
      bitmap to "$w × $h px"
    }.getOrDefault(null to null)
  }
  private fun extractVideoFrameAndMeta(item: AnalyzedFileItem, maxDimensionPx: Int): Triple<Bitmap?, String?, String?> {
    val retriever = MediaMetadataRetriever()
    return try {
      val configured = runCatching {
        when {
          item.absolutePath != null -> {
            retriever.setDataSource(item.absolutePath)
            true
          }
          item.contentUri != null -> {
            retriever.setDataSource(context, item.contentUri)
            true
          }
          else -> false
        }
      }.getOrDefault(false)
      if (!configured) return Triple(null, null, null)
      val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
      val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
      val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
      val res = if (w != null && h != null && w > 0 && h > 0) "$w × $h px" else null
      val durStr = durMs?.let { FileFormatUtils.formatDuration(it) }
      val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        retriever.getScaledFrameAtTime(
          1_000_000L,
          MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
          maxDimensionPx,
          maxDimensionPx
        )
      } else {
        retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      }
      Triple(rawFrame, durStr, res)
    } catch (_: Throwable) {
      Triple(null, null, null)
    } finally {
      runCatching { retriever.release() }
    }
  }
  private fun extractAudioMeta(item: AnalyzedFileItem): Pair<String?, String?> {
    val retriever = MediaMetadataRetriever()
    return try {
      when {
        item.absolutePath != null -> retriever.setDataSource(item.absolutePath)
        item.contentUri != null -> retriever.setDataSource(context, item.contentUri)
        else -> return null to null
      }
      val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
      val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
      val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
      val metaLine = listOfNotNull(title, artist).joinToString(" • ").ifBlank { null }
      durMs?.let { FileFormatUtils.formatDuration(it) } to metaLine
    } catch (_: Throwable) {
      null to null
    } finally {
      runCatching { retriever.release() }
    }
  }
  private fun renderPdfFirstPage(item: AnalyzedFileItem, maxDimensionPx: Int): Pair<Bitmap?, Int?> {
    return runCatching {
      val pfd: ParcelFileDescriptor? = when {
        item.absolutePath != null ->
          ParcelFileDescriptor.open(File(item.absolutePath), ParcelFileDescriptor.MODE_READ_ONLY)
        item.contentUri != null ->
          context.contentResolver.openFileDescriptor(item.contentUri, "r")
        else -> null
      }
      pfd?.use { fd ->
        PdfRenderer(fd).use { renderer ->
          val totalPages = renderer.pageCount
          if (totalPages <= 0) return null to 0
          renderer.openPage(0).use { page ->
            val scale = (maxDimensionPx.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1))
              .coerceIn(0.5f, 2.5f)
            val bmpW = (page.width * scale).toInt().coerceAtLeast(1)
            val bmpH = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap to totalPages
          }
        }
      } ?: (null to null)
    }.getOrDefault(null to null)
  }
  private fun extractApkIconBitmap(filePath: String, maxPx: Int): Bitmap? {
    return runCatching {
      val pm = context.packageManager
      val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageArchiveInfo(filePath, PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(filePath, 0)
      } ?: return null
      val appInfo = pkgInfo.applicationInfo ?: return null
      appInfo.sourceDir = filePath
      appInfo.publicSourceDir = filePath
      val drawable = pm.getApplicationIcon(appInfo)
      drawableToBitmap(drawable, maxPx)
    }.getOrNull()
  }
  private fun drawableToBitmap(drawable: Drawable, maxPx: Int): Bitmap? {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      return drawable.bitmap
    }
    val w = drawable.intrinsicWidth.coerceIn(1, maxPx)
    val h = drawable.intrinsicHeight.coerceIn(1, maxPx)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
  }
  private fun readBoundedUtf8Snippet(
    item: AnalyzedFileItem,
    maxBytes: Int,
    maxChars: Int
  ): String? {
    return runCatching {
      openStream(item)?.use { input ->
        val buffer = ByteArray(maxBytes)
        var totalRead = 0
        while (totalRead < maxBytes) {
          val r = input.read(buffer, totalRead, maxBytes - totalRead)
          if (r <= 0) break
          totalRead += r
        }
        if (totalRead <= 0) return ""
        for (i in 0 until totalRead) {
          if (buffer[i] == 0.toByte()) return null
        }
        val text = String(buffer, 0, totalRead, StandardCharsets.UTF_8)
        if (text.length > maxChars) "${text.take(maxChars)}\n…" else text
      }
    }.getOrNull()
  }
  private fun inspectZipEntries(item: AnalyzedFileItem, maxListed: Int): Pair<List<String>, Int?> {
    return runCatching {
      openStream(item)?.use { raw ->
        ZipInputStream(raw).use { zis ->
          val listed = mutableListOf<String>()
          var count = 0
          var entry = zis.nextEntry
          while (entry != null && count < 5000) {
            count++
            if (listed.size < maxListed) {
              val icon = if (entry.isDirectory) "📁" else "📄"
              listed.add("$icon ${entry.name}")
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
          listed to count
        }
      } ?: (emptyList<String>() to null)
    }.getOrDefault(emptyList<String>() to null)
  }
}
