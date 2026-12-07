package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.ui.i18n.BilingualText
class PrepareSafeDeleteUseCase {
  fun isItemProtected(item: AnalyzedFileItem, protectedKeys: Set<String>): Boolean {
    if (item.id in protectedKeys || item.displayPath in protectedKeys) return true
    return protectedKeys.any { rule ->
      rule.startsWith("/") && rule.length > 1 && item.displayPath.startsWith("$rule/")
    }
  }
  fun prepareSelectedFilesDeletion(
    candidateItems: List<AnalyzedFileItem>,
    duplicateGroups: List<DuplicateGroup>,
    protectedKeys: Set<String>
  ): PendingDeleteSummary? {
    if (candidateItems.isEmpty()) return null
    val allowedItems = candidateItems.filterNot { isItemProtected(it, protectedKeys) }
    val skippedProtected = candidateItems.size - allowedItems.size
    if (allowedItems.isEmpty()) {
      return PendingDeleteSummary(
        actionType = DeleteActionType.SELECTED_FILES,
        title = BilingualText(en = "Protected Items Excluded", ar = "تم استبعاد العناصر المحمية"),
        itemsToDelete = emptyList(),
        skippedProtectedCount = skippedProtected
      )
    }
    val allowedIds = allowedItems.map { it.id }.toSet()
    val groupsFullyDeleted = duplicateGroups.count { group ->
      group.files.size > 1 && group.files.all { it.id in allowedIds }
    }
    val warning = when {
      groupsFullyDeleted > 0 -> BilingualText(
        en = "Warning: You selected ALL copies in $groupsFullyDeleted duplicate group(s); no backup copy will remain!",
        ar = "تنبيه مهم: لقد حددت جميع النسخ في $groupsFullyDeleted مجموعة مكررة؛ سيؤدي ذلك لحذف الملف بالكامل دون إبقاء نسخة أصلية!"
      )
      skippedProtected > 0 -> BilingualText(
        en = "Shield Active: $skippedProtected protected item(s) were automatically excluded from deletion.",
        ar = "درع الحماية مفعل: تم استثناء $skippedProtected عنصر محمي تلقائياً من قائمة الحذف."
      )
      else -> null
    }
    return PendingDeleteSummary(
      actionType = DeleteActionType.SELECTED_FILES,
      title = BilingualText(en = "Review & Confirm Safe Deletion", ar = "مراجعة وتأكيد الحذف الآمن"),
      itemsToDelete = allowedItems,
      skippedProtectedCount = skippedProtected,
      warningMessage = warning
    )
  }
  fun prepareDirectCacheDeletion(
    tempItems: List<AnalyzedFileItem>,
    ownCacheBytes: Long,
    protectedKeys: Set<String>
  ): PendingDeleteSummary? {
    val allowedTemp = tempItems.filterNot { isItemProtected(it, protectedKeys) }
    val skipped = tempItems.size - allowedTemp.size
    if (allowedTemp.isEmpty() && ownCacheBytes <= 0L) return null
    return PendingDeleteSummary(
      actionType = DeleteActionType.DIRECT_CACHE_AND_TEMP,
      title = BilingualText(
        en = "Confirm Direct Cache & Temp Cleanup",
        ar = "تأكيد تنظيف الكاش المباشر والملفات المؤقتة"
      ),
      itemsToDelete = allowedTemp,
      skippedProtectedCount = skipped,
      extraCacheBytes = ownCacheBytes
    )
  }
}
