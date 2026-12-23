package app.yougram.feature.chatlist.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal enum class ListLoad { Loading, More, Complete, Failed }

/** One request per folder. A finished page must not prevent a new sync after reconnecting. */
internal class ChatListLoader(
    private val scope: CoroutineScope,
    private val loadPage: suspend (Int?) -> Boolean,
    private val hasRows: (Int?) -> Boolean,
) {
    private val states = MutableStateFlow<Map<Int?, ListLoad>>(emptyMap())
    val status = states.asStateFlow()
    private val retries = mutableMapOf<Int?, Job>()

    fun refreshIfEmpty(key: Int?) {
        if (!hasRows(key)) request(key, refresh = true)
    }

    fun request(key: Int?, refresh: Boolean = false) {
        val current = states.value[key]
        if (current == ListLoad.Loading || (!refresh && current in setOf(ListLoad.Complete, ListLoad.Failed))) return
        retries.remove(key)?.cancel()
        start(key, attempt = 0)
    }

    private fun start(key: Int?, attempt: Int) {
        states.value = states.value + (key to ListLoad.Loading)
        scope.launch {
            val more = try {
                withTimeoutOrNull(15_000) { loadPage(key) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            // The repository publishes a sorted snapshot asynchronously, after the TDLib response.
            if (!hasRows(key)) delay(100)
            val empty = !hasRows(key)
            val next = when {
                more == null -> ListLoad.Failed
                !more -> ListLoad.Complete
                !empty -> ListLoad.More
                attempt >= 3 -> ListLoad.Failed
                else -> ListLoad.Loading
            }
            states.value = states.value + (key to next)
            // Confirm an initially empty 404 once. Never spin on an empty account.
            val retry = when (next) {
                ListLoad.More -> false
                ListLoad.Complete -> empty && attempt == 0
                else -> attempt < 3
            }
            if (retry) {
                retries[key] = scope.launch {
                    delay(1_000L shl attempt)
                    retries.remove(key)
                    if (next == ListLoad.Failed || !hasRows(key)) start(key, attempt + 1)
                    else if (next == ListLoad.Loading) states.value = states.value + (key to ListLoad.More)
                }
            }
        }
    }
}
