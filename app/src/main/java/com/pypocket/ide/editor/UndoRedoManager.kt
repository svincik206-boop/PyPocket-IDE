package com.pypocket.ide.editor

data class EditorSnapshot(
    val text: String,
    val cursor: Int
)

/**
 * Bounded per-tab undo/redo history stack.
 */
class UndoRedoManager(private val maxHistory: Int = 100) {
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var current: EditorSnapshot = EditorSnapshot("", 0)

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun reset(initialText: String, initialCursor: Int = 0) {
        undoStack.clear()
        redoStack.clear()
        current = EditorSnapshot(initialText, initialCursor.coerceIn(0, initialText.length))
    }

    fun recordChange(newText: String, newCursor: Int) {
        if (newText == current.text) return
        undoStack.addLast(current)
        if (undoStack.size > maxHistory) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        current = EditorSnapshot(newText, newCursor.coerceIn(0, newText.length))
    }

    fun undo(): EditorSnapshot? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): EditorSnapshot? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }
}
