package com.nabdh.storagecleaner.domain.repository
import android.content.Intent
import android.graphics.Bitmap
import com.nabdh.storagecleaner.domain.model.*
interface FilePreviewRepository {
  fun getCachedThumbnail(itemId: String): Bitmap?
  suspend fun loadThumbnail(item: AnalyzedFileItem, maxDimensionPx: Int = 144): Bitmap?
  suspend fun buildRichPreview(item: AnalyzedFileItem): FilePreviewData
  suspend fun computeItemSha256(item: AnalyzedFileItem): String?
  fun buildExternalViewIntent(item: AnalyzedFileItem): Intent?
}
