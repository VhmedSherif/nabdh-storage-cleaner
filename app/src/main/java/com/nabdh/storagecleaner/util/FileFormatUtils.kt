package com.nabdh.storagecleaner.util
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow
object FileFormatUtils {
  private val defaultClassifier = ClassifyFileUseCase()
  fun classifyFile(fileName: String, relativePath: String = ""): FileCategory {
    return defaultClassifier.classify(fileName, relativePath)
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
  fun formatDuration(durationMillis: Long): String {
    val totalSeconds = (durationMillis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
  }
  fun formatDate(timestampMillis: Long, language: AppLanguage = AppLanguage.EN): String {
    if (timestampMillis <= 0L) {
      return if (language == AppLanguage.AR) "غير معروف" else "Unknown"
    }
    val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.US
    val formatter = SimpleDateFormat("yyyy/MM/dd - HH:mm", locale)
    return formatter.format(Date(timestampMillis))
  }
}
