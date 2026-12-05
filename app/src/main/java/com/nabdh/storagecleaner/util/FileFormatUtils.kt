package com.nabdh.storagecleaner.util

import com.nabdh.storagecleaner.model.FileCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

/**
 * أدوات تصنيف الملفات وتنسيق الأحجام والتواريخ باللغة العربية.
 */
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

    /**
     * تصنيف الملف إلى إحدى الفئات السبع بناءً على الاسم والامتداد.
     */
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

    /**
     * تنسيق حجم الملفات بصيغة عربية مقروءة (بايت، ك.ب، م.ب، ج.ب، ت.ب).
     */
    fun formatSizeAr(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        if (safeBytes < 1024L) return "$safeBytes بايت"
        val units = arrayOf("بايت", "ك.ب", "م.ب", "ج.ب", "ت.ب")
        val exp = (ln(safeBytes.toDouble()) / ln(1024.0)).toInt().coerceIn(1, units.lastIndex)
        val value = safeBytes / 1024.0.pow(exp.toDouble())
        val formatted = if (exp >= 3) {
            String.format(Locale.US, "%.2f", value)
        } else {
            String.format(Locale.US, "%.1f", value)
        }
        return "$formatted ${units[exp]}"
    }

    /**
     * تنسيق طابع الوقت بالميللي ثانية إلى تاريخ مقروء.
     */
    fun formatDateAr(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "غير معروف"
        val formatter = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale("ar"))
        return formatter.format(Date(timestampMillis))
    }
}
