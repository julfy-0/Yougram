package app.yougram.feature.chatlist

import app.yougram.feature.chat.data.ChatPositions
import app.yougram.feature.chatlist.ui.ChatListLoader
import app.yougram.feature.chatlist.ui.ListLoad
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListFolder
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatPosition
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ChatListRecoveryTest {
    private val main = ChatListMain()
    private val folder = ChatListFolder(7)
    private val archive = ChatListArchive()

    @Test fun cachedChatWithoutPositionGetsRankOnlyForConfirmedList() {
        val cached = ChatPositions()
        assertEquals(0L, cached.orderIn(main))
        val recovered = cached.confirmed(main, 0)
        assertTrue(recovered.main != 0L)
        assertTrue(recovered.main > cached.confirmed(main, 1).main)
        assertEquals(0L, cached.confirmed(folder, 0).main)
        assertEquals(0L, recovered.archive)
        assertTrue(recovered.folders.isEmpty())
    }

    @Test fun realPositionReplacesProvisionalRankAndRemovalWins() {
        val recovered = ChatPositions().confirmed(main, 1)
        val current = recovered.changed(ChatPosition(main, 85L, true, null))
        assertEquals(85L, current.confirmed(main, 3).main)
        assertTrue(0 in current.pinned)
        assertEquals(ChatPositions(), current.changed(ChatPosition(main, 0L, false, null)))
    }

    @Test fun archiveAndUnarchiveDoNotLeaveConflictingPositions() {
        val start = ChatPositions.from(arrayOf(ChatPosition(main, 8, true, null), ChatPosition(folder, 6, true, null)))
        val archived = start.changed(ChatPosition(archive, 9, false, null))
        assertEquals(0L, archived.confirmed(main, 0).main)
        assertEquals(setOf(7), archived.pinned)
        assertEquals(6L, archived.orderIn(folder))
        val restored = archived.changed(ChatPosition(main, 12, false, null))
        assertEquals(0L, restored.archive)
        assertEquals(12L, restored.main)
    }

    @Test fun fullSnapshotCanRemoveAllPositions() {
        val positions = ChatPositions.from(arrayOf(ChatPosition(folder, 22, true, null)))
        assertEquals(22L, positions.orderIn(folder))
        assertEquals(ChatPositions(), positions.changed(ChatPosition(folder, 0, false, null)))
        assertEquals(ChatPositions(), ChatPositions.from(emptyArray()))
    }

    @Test fun liveRemovalWinsOverLateRecovery() {
        val old = ChatPositions().confirmed(main, 0)
        val removed = old.changed(ChatPosition(main, 0, false, null))
        assertEquals(removed, removed.recovered(old, ChatPositions(main = 5), main, 0, false))
    }

    @Test fun recoveringFromEmptySnapshotPreservesOtherListsAndRespectsArchive() {
        val cached = ChatPositions().confirmed(folder, 0)
        val recovered = cached.recovered(cached, ChatPositions(), main, 1, false)
        assertEquals(cached.folders, recovered.folders)
        assertTrue(recovered.main != 0L)
        assertEquals(0L, cached.recovered(cached, ChatPositions(), main, 1, true).main)
    }

    @Test fun initiallyEmptyPageDoesNotBlockRecoveryAfterReconnect() = runBlocking {
        var calls = 0
        val loader = ChatListLoader(this, { calls++; false }, { calls >= 2 })
        loader.request(null)
        withTimeout(2000) { loader.status.first { it[null] == ListLoad.Complete } }
        loader.request(null)
        assertEquals(1, calls)
        loader.refreshIfEmpty(null)
        withTimeout(2000) { loader.status.first { it[null] == ListLoad.Complete } }
        assertEquals(2, calls)
        loader.refreshIfEmpty(null)
        assertEquals(2, calls)
    }

    @Test fun failedSyncCanBeRetriedImmediately() = runBlocking {
        var calls = 0
        val loader = ChatListLoader(this, { if (++calls == 1) error("offline"); false }, { calls >= 2 })
        loader.request(null)
        withTimeout(2000) { loader.status.first { it[null] == ListLoad.Failed } }
        loader.request(null, refresh = true)
        withTimeout(2000) { loader.status.first { it[null] == ListLoad.Complete } }
        assertEquals(2, calls)
    }

    @Test fun concurrentSignalsCoalescePerList() = runBlocking {
        val waiting = CompletableDeferred<Unit>()
        val calls = mutableListOf<Int?>()
        val loader = ChatListLoader(this, { calls.add(it); waiting.await(); false }, { true })
        loader.request(null)
        loader.request(null)
        loader.request(7)
        loader.request(7, refresh = true)
        waiting.complete(Unit)
        withTimeout(2000) { loader.status.first { it[null] == ListLoad.Complete && it[7] == ListLoad.Complete } }
        assertEquals(listOf(null, 7), calls)
    }

    @Test fun automaticRetryAfterEmptySnapshotIsBounded() = runBlocking {
        var calls = 0
        val loader = ChatListLoader(this, { calls++; false }, { false })
        loader.request(null)
        withTimeout(4000) { loader.status.first { it[null] == ListLoad.Complete && calls == 2 } }
        assertEquals(2, calls)
    }
}
