package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.util.HashUtils
import java.io.InputStream
class FindDuplicatesUseCase {
  suspend fun execute(
    items: List<AnalyzedFileItem>,
    minFileSizeBytes: Long = 1024L,
    streamOpener: (AnalyzedFileItem) -> InputStream?,
    onProgress: (suspend (Int, String) -> Unit)? = null
  ): List<DuplicateGroup> {
    return HashUtils.findDuplicateGroups(
      items = items.filterNot { it.isDirectory },
      minFileSizeBytes = minFileSizeBytes,
      streamOpener = streamOpener,
      onProgress = onProgress
    )
  }
  fun selectExtraCopiesSafely(groups: List<DuplicateGroup>, protectedKeys: Set<String>): Set<String> {
    val selected = LinkedHashSet<String>()
    for (group in groups) {
      if (group.files.size < 2) continue
      val anchor = group.files.firstOrNull { isProtected(it, protectedKeys) } ?: group.files.first()
      for (candidate in group.files) {
        if (candidate.id != anchor.id && !isProtected(candidate, protectedKeys)) {
          selected.add(candidate.id)
        }
      }
    }
    return selected
  }
  private fun isProtected(item: AnalyzedFileItem, protectedKeys: Set<String>): Boolean {
    return item.id in protectedKeys || item.displayPath in protectedKeys
  }
}
