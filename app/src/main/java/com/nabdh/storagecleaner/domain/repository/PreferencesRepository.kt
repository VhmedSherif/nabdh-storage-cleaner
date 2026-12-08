package com.nabdh.storagecleaner.domain.repository
import com.nabdh.storagecleaner.domain.model.CleaningHistoryStats
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
interface PreferencesRepository {
  fun getSavedLanguage(): AppLanguage
  fun saveLanguage(language: AppLanguage)
  fun getProtectedPaths(): Set<String>
  fun toggleProtectedPath(pathKey: String): Set<String>
  fun removeProtectedPath(pathKey: String): Set<String>
  fun getCleaningHistory(): CleaningHistoryStats
  fun recordCleanedSession(freedBytes: Long, cleanedCount: Int): CleaningHistoryStats
  fun getLastBoostBadge(): BilingualText?
  fun saveLastBoostBadge(badge: BilingualText)
}
