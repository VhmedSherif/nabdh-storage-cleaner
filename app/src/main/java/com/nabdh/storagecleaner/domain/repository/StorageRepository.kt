package com.nabdh.storagecleaner.domain.repository
import android.net.Uri
import com.nabdh.storagecleaner.domain.model.*
import java.io.InputStream
interface StorageRepository {
  fun readPermissionsStatus(safTreeUri: Uri?): AppPermissionsStatus
  fun readStorageOverview(): StorageOverview
  fun persistSafUriPermission(uri: Uri): String
  fun openItemStream(item: AnalyzedFileItem): InputStream?
  suspend fun scanRawStorage(
    safTreeUri: Uri?,
    installedPackages: Set<String>,
    onProgress: suspend (ScanProgress) -> Unit
  ): RawStorageScanData
  suspend fun deleteItemsSafely(items: List<AnalyzedFileItem>): DeleteResult
}
