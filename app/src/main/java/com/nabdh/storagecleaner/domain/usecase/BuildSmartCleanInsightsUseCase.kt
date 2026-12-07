package com.nabdh.storagecleaner.domain.usecase
import com.nabdh.storagecleaner.domain.model.*
class BuildSmartCleanInsightsUseCase(
  private val classifyFileUseCase: ClassifyFileUseCase = ClassifyFileUseCase()
) {
  fun execute(
    allFiles: List<AnalyzedFileItem>,
    emptyDirectories: List<AnalyzedFileItem>,
    orphanRemnantDirectories: List<AnalyzedFileItem>,
    nowMillis: Long = System.currentTimeMillis()
  ): List<SmartCleanCluster> {
    val clusters = mutableListOf<SmartCleanCluster>()
    val redundantApks = allFiles.filter { item ->
      item.category == FileCategory.APKS && item.apkMetadata?.installStatus?.isSafeRedundant == true
    }.sortedByDescending { it.sizeBytes }
    if (redundantApks.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.REDUNDANT_APKS,
          items = redundantApks,
          totalBytes = redundantApks.sumOf { it.sizeBytes }
        )
      )
    }
    val tempFiles = allFiles.filter { it.category == FileCategory.TEMP }
    val corpseAndTemp = (orphanRemnantDirectories + tempFiles)
      .distinctBy { it.id }
      .sortedByDescending { it.sizeBytes }
    if (corpseAndTemp.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.CORPSE_AND_RESIDUALS,
          items = corpseAndTemp,
          totalBytes = corpseAndTemp.sumOf { it.sizeBytes }
        )
      )
    }
    if (emptyDirectories.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.EMPTY_FOLDERS,
          items = emptyDirectories.sortedBy { it.displayPath },
          totalBytes = 0L
        )
      )
    }
    val oldDownloads = allFiles.filter { item ->
      classifyFileUseCase.isOldDownload(item.displayPath, item.lastModifiedMillis, nowMillis, minAgeDays = 30)
    }.sortedByDescending { it.sizeBytes }
    if (oldDownloads.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.OLD_DOWNLOADS,
          items = oldDownloads,
          totalBytes = oldDownloads.sumOf { it.sizeBytes }
        )
      )
    }
    val screenshots = allFiles.filter { item ->
      item.category == FileCategory.IMAGES && classifyFileUseCase.isScreenshot(item.name, item.displayPath)
    }.sortedByDescending { it.sizeBytes }
    if (screenshots.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.SCREENSHOTS,
          items = screenshots,
          totalBytes = screenshots.sumOf { it.sizeBytes }
        )
      )
    }
    val messengerMedia = allFiles.filter { item ->
      classifyFileUseCase.isMessengerMedia(item.displayPath)
    }.sortedWith(
      compareByDescending<AnalyzedFileItem> { classifyFileUseCase.isMessengerSentCopy(it.displayPath) }
        .thenByDescending { it.sizeBytes }
    )
    if (messengerMedia.isNotEmpty()) {
      clusters.add(
        SmartCleanCluster(
          type = SmartClusterType.MESSENGER_MEDIA,
          items = messengerMedia,
          totalBytes = messengerMedia.sumOf { it.sizeBytes }
        )
      )
    }
    return clusters
  }
}
