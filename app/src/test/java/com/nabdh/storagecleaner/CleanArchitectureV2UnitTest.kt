package com.nabdh.storagecleaner
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.viewmodel.MainViewModel
import com.nabdh.storagecleaner.util.FileFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.InputStream
@OptIn(ExperimentalCoroutinesApi::class)
class CleanArchitectureV2UnitTest {
  @get:Rule
  val tempFolder = TemporaryFolder()
  private val testDispatcher = StandardTestDispatcher(TestCoroutineScheduler())
  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }
  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }
  @Test
  fun classifyFileUseCase_mapsAllCategoriesAndDetectsCorpseOrphanPackages() {
    val useCase = ClassifyFileUseCase()
    assertEquals(FileCategory.IMAGES, useCase.classify("photo_01.heic"))
    assertEquals(FileCategory.VIDEOS, useCase.classify("clip.mp4"))
    assertEquals(FileCategory.AUDIO, useCase.classify("voice_note.opus"))
    assertEquals(FileCategory.DOCUMENTS, useCase.classify("invoice.pdf"))
    assertEquals(FileCategory.APKS, useCase.classify("release_v2.apk"))
    assertEquals(FileCategory.TEMP, useCase.classify("crash.log"))
    assertEquals(FileCategory.TEMP, useCase.classify(".thumbdata4-123"))
    assertEquals(FileCategory.OTHER, useCase.classify("backup.zip"))
    assertTrue(useCase.isScreenshot("Screenshot_20261205.png", "/Pictures/Screenshots/Screenshot_20261205.png"))
    assertTrue(useCase.isMessengerSentCopy("/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent/VID-1.mp4"))
    val installed = setOf("com.whatsapp", "org.telegram.messenger")
    assertEquals("com.oldgame.studio", useCase.detectOrphanPackageFolder("com.oldgame.studio", installed))
    assertNull(useCase.detectOrphanPackageFolder("com.whatsapp", installed))
    assertNull(useCase.detectOrphanPackageFolder("com.android.providers.media", installed))
  }
  @Test
  fun findDuplicatesUseCase_identifiesSha256MatchesAndRespectsProtectedWhitelist() = runTest(testDispatcher) {
    val findDuplicates = FindDuplicatesUseCase()
    val contentA = ByteArray(24 * 1024) { (it % 251).toByte() }
    val contentB = ByteArray(24 * 1024) { ((it * 7) % 251).toByte() }
    val orig = tempFolder.newFile("contract_original.pdf").apply {
      writeBytes(contentA)
      setLastModified(1_700_000_000_000L)
    }
    val copy1 = tempFolder.newFile("contract_copy1.pdf").apply {
      writeBytes(contentA)
      setLastModified(1_700_000_500_000L)
    }
    val copy2Protected = tempFolder.newFile("contract_protected.pdf").apply {
      writeBytes(contentA)
      setLastModified(1_700_000_900_000L)
    }
    val sameSizeDifferent = tempFolder.newFile("other_doc.pdf").apply {
      writeBytes(contentB)
    }
    val items = listOf(orig, copy1, copy2Protected, sameSizeDifferent).map { f ->
      AnalyzedFileItem(
        id = "file:${f.absolutePath}",
        name = f.name,
        displayPath = "/Documents/${f.name}",
        sizeBytes = f.length(),
        lastModifiedMillis = f.lastModified(),
        category = FileCategory.DOCUMENTS,
        absolutePath = f.absolutePath
      )
    }
    val groups = findDuplicates.execute(items = items, minFileSizeBytes = 1024L, streamOpener = { null })
    assertEquals(1, groups.size)
    assertEquals(3, groups.first().files.size)
    val protectedPaths = setOf("/Documents/contract_protected.pdf")
    val selectedExtras = findDuplicates.selectExtraCopiesSafely(groups, protectedPaths)
    assertEquals(2, selectedExtras.size)
    assertFalse("file:${copy2Protected.absolutePath}" in selectedExtras)
  }
  @Test
  fun buildSmartCleanInsightsUseCase_surfacesRedundantApksCorpseFoldersAndOldDownloads() {
    val now = 1_800_000_000_000L
    val fortyDaysAgo = now - 40L * ClassifyFileUseCase.DAY_MILLIS
    val installedApk = AnalyzedFileItem(
      id = "apk1",
      name = "app_installed.apk",
      displayPath = "/Download/app_installed.apk",
      sizeBytes = 25_000_000L,
      lastModifiedMillis = fortyDaysAgo,
      category = FileCategory.APKS,
      apkMetadata = ApkMetadata(
        appLabel = "Demo",
        packageName = "com.demo.app",
        versionName = "1.0",
        versionCode = 10L,
        minSdk = 26,
        targetSdk = 35,
        installStatus = ApkInstallStatus.INSTALLED_SAME,
        installedVersionName = "1.0"
      )
    )
    val uninstalledFreshApk = installedApk.copy(
      id = "apk2",
      name = "uninstalled_tool.apk",
      displayPath = "/Backups/uninstalled_tool.apk",
      lastModifiedMillis = now - 1000L,
      apkMetadata = installedApk.apkMetadata!!.copy(installStatus = ApkInstallStatus.NOT_INSTALLED)
    )
    val orphanDir = AnalyzedFileItem(
      id = "orphan1",
      name = "com.removed.editor",
      displayPath = "/Android/media/com.removed.editor",
      sizeBytes = 12_000_000L,
      lastModifiedMillis = fortyDaysAgo,
      category = FileCategory.TEMP,
      isDirectory = true,
      ownerOrphanPackage = "com.removed.editor"
    )
    val emptyDir = AnalyzedFileItem(
      id = "empty1",
      name = "OldExport",
      displayPath = "/OldExport",
      sizeBytes = 0L,
      lastModifiedMillis = fortyDaysAgo,
      category = FileCategory.TEMP,
      isDirectory = true
    )
    val clusters = BuildSmartCleanInsightsUseCase().execute(
      allFiles = listOf(installedApk, uninstalledFreshApk),
      emptyDirectories = listOf(emptyDir),
      orphanRemnantDirectories = listOf(orphanDir),
      nowMillis = now
    )
    val byType = clusters.associateBy { it.type }
    assertEquals(1, byType[SmartClusterType.REDUNDANT_APKS]?.items?.size)
    assertEquals("apk1", byType[SmartClusterType.REDUNDANT_APKS]?.items?.first()?.id)
    assertEquals(1, byType[SmartClusterType.CORPSE_AND_RESIDUALS]?.items?.size)
    assertEquals(1, byType[SmartClusterType.EMPTY_FOLDERS]?.items?.size)
    assertEquals(1, byType[SmartClusterType.OLD_DOWNLOADS]?.items?.size)
  }
  @Test
  fun prepareSafeDeleteUseCase_excludesProtectedItemsAndWarnsOnFullDuplicateDeletion() {
    val useCase = PrepareSafeDeleteUseCase()
    val f1 = AnalyzedFileItem("1", "keep.jpg", "/DCIM/keep.jpg", 4000L, 100L, FileCategory.IMAGES)
    val f2 = AnalyzedFileItem("2", "copy.jpg", "/Download/copy.jpg", 4000L, 200L, FileCategory.IMAGES)
    val summaryWithShield = useCase.prepareSelectedFilesDeletion(
      candidateItems = listOf(f1, f2),
      duplicateGroups = emptyList(),
      protectedKeys = setOf("/DCIM/keep.jpg")
    )
    assertNotNull(summaryWithShield)
    assertEquals(1, summaryWithShield!!.itemsToDelete.size)
    assertEquals("2", summaryWithShield.itemsToDelete.first().id)
    assertEquals(1, summaryWithShield.skippedProtectedCount)
    val dupGroup = com.nabdh.storagecleaner.domain.model.DuplicateGroup("abcdef123456", 4000L, listOf(f1, f2))
    val fullDeleteSummary = useCase.prepareSelectedFilesDeletion(
      candidateItems = listOf(f1, f2),
      duplicateGroups = listOf(dupGroup),
      protectedKeys = emptySet()
    )
    assertNotNull(fullDeleteSummary?.warningMessage)
  }
  @Test
  fun sortAndFilterFilesAndFormatters_behaveDeterministically() {
    val sortUseCase = SortAndFilterFilesUseCase()
    val items = listOf(
      AnalyzedFileItem("1", "beta.pdf", "/Docs/beta.pdf", 500L, 2000L, FileCategory.DOCUMENTS),
      AnalyzedFileItem("2", "alpha.pdf", "/Docs/alpha.pdf", 2000L, 1000L, FileCategory.DOCUMENTS)
    )
    assertEquals("2", sortUseCase.execute(items, "", FileSortOption.LARGEST).first().id)
    assertEquals("1", sortUseCase.execute(items, "", FileSortOption.NEWEST).first().id)
    assertEquals("2", sortUseCase.execute(items, "alpha", FileSortOption.NAME_ASC).single().id)
    assertEquals("02:05", FileFormatUtils.formatDuration(125_000L))
    assertEquals("5.0 MB", FileFormatUtils.formatSize(5L * 1024L * 1024L, AppLanguage.EN))
    assertEquals("5.0 م.ب", FileFormatUtils.formatSize(5L * 1024L * 1024L, AppLanguage.AR))
  }
  @Test
  fun mainViewModel_integratesCleanlyWithFakeDomainRepositories() = runTest(testDispatcher) {
    val sampleFile = AnalyzedFileItem(
      id = "file:/Download/sample.log",
      name = "sample.log",
      displayPath = "/Download/sample.log",
      sizeBytes = 8192L,
      lastModifiedMillis = 1_700_000_000_000L,
      category = FileCategory.TEMP
    )
    val fakeStorage = object : StorageRepository {
      override fun readPermissionsStatus(safTreeUri: Uri?) = AppPermissionsStatus(hasFullFileAccess = true, sdkInt = 35)
      override fun readStorageOverview() = StorageOverview(100_000L, 40_000L, 60_000L)
      override fun persistSafUriPermission(uri: Uri) = "SAF"
      override fun openItemStream(item: AnalyzedFileItem): InputStream? = null
      override suspend fun scanRawStorage(
        safTreeUri: Uri?,
        installedPackages: Set<String>,
        onProgress: suspend (ScanProgress) -> Unit
      ) = RawStorageScanData(
        overview = readStorageOverview(),
        scanMode = ScanSourceMode.FULL_STORAGE,
        scannedFolderLabel = "/storage/emulated/0",
        files = listOf(sampleFile),
        emptyDirectories = emptyList(),
        orphanRemnantDirectories = emptyList()
      )
      override suspend fun deleteItemsSafely(items: List<AnalyzedFileItem>) =
        DeleteResult(deletedCount = items.size, freedBytes = items.sumOf { it.sizeBytes }, failedCount = 0)
    }
    val fakeInspector = object : AppInspectorRepository {
      override fun getInstalledPackageVersions() = emptyMap<String, Pair<String, Long>>()
      override fun inspectApkFile(filePath: String, installedMap: Map<String, Pair<String, Long>>): ApkMetadata? = null
      override fun calculateOwnCacheBytes() = 0L
      override fun buildSystemClearAllCacheIntent() = Intent()
      override suspend fun analyzeCacheAndUnusedApps(sharedTempBytes: Long, minUnusedDays: Int) =
        CacheAnalysisReport(0L, sharedTempBytes, 0L, emptyList(), emptyList(), 10, true)
      override suspend fun cleanDirectCacheAndTempFiles(tempFilesToDelete: List<AnalyzedFileItem>) =
        DeleteResult(tempFilesToDelete.size, tempFilesToDelete.sumOf { it.sizeBytes }, 0)
    }
    val fakePreview = object : FilePreviewRepository {
      override fun getCachedThumbnail(itemId: String): Bitmap? = null
      override suspend fun loadThumbnail(item: AnalyzedFileItem, maxDimensionPx: Int): Bitmap? = null
      override suspend fun buildRichPreview(item: AnalyzedFileItem) = FilePreviewData(
        item = item,
        kind = PreviewKind.TEXT_SNIPPET,
        mimeType = "text/plain",
        textSnippet = "Log line 1"
      )
      override suspend fun computeItemSha256(item: AnalyzedFileItem) = "deadbeef"
      override fun buildExternalViewIntent(item: AnalyzedFileItem): Intent? = null
    }
    val fakePrefs = object : PreferencesRepository {
      private var lang = AppLanguage.EN
      private val protectedSet = mutableSetOf<String>()
      private var history = CleaningHistoryStats()
      override fun getSavedLanguage() = lang
      override fun saveLanguage(language: AppLanguage) { lang = language }
      override fun getProtectedPaths() = protectedSet.toSet()
      override fun toggleProtectedPath(pathKey: String): Set<String> {
        if (!protectedSet.add(pathKey)) protectedSet.remove(pathKey)
        return protectedSet.toSet()
      }
      override fun removeProtectedPath(pathKey: String): Set<String> {
        protectedSet.remove(pathKey)
        return protectedSet.toSet()
      }
      override fun getCleaningHistory() = history
      override fun recordCleanedSession(freedBytes: Long, cleanedCount: Int): CleaningHistoryStats {
        history = CleaningHistoryStats(history.lifetimeFreedBytes + freedBytes, history.lifetimeCleanedItems + cleanedCount, history.totalSessionsCount + 1)
        return history
      }
    }
    val vm = MainViewModel(
      storageRepository = fakeStorage,
      appInspectorRepository = fakeInspector,
      filePreviewRepository = fakePreview,
      preferencesRepository = fakePrefs,
      findDuplicatesUseCase = FindDuplicatesUseCase(),
      buildSmartCleanInsightsUseCase = BuildSmartCleanInsightsUseCase(),
      prepareSafeDeleteUseCase = PrepareSafeDeleteUseCase(),
      sortAndFilterFilesUseCase = SortAndFilterFilesUseCase(),
      ioDispatcher = testDispatcher
    )
    advanceUntilIdle()
    assertEquals(1, vm.uiState.value.scanReport?.totalScannedFiles)
    vm.openFilePreview(sampleFile)
    advanceUntilIdle()
    assertEquals("Log line 1", vm.uiState.value.activeFilePreview?.textSnippet)
    vm.closeFilePreview()
    vm.toggleLanguage()
    assertEquals(AppLanguage.AR, vm.uiState.value.language)
    vm.toggleFileSelection(sampleFile.id)
    vm.requestDeleteSelectedFiles()
    assertNotNull(vm.uiState.value.pendingDeleteSummary)
    vm.confirmPendingDeletion()
    advanceUntilIdle()
    assertEquals(8192L, vm.uiState.value.cleaningHistory.lifetimeFreedBytes)
  }
}
