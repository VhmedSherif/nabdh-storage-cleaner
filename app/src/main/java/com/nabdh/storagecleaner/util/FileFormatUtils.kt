package com.nabdh.storagecleaner.util

import com.nabdh.storagecleaner.model.FileCategory
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FileFormatUtils {

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg", "raw", "dng", "ico"
    )

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv", "m4v", "ts"
    )

    private val audioExtensions = setOf(
        "mp3", "wav", "m4a", "aac", "ogg", "flac", "opus", "amr", "wma"
    )

    private val documentExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "txt", "csv", "md", "rtf", "odt", "ods", "odp", "epub", "json", "xml"
    )

    private val apkExtensions = setOf(
        "apk", "apks", "xapk", "aab"
    )

    private val tempExtensions = setOf(
        "tmp", "temp", "log", "bak", "old", "cache", "exo", "part", "crdownload", "thumbnails"
    )

    fun classifyFile(fileName: String, relativePath: String = ""): FileCategory {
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
            ext in tempExtensions -> FileCategory.TEMP
            ext in imageExtensions -> FileCategory.IMAGES
            ext in videoExtensions -> FileCategory.VIDEOS
            ext in audioExtensions -> FileCategory.AUDIO
            ext in documentExtensions -> FileCategory.DOCUMENTS
            ext in apkExtensions -> FileCategory.APKS
            else -> FileCategory.OTHER
        }
    }

    fun formatSize(bytes: Long, language: AppLanguage = AppLanguage.EN): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        val units = if (language == AppLanguage.AR) {
            arrayOf("بايت", "ك.ب", "م.ب", "ج.ب", "ت.ب")
        } else {
            arrayOf("B", "KB", "MB", "GB", "TB")
        }
        if (safeBytes < 1024L) return "$safeBytes ${units[0]}"
        val exp = (ln(safeBytes.toDouble()) / ln(1024.0)).toInt().coerceIn(1, units.lastIndex)
        val value = safeBytes / 1024.0.pow(exp.toDouble())
        val formatted = if (exp >= 3) {
            String.format(Locale.US, "%.2f", value)
        } else {
            String.format(Locale.US, "%.1f", value)
        }
        return "$formatted ${units[exp]}"
    }

    fun formatSizeAr(bytes: Long): String = formatSize(bytes, AppLanguage.AR)

    fun formatDate(timestampMillis: Long, language: AppLanguage = AppLanguage.EN): String {
        if (timestampMillis <= 0L) {
            return if (language == AppLanguage.AR) "غير معروف" else "Unknown"
        }
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.US
        val formatter = SimpleDateFormat("yyyy/MM/dd - HH:mm", locale)
        return formatter.format(Date(timestampMillis))
    }
}
