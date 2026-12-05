package com.nabdh.storagecleaner

import com.nabdh.storagecleaner.model.AnalyzedFileItem
import com.nabdh.storagecleaner.model.FileCategory
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.util.FileFormatUtils
import com.nabdh.storagecleaner.util.HashUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StorageAndHashUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun classifyFile_mapsAllSevenCategoriesAccurately() {
        assertEquals(FileCategory.IMAGES, FileFormatUtils.classifyFile("photo_01.heic"))
        assertEquals(FileCategory.VIDEOS, FileFormatUtils.classifyFile("clip.mp4"))
        assertEquals(FileCategory.AUDIO, FileFormatUtils.classifyFile("voice_note.opus"))
        assertEquals(FileCategory.DOCUMENTS, FileFormatUtils.classifyFile("invoice.pdf"))
        assertEquals(FileCategory.APKS, FileFormatUtils.classifyFile("release_v1.apk"))
        assertEquals(FileCategory.TEMP, FileFormatUtils.classifyFile("crash.log"))
        assertEquals(FileCategory.TEMP, FileFormatUtils.classifyFile(".thumbdata4-123"))
        assertEquals(FileCategory.OTHER, FileFormatUtils.classifyFile("backup.zip"))
    }

    @Test
    fun bilingualFormatting_switchesBetweenEnglishLtrAndArabicRtlCleanly() {
        val sampleBytes = 5L * 1024L * 1024L // 5 MB
        assertEquals("5.0 MB", FileFormatUtils.formatSize(sampleBytes, AppLanguage.EN))
        assertEquals("5.0 م.ب", FileFormatUtils.formatSize(sampleBytes, AppLanguage.AR))
        assertEquals(AppLanguage.AR, AppLanguage.EN.toggled())
        assertEquals(AppLanguage.EN, AppLanguage.AR.toggled())
    }

    @Test
    fun findDuplicateGroups_identifiesExactSha256MatchesAndIgnoresSameSizeDifferentContent() = runTest {
        val contentA = ByteArray(24 * 1024) { (it % 251).toByte() }
        val contentB = ByteArray(24 * 1024) { ((it * 7) % 251).toByte() }

        val orig = tempFolder.newFile("report_original.pdf").apply {
            writeBytes(contentA)
            setLastModified(1_700_000_000_000L)
        }
        val copy = tempFolder.newFile("report_copy.pdf").apply {
            writeBytes(contentA)
            setLastModified(1_700_000_500_000L)
        }
        val sameSizeDifferent = tempFolder.newFile("different_same_size.pdf").apply {
            writeBytes(contentB)
        }

        val items = listOf(orig, copy, sameSizeDifferent).map { f ->
            AnalyzedFileItem(
                id = f.absolutePath,
                name = f.name,
                displayPath = "/${f.name}",
                sizeBytes = f.length(),
                lastModifiedMillis = f.lastModified(),
                category = FileCategory.DOCUMENTS,
                absolutePath = f.absolutePath
            )
        }

        val groups = HashUtils.findDuplicateGroups(
            items = items,
            minFileSizeBytes = 1024L,
            streamOpener = { null }
        )

        assertEquals(1, groups.size)
        val group = groups.first()
        assertEquals(2, group.files.size)
        assertEquals("report_original.pdf", group.files.first().name)
        assertEquals(24L * 1024L, group.reclaimableBytes)
        assertTrue(group.sha256Hash.length == 64)
    }
}
