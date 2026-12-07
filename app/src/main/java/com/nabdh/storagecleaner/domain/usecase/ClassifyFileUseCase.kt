package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.*
import java.util.Locale
class ClassifyFileUseCase {
  fun classify(fileName: String, relativePath: String = ""): FileCategory {
    val lowerName = fileName.lowercase(Locale.ROOT)
    val lowerPath = relativePath.lowercase(Locale.ROOT)
    if (
      lowerName.startsWith(".thumbdata") ||
      lowerName == "thumbs.db" ||
      lowerName == ".ds_store" ||
      lowerName.endsWith("~") ||
      lowerPath.contains("/.thumbnails/") ||
      lowerPath.contains("/cache/") ||
      lowerPath.contains("/temp/")
    ) {
      return FileCategory.TEMP
    }
    val ext = lowerName.substringAfterLast('.', missingDelimiterValue = "")
    return when {
      ext.isEmpty() -> FileCategory.OTHER
      ext in TEMP_EXTENSIONS -> FileCategory.TEMP
      ext in IMAGE_EXTENSIONS -> FileCategory.IMAGES
      ext in VIDEO_EXTENSIONS -> FileCategory.VIDEOS
      ext in AUDIO_EXTENSIONS -> FileCategory.AUDIO
      ext in DOCUMENT_EXTENSIONS -> FileCategory.DOCUMENTS
      ext in APK_EXTENSIONS -> FileCategory.APKS
      else -> FileCategory.OTHER
    }
  }
  fun isScreenshot(fileName: String, displayPath: String): Boolean {
    val lowerName = fileName.lowercase(Locale.ROOT)
    val lowerPath = displayPath.lowercase(Locale.ROOT)
    return lowerPath.contains("/screenshots/") ||
      lowerName.startsWith("screenshot_") ||
      lowerName.startsWith("screen_shot_")
  }
  fun isOldDownload(displayPath: String, lastModifiedMillis: Long, nowMillis: Long, minAgeDays: Int = 30): Boolean {
    if (lastModifiedMillis <= 0L) return false
    val lowerPath = displayPath.lowercase(Locale.ROOT)
    val inDownloads = lowerPath.startsWith("/download/") || lowerPath.startsWith("/downloads/")
    if (!inDownloads) return false
    val ageMillis = nowMillis - lastModifiedMillis
    return ageMillis >= minAgeDays * DAY_MILLIS
  }
  fun isMessengerMedia(displayPath: String): Boolean {
    val lowerPath = displayPath.lowercase(Locale.ROOT)
    return MESSENGER_PATH_TOKENS.any { lowerPath.contains(it) }
  }
  fun isMessengerSentCopy(displayPath: String): Boolean {
    val lowerPath = displayPath.lowercase(Locale.ROOT)
    return isMessengerMedia(lowerPath) && (lowerPath.contains("/sent/") || lowerPath.contains("/private/"))
  }
  fun isTextPreviewable(fileName: String): Boolean {
    val ext = fileName.lowercase(Locale.ROOT).substringAfterLast('.', "")
    return ext in TEXT_PREVIEW_EXTENSIONS
  }
  fun isZipArchive(fileName: String): Boolean {
    val ext = fileName.lowercase(Locale.ROOT).substringAfterLast('.', "")
    return ext in ZIP_ARCHIVE_EXTENSIONS
  }
  fun isPdfDocument(fileName: String): Boolean {
    return fileName.lowercase(Locale.ROOT).endsWith(".pdf")
  }
  fun detectOrphanPackageFolder(folderName: String, installedPackages: Set<String>): String? {
    if (installedPackages.isEmpty()) return null
    val candidate = folderName.trim()
    if (!PACKAGE_FOLDER_REGEX.matches(candidate)) return null
    val lower = candidate.lowercase(Locale.ROOT)
    if (SYSTEM_PROTECTED_PREFIXES.any { lower.startsWith(it) }) return null
    return if (candidate !in installedPackages && lower !in installedPackages) candidate else null
  }
  companion object {
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    private val PACKAGE_FOLDER_REGEX = Regex("^(com|org|net|io|me|app|dev|tv)\\.[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
    private val SYSTEM_PROTECTED_PREFIXES = listOf(
      "com.android.",
      "com.google.android.gms",
      "com.google.android.gsf",
      "com.nabdh.storagecleaner"
    )
    private val MESSENGER_PATH_TOKENS = listOf(
      "/whatsapp/",
      "/com.whatsapp/",
      "/com.whatsapp.w4b/",
      "/telegram/",
      "/org.telegram.messenger/",
      "/instagram/",
      "/tiktok/"
    )
    val IMAGE_EXTENSIONS = setOf(
      "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg", "raw", "dng", "ico"
    )
    val VIDEO_EXTENSIONS = setOf(
      "mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv", "m4v", "ts"
    )
    val AUDIO_EXTENSIONS = setOf(
      "mp3", "wav", "m4a", "aac", "ogg", "flac", "opus", "amr", "wma"
    )
    val DOCUMENT_EXTENSIONS = setOf(
      "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
      "txt", "csv", "md", "rtf", "odt", "ods", "odp", "epub", "json", "xml"
    )
    val APK_EXTENSIONS = setOf(
      "apk", "apks", "xapk", "aab"
    )
    val TEMP_EXTENSIONS = setOf(
      "tmp", "temp", "log", "bak", "old", "cache", "exo", "part", "crdownload", "thumbnails"
    )
    val TEXT_PREVIEW_EXTENSIONS = setOf(
      "txt", "log", "md", "csv", "json", "xml", "ini", "cfg", "conf",
      "properties", "yaml", "yml", "html", "css", "js", "kt", "java", "py", "sh"
    )
    val ZIP_ARCHIVE_EXTENSIONS = setOf(
      "zip", "jar"
    )
  }
}
