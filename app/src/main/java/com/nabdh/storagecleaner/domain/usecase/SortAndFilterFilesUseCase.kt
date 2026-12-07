package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.*
import java.util.Locale
class SortAndFilterFilesUseCase {
  fun execute(
    items: List<AnalyzedFileItem>,
    searchQuery: String,
    sortOption: FileSortOption
  ): List<AnalyzedFileItem> {
    val trimmed = searchQuery.trim().lowercase(Locale.ROOT)
    val filtered = if (trimmed.isEmpty()) {
      items
    } else {
      items.filter { item ->
        item.name.lowercase(Locale.ROOT).contains(trimmed) ||
          item.displayPath.lowercase(Locale.ROOT).contains(trimmed)
      }
    }
    return when (sortOption) {
      FileSortOption.LARGEST -> filtered.sortedByDescending { it.sizeBytes }
      FileSortOption.NEWEST -> filtered.sortedByDescending { it.lastModifiedMillis }
      FileSortOption.OLDEST -> filtered.sortedBy {
        if (it.lastModifiedMillis > 0L) it.lastModifiedMillis else Long.MAX_VALUE
      }
      FileSortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
    }
  }
}
