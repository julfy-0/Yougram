package app.yougram.feature.chat.data

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Прогресс одного вложения обновляет только его подписчиков. */
internal class FileStates {
    private val files = ConcurrentHashMap<Int, MutableStateFlow<FileState>>()

    private fun state(id: Int) = files.computeIfAbsent(id) { MutableStateFlow(FileState()) }

    fun observe(id: Int): StateFlow<FileState> = state(id)

    fun record(id: Int, next: FileState, authoritative: Boolean = false) {
        state(id).update { old ->
            // Из истории может прийти старый снимок до завершения скачивания.
            if (!authoritative && next.path == null && old.path != null) old else next
        }
    }

    /** Только для фонового потока после очистки. Подписки на файл остаются живы. */
    fun forgetMissing() {
        files.values.forEach { flow ->
            val old = flow.value
            val path = old.path ?: return@forEach
            if (!java.io.File(path).isFile) {
                flow.compareAndSet(old, old.copy(path = null, downloaded = 0L))
            }
        }
    }
}
