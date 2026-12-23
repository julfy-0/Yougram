package app.yougram.feature.chat

import app.yougram.core.settings.DataPrefs
import app.yougram.feature.chat.data.*
import dev.g000sha256.tdl.dto.*
import org.junit.Assert.*
import org.junit.Test

class MediaCachePolicyTest {
    private val gb = 1L shl 30
    private val limit = DataPrefs().cacheLimitBytes

    @Test fun oversizedExistingCacheAndReachingLimitTriggerTrimming() {
        assertEquals(2 * gb, limit)
        val target = limit * 85 / 100
        assertEquals(target, trimTarget(23 * gb, limit))
        assertEquals(target, trimTarget(limit - MAX_AUTO_BYTES, limit))
        assertNull(trimTarget(target, limit))
        assertNull(trimTarget(23 * gb, 0))
    }

    @Test fun simultaneousDownloadsCannotSpendTheSameFreeSpace() {
        val budget = DownloadBudget()
        val used = limit - 1100
        assertTrue(budget.reserve(1, 1000, used, used, limit, 0))
        assertFalse(budget.reserve(1, 100, used, used, limit, 0))
        assertFalse(budget.reserve(2, 101, used, used, limit, 0))
        assertTrue(budget.reserve(2, 100, used, used, limit, 0))
    }

    @Test fun completedBytesCountUntilTheNextSample() {
        val budget = DownloadBudget()
        assertTrue(budget.reserve(1, 100, 0, 0, 100, 0))
        budget.finish(1, 99)
        assertFalse(budget.reserve(2, 2, 0, 0, 100, 0))
        budget.refreshed()
        assertTrue(budget.reserve(2, 2, 0, 0, 100, 0))
    }

    @Test fun failedDownloadReleasesReservationAndRefreshKeepsPending() {
        val budget = DownloadBudget()
        assertTrue(budget.reserve(1, 50, 0, 0, 50, 0))
        budget.refreshed()
        assertFalse(budget.reserve(2, 1, 0, 0, 50, 0))
        budget.finish(1, 0)
        assertTrue(budget.reserve(2, 1, 0, 0, 50, 0))
    }

    @Test fun separateCapIncludesDatabaseAndUnlimitedStillRestrictsSingleFile() {
        val budget = DownloadBudget()
        assertFalse(budget.reserve(1, 10, 0, 99, limit, 100))
        assertFalse(budget.reserve(2, MAX_AUTO_BYTES + 1, 0, 0, 0, 0))
        assertTrue(budget.reserve(3, 10, limit, limit, 0, 0))
    }

    @Test fun disabledNetworksPreventAutomaticDownloads() {
        val prefs = DataPrefs(autoWifi = false, autoMobile = true, autoRoaming = false)
        assertFalse(prefs.allowsDownloads(wifi = true, roaming = false))
        assertTrue(prefs.allowsDownloads(wifi = false, roaming = false))
        assertFalse(prefs.allowsDownloads(wifi = false, roaming = true))
    }

    @Test fun expirationOnlyDeletesOldConfirmedCopies() {
        val cache = java.nio.file.Files.createTempDirectory("staging").toFile()
        try {
            val policy = OutgoingCache(cache)
            val dir = cache.resolve("outgoing").apply { mkdirs() }
            val sent = dir.resolve("sent.mp4").apply { writeText("ok") }
            val pending = dir.resolve("pending.mp4").apply { writeText("wait") }
            val saved = cache.resolve("saved.mp4").apply { writeText("keep") }
            policy.markUploaded(sent.path)
            policy.markUploaded(saved.path)
            policy.expire(System.currentTimeMillis())
            assertTrue(sent.exists())
            policy.expire(System.currentTimeMillis() + 25 * 60 * 60_000L)
            assertFalse(sent.exists())
            assertTrue(pending.exists())
            assertTrue(saved.exists())
        } finally {
            cache.deleteRecursively()
        }
    }

    @Test fun storagePressureOnlyTrimsOldestFinishedUpload() {
        val cache = java.nio.file.Files.createTempDirectory("sent-copies").toFile()
        try {
            val policy = OutgoingCache(cache)
            val dir = cache.resolve("outgoing").apply { mkdirs() }
            val now = System.currentTimeMillis()
            fun upload(name: String, minutes: Long): java.io.File {
                val file = dir.resolve(name).apply { writeText("abcd"); setLastModified(now - minutes * 60_000) }
                policy.markUploaded(file.path)
                cache.resolve("sent-copies/out/$name").setLastModified(now - minutes * 60_000)
                return file
            }
            val first = upload("old", 22)
            val recent = upload("recent", 2)
            val pending = dir.resolve("pending").apply { writeText("keep") }
            policy.expire(now, budget = 1)
            assertFalse(first.exists())
            assertTrue(recent.exists() && pending.exists())
        } finally { cache.deleteRecursively() }
    }

    @Test fun cacheTypesCoverPreviewsButExcludePrivateFiles() {
        val types: List<Class<*>> = CacheCategory.entries.flatMap { it.fileTypes() }.map { it.javaClass }
        assertEquals(types.size, types.distinct().size)
        assertTrue(FileTypeProfilePhoto::class.java in types)
        assertTrue(FileTypeSticker::class.java in types)
        assertTrue(FileTypeThumbnail::class.java in types)
        assertTrue(FileTypeVideoStory::class.java in types)
        assertFalse(FileTypeSecret::class.java in types)
        assertFalse(FileTypeSecure::class.java in types)
        assertFalse(FileTypeSelfDestructingVideo::class.java in types)
    }
}
