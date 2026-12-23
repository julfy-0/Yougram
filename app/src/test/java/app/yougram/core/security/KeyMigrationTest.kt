package app.yougram.core.security

import app.yougram.core.telegram.KeyMigration
import app.yougram.core.telegram.TelegramException
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KeyMigrationTest {
    @get:Rule val folder = TemporaryFolder()
    private val wrongKey = TelegramException(401, "Wrong database encryption key")
    private val key = ByteArray(32) { 73 }

    @Test fun onlyLegacyAccountsRetryAndMigrationSurvivesInterruptions() = runBlocking {
        val pending = folder.newFile()
        val migration = KeyMigration(pending) { key.copyOf() }
        var attempts = 0
        migration.open {
            attempts++
            if (it.isNotEmpty()) throw wrongKey
        }
        assertEquals(2, attempts)
        assertTrue(pending.exists())
        assertTrue(runCatching { migration.finish { error("interrupted") } }.isFailure)
        assertTrue(pending.exists())
        migration.finish { assertArrayEquals(key, it) }
        assertFalse(pending.exists())
        migration.finish { fail("rotation repeated") }
        var calls = 0
        assertTrue(runCatching { migration.open { calls++; throw wrongKey } }.isFailure)
        assertEquals(1, calls)
    }

    @Test fun successfulOpenAfterInterruptedRotationClearsMarkerAndWipesKey() = runBlocking {
        val pending = folder.newFile()
        val bytes = key.copyOf()
        KeyMigration(pending) { bytes }.open { assertArrayEquals(key, it) }
        assertFalse(pending.exists())
        assertTrue(bytes.all { it == 0.toByte() })
    }

    @Test fun unavailableKeyOrUnrelatedErrorNeverTriggersFallback() = runBlocking {
        val pending = folder.newFile()
        val missing = KeyMigration(pending) { error("unavailable") }
        var calls = 0
        assertTrue(runCatching { missing.open { calls++ } }.isFailure)
        assertEquals(0, calls)
        val migration = KeyMigration(pending) { key.copyOf() }
        assertTrue(runCatching {
            migration.open { calls++; throw TelegramException(401, "Unauthorized") }
        }.isFailure)
        assertEquals(1, calls)
        assertTrue(pending.exists())
        val fresh = KeyMigration(File(folder.root, "absent")) { key.copyOf() }
        fresh.open { assertArrayEquals(key, it) }
        fresh.finish { fail("fresh database must not rotate") }
    }
}
