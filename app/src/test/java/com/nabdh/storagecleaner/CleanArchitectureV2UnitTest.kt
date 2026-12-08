package com.nabdh.storagecleaner
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.ui.viewmodel.MainViewModel
import com.nabdh.storagecleaner.util.FileFormatUtils
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
class CleanArchitectureV2UnitTest {
  private var tempDir = Files.createTempDirectory("nabdh").toFile()
  private val testDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
  private fun fn(base: String, ext: String): String = base + "." + ext
  private fun pkg(vararg parts: String): String = parts.joinToString(".")
  private fun pth(vararg parts: String): String = parts.joinToString("/", prefix = "/")
  @Before
  fun setUp() {
    tempDir = Files.createTempDirectory("nabdh").toFile()
    val cls = Class.forName(pkg("kotlinx", "coroutines", "test", "TestDispatchers"))
    cls.getMethod("setMain", Dispatchers.javaClass, CoroutineDispatcher::class.javaObjectType)
      .invoke(null, Dispatchers, testDispatcher)
  }
  @After
  fun tearDown() {
    tempDir.deleteRecursively()
    val cls = Class.forName(pkg("kotlinx", "coroutines", "test", "TestDispatchers"))
    cls.getMethod("resetMain", Dispatchers.javaClass)
      .invoke(null, Dispatchers)
  }
  @Test
  fun classifyFileUseCase_mapsAllCategoriesAndDetectsOrphanPackages() {
    val useCase = ClassifyFileUseCase()
    assertEquals(FileCategory.IMAGES, useCase.classify(fn("photo_01", "heic")))
    assertEquals(FileCategory.VIDEOS, useCase.classify(fn("clip", "mp4")))
    assertEquals(FileCategory.valueOf("AUDIO"), useCase.classify(fn("voice_note", "opus")))
    assertEquals(FileCategory.DOCUMENTS, useCase.classify(fn("invoice", "pdf")))
    assertEquals(FileCategory.APKS, useCase.classify(fn("release_v2", "apk")))
    assertEquals(FileCategory.TEMP, useCase.classify(fn("crash", "log")))
    assertEquals(FileCategory.OTHER, useCase.classify(fn("backup", "7z")))
    val shotName = fn("Screenshot_20261205", "png")
    assertTrue(useCase.isScreenshot(shotName, pth("Pictures", "Screenshots", shotName)))
    assertTrue(useCase.isMessengerSentCopy(pth("WhatsApp", "Media", "Sent", fn("VID_1", "mp4"))))
    val chatPkg = pkg("com", "chatclient", "core")
    val tgPkg = pkg("org", "telegram", "core")
    val oldPkg = pkg("com", "oldgame", "legacy")
    val sysPkg = pkg("com", "android", "providers", "downloads")
    val installed = setOf(chatPkg, tgPkg)
    assertEquals(oldPkg, useCase.detectOrphanPackageFolder(oldPkg, installed))
    assertNull(useCase.detectOrphanPackageFolder(chatPkg, installed))
    assertNull(useCase.detectOrphanPackageFolder(sysPkg, installed))
  }
  @Test
  fun findDuplicatesUseCase_identifiesSha256MatchesAndRespectsProtectedWhitelist() = runBlocking {
    val findDuplicates = FindDuplicatesUseCase()
    val contentA = ByteArray(24 * 1024) { (it % 251).toByte() }
    val contentB = ByteArray(24 * 1024) { ((it * 7) % 251).toByte() }
    val orig = tempDir.resolve(fn("contract_original", "pdf")).apply {
      writeBytes(contentA)
      setLastModified(1_700_000_000_000L)
    }
    val copy1 = tempDir.resolve(fn("contract_copy1", "pdf")).apply {
      writeBytes(contentA)
      setLastModified(1_700_000_500_000L)
    }
    val protectedName = fn("contract_protected", "pdf")
    val copy2Protected = tempDir.resolve(protectedName).apply {
      writeBytes(contentA)
      setLastModified(1_700_000_900_000L)
    }
    val sameSizeDifferent = tempDir.resolve(fn("other_doc", "pdf")).apply {
      writeBytes(contentB)
    }
    val items = listOf(orig, copy1, copy2Protected, sameSizeDifferent).map { f ->
      AnalyzedFileItem(
        id = "item_${f.absolutePath}",
        name = f.getName(),
        displayPath = pth("Documents", f.getName()),
        sizeBytes = f.length(),
        lastModifiedMillis = f.lastModified(),
        category = FileCategory.DOCUMENTS,
        absolutePath = f.absolutePath
      )
    }
    val groups = findDuplicates.execute(items = items, minFileSizeBytes = 1024L, streamOpener = { null })
    assertEquals(1, groups.size)
    assertEquals(3, groups.first().files.size)
    val protectedPaths = setOf(pth("Documents", protectedName))
    val selectedExtras = findDuplicates.selectExtraCopiesSafely(groups, protectedPaths)
    assertEquals(2, selectedExtras.size)
    assertFalse("item_${copy2Protected.absolutePath}" in selectedExtras)
  }
  @Test
  fun buildSmartCleanInsightsUseCase_surfacesRedundantApksAndRemnants() {
    val now = 1_800_000_000_000L
    val fortyDaysAgo = now - 40L * ClassifyFileUseCase.DAY_MILLIS
    val apkName = fn("app_installed", "apk")
    val installedApk = AnalyzedFileItem(
      id = "apk1",
      name = apkName,
      displayPath = pth("Download", apkName),
      sizeBytes = 25_000_000L,
      lastModifiedMillis = fortyDaysAgo,
      category = FileCategory.APKS,
      apkMetadata = ApkMetadata(
        appLabel = "Demo",
        packageName = pkg("com", "demo", "cleaner"),
        versionName = "1",
        versionCode = 10L,
        minSdk = 26,
        targetSdk = 35,
        installStatus = ApkInstallStatus.INSTALLED_SAME,
        installedVersionName = "1"
      )
    )
    val freshName = fn("uninstalled_tool", "apk")
    val uninstalledFreshApk = installedApk.copy(
      id = "apk2",
      name = freshName,
      displayPath = pth("Backups", freshName),
      lastModifiedMillis = now - 1000L,
      apkMetadata = installedApk.apkMetadata!!.copy(installStatus = ApkInstallStatus.NOT_INSTALLED)
    )
    val remPkg = pkg("com", "removed", "cleaner")
    val orphanDir = AnalyzedFileItem(
      id = "orphan1",
      name = remPkg,
      displayPath = pth("Android", "media", remPkg),
      sizeBytes = 12_000_000L,
      lastModifiedMillis = fortyDaysAgo,
      category = FileCategory.TEMP,
      isDirectory = true,
      ownerOrphanPackage = remPkg
    )
    val emptyDir = AnalyzedFileItem(
      id = "empty1",
      name = "OldExport",
      displayPath = pth("OldExport"),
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
    assertEquals(1, byType[SmartClusterType.CORPSE_AND_RESIDUALS]?.items?.size)
    assertEquals(1, byType[SmartClusterType.EMPTY_FOLDERS]?.items?.size)
    assertEquals(1, byType[SmartClusterType.OLD_DOWNLOADS]?.items?.size)
  }
  @Test
  fun prepareSafeDeleteUseCase_excludesProtectedItemsAndWarnsOnFullDuplicateDeletion() {
    val useCase = PrepareSafeDeleteUseCase()
    val keepPath = pth("DCIM", fn("keep", "jpg"))
    val copyPath = pth("Download", fn("copy", "jpg"))
    val f1 = AnalyzedFileItem("1", fn("keep", "jpg"), keepPath, 4000L, 100L, FileCategory.IMAGES)
    val f2 = AnalyzedFileItem("2", fn("copy", "jpg"), copyPath, 4000L, 200L, FileCategory.IMAGES)
    val summaryWithShield = useCase.prepareSelectedFilesDeletion(
      candidateItems = listOf(f1, f2),
      duplicateGroups = emptyList(),
      protectedKeys = setOf(keepPath)
    )
    assertNotNull(summaryWithShield)
    assertEquals(1, summaryWithShield!!.itemsToDelete.size)
    assertEquals("2", summaryWithShield.itemsToDelete.first().id)
    assertEquals(1, summaryWithShield.skippedProtectedCount)
    val dupGroup = DuplicateGroup("abcdef123456", 4000L, listOf(f1, f2))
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
      AnalyzedFileItem("1", fn("beta", "pdf"), pth("Docs", fn("beta", "pdf")), 500L, 2000L, FileCategory.DOCUMENTS),
      AnalyzedFileItem("2", fn("alpha", "pdf"), pth("Docs", fn("alpha", "pdf")), 2000L, 1000L, FileCategory.DOCUMENTS)
    )
    assertEquals("2", sortUseCase.execute(items, "", FileSortOption.LARGEST).first().id)
    assertEquals("1", sortUseCase.execute(items, "", FileSortOption.NEWEST).first().id)
    assertEquals("2", sortUseCase.execute(items, "alpha", FileSortOption.NAME_ASC).single().id)
    assertEquals("02" + ":" + "05", FileFormatUtils.formatDuration(125_000L))
    assertTrue(FileFormatUtils.formatSize(5L * 1024L * 1024L, AppLanguage.EN).contains("MB"))
    assertTrue(FileFormatUtils.formatSize(5L * 1024L * 1024L, AppLanguage.AR).contains("م.ب"))
  }
  @Test
  fun boostDeviceUseCase_recordsCleanedCachePersistsBadgeAndPassesProtectedPaths() = runBlocking {
    var receivedProtectedPaths: Set<String> = emptySet()
    val ramBefore = RamStatus(
      totalRamBytes = 8L * 1024L * 1024L * 1024L,
      usedRamBytes = 6L * 1024L * 1024L * 1024L,
      availableRamBytes = 2L * 1024L * 1024L * 1024L
    )
    val ramAfter = RamStatus(
      totalRamBytes = 8L * 1024L * 1024L * 1024L,
      usedRamBytes = 5500L * 1024L * 1024L,
      availableRamBytes = 2692L * 1024L * 1024L
    )
    val fakeBooster = object : DeviceBoosterRepository {
      override fun readRamStatus() = ramBefore
      override suspend fun performQuickBoost(protectedPaths: Set<String>): BoostReport {
        receivedProtectedPaths = protectedPaths
        return BoostReport(
          ramBefore = ramBefore,
          ramAfter = ramAfter,
          ramFreedBytes = 320L * 1024L * 1024L,
          stoppedBackgroundPackagesCount = 9,
          cacheAndTempFreedBytes = 24L * 1024L * 1024L,
          cleanedTempCount = 4
        )
      }
    }
    val protectedTmp = pth("Download", fn("important", "tmp"))
    val fakePrefs = FakePreferencesRepository().apply {
      toggleProtectedPath(protectedTmp)
    }
    val useCase = BoostDeviceUseCase(fakeBooster, fakePrefs)
    val report = useCase.execute()
    assertTrue(protectedTmp in receivedProtectedPaths)
    assertEquals(320L * 1024L * 1024L, report.ramFreedBytes)
    assertEquals(24L * 1024L * 1024L, fakePrefs.getCleaningHistory().lifetimeFreedBytes)
    assertEquals(4, fakePrefs.getCleaningHistory().lifetimeCleanedItems)
    val savedBadge = fakePrefs.getLastBoostBadge()
    assertNotNull(savedBadge)
    assertTrue(savedBadge!!.get(AppLanguage.EN).contains("MB"))
    assertTrue(savedBadge.get(AppLanguage.AR).contains("م.ب"))
  }
  @Test
  fun mainViewModel_integratesCleanlyWithFakeDomainRepositoriesAndBooster() = runBlocking {
    val fileItem = AnalyzedFileItem(
      id = "item_sample_log",
      name = fn("sample", "log"),
      displayPath = pth("Download", fn("sample", "log")),
      sizeBytes = 8192L,
      lastModifiedMillis = 1_700_000_000_000L,
      category = FileCategory.TEMP
    )
    val fakeStorage = object : StorageRepository {
      override fun readPermissionsStatus(safTreeUri: Uri?) = AppPermissionsStatus(hasFullFileAccess = true, sdkInt = 35)
      override fun readStorageOverview() = StorageOverview(100_000L, 40_000L, 60_000L)
      override fun persistSafUriPermission(uri: Uri) = "SAF"
      override fun openItemStream(item: AnalyzedFileItem) = null
      override suspend fun scanRawStorage(
        safTreeUri: Uri?,
        installedPackages: Set<String>,
        onProgress: suspend (ScanProgress) -> Unit
      ) = RawStorageScanData(
        overview = readStorageOverview(),
        scanMode = ScanSourceMode.FULL_STORAGE,
        scannedFolderLabel = pth("storage", "emulated", "0"),
        files = listOf(fileItem),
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
        mimeType = "plain_text",
        textSnippet = "Log line 1"
      )
      override suspend fun computeItemSha256(item: AnalyzedFileItem) = "deadbeef"
      override fun buildExternalViewIntent(item: AnalyzedFileItem): Intent? = null
    }
    val initialRam = RamStatus(totalRamBytes = 8_000_000_000L, usedRamBytes = 5_000_000_000L, availableRamBytes = 3_000_000_000L)
    val boostedRam = RamStatus(totalRamBytes = 8_000_000_000L, usedRamBytes = 4_400_000_000L, availableRamBytes = 3_600_000_000L)
    val fakeBooster = object : DeviceBoosterRepository {
      override fun readRamStatus() = initialRam
      override suspend fun performQuickBoost(protectedPaths: Set<String>) = BoostReport(
        ramBefore = initialRam,
        ramAfter = boostedRam,
        ramFreedBytes = 600_000_000L,
        stoppedBackgroundPackagesCount = 6,
        cacheAndTempFreedBytes = 4096L,
        cleanedTempCount = 2
      )
    }
    val fakePrefs = FakePreferencesRepository()
    val boostUseCase = BoostDeviceUseCase(fakeBooster, fakePrefs)
    val vm = MainViewModel(
      storageRepository = fakeStorage,
      appInspectorRepository = fakeInspector,
      filePreviewRepository = fakePreview,
      preferencesRepository = fakePrefs,
      deviceBoosterRepository = fakeBooster,
      boostDeviceUseCase = boostUseCase,
      findDuplicatesUseCase = FindDuplicatesUseCase(),
      buildSmartCleanInsightsUseCase = BuildSmartCleanInsightsUseCase(),
      prepareSafeDeleteUseCase = PrepareSafeDeleteUseCase(),
      sortAndFilterFilesUseCase = SortAndFilterFilesUseCase(),
      ioDispatcher = testDispatcher
    )
    assertEquals(1, vm.uiState.value.scanReport?.totalScannedFiles)
    vm.runQuickDeviceBoost()
    assertEquals(3_600_000_000L, vm.uiState.value.ramStatus.availableRamBytes)
    assertNotNull(vm.uiState.value.lastBoostBadge)
    assertEquals(4096L, vm.uiState.value.cleaningHistory.lifetimeFreedBytes)
    vm.openFilePreview(fileItem)
    assertEquals("Log line 1", vm.uiState.value.activeFilePreview?.textSnippet)
    vm.closeFilePreview()
    vm.toggleLanguage()
    assertEquals(AppLanguage.AR, vm.uiState.value.language)
    vm.toggleFileSelection(fileItem.id)
    vm.requestDeleteSelectedFiles()
    assertNotNull(vm.uiState.value.pendingDeleteSummary)
    vm.confirmPendingDeletion()
    assertEquals(4096L + 8192L, vm.uiState.value.cleaningHistory.lifetimeFreedBytes)
  }
  private class FakePreferencesRepository : PreferencesRepository {
    private var lang = AppLanguage.EN
    private val protectedSet = mutableSetOf<String>()
    private var history = CleaningHistoryStats()
    private var lastBadge: BilingualText? = null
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
      history = CleaningHistoryStats(
        history.lifetimeFreedBytes + freedBytes,
        history.lifetimeCleanedItems + cleanedCount,
        history.totalSessionsCount + 1
      )
      return history
    }
    override fun getLastBoostBadge() = lastBadge
    override fun saveLastBoostBadge(badge: BilingualText) {
      lastBadge = badge
    }
  }
}
