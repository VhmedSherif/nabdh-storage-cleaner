package com.nabdh.storagecleaner.data.repository
import android.content.Context
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
class PreferencesRepositoryImpl(context: Context) : PreferencesRepository {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  override fun getSavedLanguage(): AppLanguage {
    return AppLanguage.fromCodeOrSystem(prefs.getString(KEY_LANGUAGE, null))
  }
  override fun saveLanguage(language: AppLanguage) {
    prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
  }
  override fun getProtectedPaths(): Set<String> {
    return prefs.getStringSet(KEY_PROTECTED_PATHS, emptySet())?.toSet() ?: emptySet()
  }
  override fun toggleProtectedPath(pathKey: String): Set<String> {
    val updated = getProtectedPaths().toMutableSet()
    if (!updated.add(pathKey)) {
      updated.remove(pathKey)
    }
    prefs.edit().putStringSet(KEY_PROTECTED_PATHS, updated).apply()
    return updated
  }
  override fun removeProtectedPath(pathKey: String): Set<String> {
    val updated = getProtectedPaths().toMutableSet()
    updated.remove(pathKey)
    prefs.edit().putStringSet(KEY_PROTECTED_PATHS, updated).apply()
    return updated
  }
  override fun getCleaningHistory(): CleaningHistoryStats {
    return CleaningHistoryStats(
      lifetimeFreedBytes = prefs.getLong(KEY_LIFETIME_FREED_BYTES, 0L),
      lifetimeCleanedItems = prefs.getInt(KEY_LIFETIME_CLEANED_ITEMS, 0),
      totalSessionsCount = prefs.getInt(KEY_CLEANING_SESSIONS, 0)
    )
  }
  override fun recordCleanedSession(freedBytes: Long, cleanedCount: Int): CleaningHistoryStats {
    if (cleanedCount <= 0 && freedBytes <= 0L) return getCleaningHistory()
    val current = getCleaningHistory()
    val next = CleaningHistoryStats(
      lifetimeFreedBytes = current.lifetimeFreedBytes + freedBytes.coerceAtLeast(0L),
      lifetimeCleanedItems = current.lifetimeCleanedItems + cleanedCount.coerceAtLeast(0),
      totalSessionsCount = current.totalSessionsCount + 1
    )
    prefs.edit()
      .putLong(KEY_LIFETIME_FREED_BYTES, next.lifetimeFreedBytes)
      .putInt(KEY_LIFETIME_CLEANED_ITEMS, next.lifetimeCleanedItems)
      .putInt(KEY_CLEANING_SESSIONS, next.totalSessionsCount)
      .apply()
    return next
  }
  override fun getLastBoostBadge(): BilingualText? {
    val enText = prefs.getString(KEY_LAST_BOOST_EN, null)?.takeIf { it.isNotBlank() } ?: return null
    val arText = prefs.getString(KEY_LAST_BOOST_AR, null)?.takeIf { it.isNotBlank() } ?: return null
    return BilingualText(en = enText, ar = arText)
  }
  override fun saveLastBoostBadge(badge: BilingualText) {
    prefs.edit()
      .putString(KEY_LAST_BOOST_EN, badge.get(AppLanguage.EN))
      .putString(KEY_LAST_BOOST_AR, badge.get(AppLanguage.AR))
      .apply()
  }
  companion object {
    private const val PREFS_NAME = "nabdh_cleaner_prefs"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_PROTECTED_PATHS = "protected_paths_v2"
    private const val KEY_LIFETIME_FREED_BYTES = "lifetime_freed_bytes"
    private const val KEY_LIFETIME_CLEANED_ITEMS = "lifetime_cleaned_items"
    private const val KEY_CLEANING_SESSIONS = "cleaning_sessions_count"
    private const val KEY_LAST_BOOST_EN = "last_boost_badge_en"
    private const val KEY_LAST_BOOST_AR = "last_boost_badge_ar"
  }
}
