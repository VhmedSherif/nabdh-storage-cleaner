package com.nabdh.storagecleaner.util

import com.nabdh.storagecleaner.model.AnalyzedFileItem
import com.nabdh.storagecleaner.model.DuplicateGroup
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * محرك التجزئة (SHA-256) لاكتشاف الملفات المكررة بدقة عالية وأداء سريع.
 * يعتمد خوارزمية من ثلاث مراحل لتفادي قراءة الملفات الضخمة غير المتطابقة:
 * 1) التجميع حسب الحجم المطابق بالبايت.
 * 2) البصمة الجزئية السريعة (أول 4 كيلوبايت + آخر 4 كيلوبايت) للملفات المحلية الكبيرة.
 * 3) التجزئة الكاملة SHA-256 للتأكد التام من تطابق المحتوى قبل اقتراح الحذف.
 */
object HashUtils {

    private const val BUFFER_SIZE = 64 * 1024 // 64 KB
    private const val PARTIAL_EDGE_BYTES = 4 * 1024 // 4 KB

    /**
     * حساب بصمة SHA-256 كاملة لأي مجرى بيانات مع دعم الإلغاء الفوري في Coroutines.
     */
    suspend fun sha256Stream(inputStreamProvider: () -> InputStream?): String? {
        val stream = inputStreamProvider() ?: return null
        return stream.use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            var read = input.read(buffer)
            while (read != -1) {
                currentCoroutineContext().ensureActive()
                if (read > 0) {
                    digest.update(buffer, 0, read)
                }
                read = input.read(buffer)
            }
            digest.digest().toHex()
        }
    }

    /**
     * حساب بصمة SHA-256 كاملة لملف محلي.
     */
    suspend fun sha256File(file: File): String? {
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        return runCatching {
            sha256Stream { file.inputStream().buffered(BUFFER_SIZE) }
        }.getOrNull()
    }

    /**
     * بصمة جزئية فائقة السرعة (أول 4 KB + آخر 4 KB + الحجم) لتصفية الملفات الكبيرة غير المتطابقة.
     */
    suspend fun quickPartialSignature(file: File): String? {
        currentCoroutineContext().ensureActive()
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        val length = file.length()
        if (length <= PARTIAL_EDGE_BYTES * 2L) {
            return sha256File(file)
        }
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            RandomAccessFile(file, "r").use { raf ->
                val head = ByteArray(PARTIAL_EDGE_BYTES)
                val headRead = raf.read(head)
                if (headRead > 0) digest.update(head, 0, headRead)

                raf.seek(length - PARTIAL_EDGE_BYTES)
                val tail = ByteArray(PARTIAL_EDGE_BYTES)
                val tailRead = raf.read(tail)
                if (tailRead > 0) digest.update(tail, 0, tailRead)
            }
            "${length}_${digest.digest().toHex()}"
        }.getOrNull()
    }

    /**
     * اكتشاف مجموعات الملفات المكررة من قائمة عناصر الملفات عبر مزود مجرى قراءة مرن (يدعم File و SAF).
     */
    suspend fun findDuplicateGroups(
        items: List<AnalyzedFileItem>,
        minFileSizeBytes: Long = 1024L,
        streamOpener: (AnalyzedFileItem) -> InputStream?,
        onProgress: (suspend (Int, String) -> Unit)? = null
    ): List<DuplicateGroup> {
        // المرحلة 1: استبعاد الملفات الصغيرة جداً وتجميع الملفات المتساوية تماماً في الحجم
        val sameSizeBuckets = items
            .filter { it.sizeBytes >= minFileSizeBytes }
            .groupBy { it.sizeBytes }
            .values
            .filter { it.size > 1 }

        if (sameSizeBuckets.isEmpty()) return emptyList()

        val confirmedGroups = mutableListOf<DuplicateGroup>()
        var processedCandidates = 0

        for (bucket in sameSizeBuckets) {
            currentCoroutineContext().ensureActive()

            // المرحلة 2: فحص البصمة الجزئية للملفات المحلية الأكبر من 16 كيلوبايت
            val preFilteredSubBuckets: Collection<List<AnalyzedFileItem>> =
                if (bucket.first().sizeBytes > PARTIAL_EDGE_BYTES * 4L && bucket.all { it.absolutePath != null }) {
                    bucket.groupBy { item ->
                        quickPartialSignature(File(item.absolutePath!!)) ?: "unreadable_${item.id}"
                    }.values.filter { it.size > 1 }
                } else {
                    listOf(bucket)
                }

            // المرحلة 3: التجزئة الكاملة SHA-256 للتثبت القطعي من التطابق
            for (subBucket in preFilteredSubBuckets) {
                val hashBuckets = LinkedHashMap<String, MutableList<AnalyzedFileItem>>()
                for (item in subBucket) {
                    currentCoroutineContext().ensureActive()
                    processedCandidates++
                    onProgress?.invoke(processedCandidates, item.name)

                    val fullHash = runCatching {
                        if (item.absolutePath != null) {
                            sha256File(File(item.absolutePath))
                        } else {
                            sha256Stream { streamOpener(item) }
                        }
                    }.getOrNull()

                    if (!fullHash.isNullOrBlank()) {
                        hashBuckets.getOrPut(fullHash) { mutableListOf() }.add(item)
                    }
                }

                for ((hash, matchedFiles) in hashBuckets) {
                    if (matchedFiles.size > 1) {
                        // ترتيب النسخ بحيث تكون النسخة الأقدم أو الأقصر مساراً في المقدمة كنسخة أصلية مقترحة للإبقاء
                        val sortedCopies = matchedFiles.sortedWith(
                            compareBy<AnalyzedFileItem> {
                                if (it.lastModifiedMillis > 0L) it.lastModifiedMillis else Long.MAX_VALUE
                            }.thenBy { it.displayPath.length }
                        )
                        confirmedGroups.add(
                            DuplicateGroup(
                                sha256Hash = hash,
                                sizePerFileBytes = sortedCopies.first().sizeBytes,
                                files = sortedCopies
                            )
                        )
                    }
                }
            }
        }

        return confirmedGroups.sortedByDescending { it.reclaimableBytes }
    }

    private fun ByteArray.toHex(): String {
        val hexChars = "0123456789abcdef"
        val result = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            result[i * 2] = hexChars[v ushr 4]
            result[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(result)
    }
}
