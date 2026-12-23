package app.yougram.feature.stories.ui

import androidx.compose.runtime.*
import java.io.File

/** Keep edits across rotations. Group slider and drag updates into one undo step. */
internal class StoryHistory(initial: StoryEdits = StoryEdits()) {
    var edit by mutableStateOf(initial)
        private set
    private val undo = mutableStateListOf<StoryEdits>()
    private val redo = mutableStateListOf<StoryEdits>()
    private var group: String? = null
    val hasUndo get() = undo.isNotEmpty()
    val hasRedo get() = redo.isNotEmpty()

    fun reset(value: StoryEdits) {
        clearMusic()
        undo.clear()
        redo.clear()
        group = null
        edit = value
    }

    fun clearMusic() {
        (undo + redo + edit).mapNotNull { it.soundtrack }.distinct().forEach { File(it).delete() }
    }

    fun set(value: StoryEdits, merge: String? = null) {
        if (value == edit) return
        val old = (undo + redo + edit).mapNotNull { it.soundtrack }.toSet()
        if (merge == null || group != merge) undo.add(edit)
        if (undo.size > 32) undo.removeAt(0)
        group = merge
        edit = value
        redo.clear()
        (old - (undo + edit).mapNotNull { it.soundtrack }.toSet()).forEach { File(it).delete() }
    }
    fun endGesture() { group = null }
    fun undo() {
        if (hasUndo) {
            group = null
            redo.add(edit)
            edit = undo.removeAt(undo.lastIndex)
        }
    }
    fun redo() {
        if (hasRedo) {
            group = null
            undo.add(edit)
            edit = redo.removeAt(redo.lastIndex)
        }
    }
}
