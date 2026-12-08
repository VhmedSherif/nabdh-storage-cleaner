package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.BoostReport
import com.nabdh.storagecleaner.domain.repository.DeviceBoosterRepository
import com.nabdh.storagecleaner.domain.repository.PreferencesRepository
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.util.FileFormatUtils
class BoostDeviceUseCase(
  private val deviceBoosterRepository: DeviceBoosterRepository,
  private val preferencesRepository: PreferencesRepository
) {
  suspend fun execute(): BoostReport {
    val protectedPaths = preferencesRepository.getProtectedPaths()
    val report = deviceBoosterRepository.performQuickBoost(protectedPaths)
    if (report.cacheAndTempFreedBytes > 0L || report.cleanedTempCount > 0) {
      preferencesRepository.recordCleanedSession(
        freedBytes = report.cacheAndTempFreedBytes,
        cleanedCount = report.cleanedTempCount.coerceAtLeast(1)
      )
    }
    val badge = formatBoostBadge(report)
    preferencesRepository.saveLastBoostBadge(badge)
    return report
  }
  fun formatBoostBadge(report: BoostReport): BilingualText {
    val totalReclaimed = report.ramFreedBytes + report.cacheAndTempFreedBytes
    return if (totalReclaimed > 0L || report.stoppedBackgroundPackagesCount > 0) {
      val ramEn = FileFormatUtils.formatSize(report.ramFreedBytes, AppLanguage.EN)
      val ramAr = FileFormatUtils.formatSize(report.ramFreedBytes, AppLanguage.AR)
      val cachePartEn = if (report.cacheAndTempFreedBytes > 0L) {
        " + ${FileFormatUtils.formatSize(report.cacheAndTempFreedBytes, AppLanguage.EN)} cache"
      } else {
        ""
      }
      val cachePartAr = if (report.cacheAndTempFreedBytes > 0L) {
        " + ${FileFormatUtils.formatSize(report.cacheAndTempFreedBytes, AppLanguage.AR)} كاش"
      } else {
        ""
      }
      val en = if (report.ramFreedBytes > 0L) {
        "✓ Freed $ramEn RAM$cachePartEn (${report.stoppedBackgroundPackagesCount} bg apps)"
      } else {
        "✓ Optimized ${report.stoppedBackgroundPackagesCount} bg apps$cachePartEn"
      }
      val ar = if (report.ramFreedBytes > 0L) {
        "✓ تحرير $ramAr رام$cachePartAr (${report.stoppedBackgroundPackagesCount} بالخلفية)"
      } else {
        "✓ تحسين ${report.stoppedBackgroundPackagesCount} تطبيق بالخلفية$cachePartAr"
      }
      BilingualText(en = en, ar = ar)
    } else {
      BilingualText(
        en = "✓ Device is already running at peak speed!",
        ar = "✓ الهاتف يعمل بأفضل سرعة وأداء بالفعل!"
      )
    }
  }
}
