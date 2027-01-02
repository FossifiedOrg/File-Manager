package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.fossified.filemanager.core.model.PendingClipboard

/**
 * App-scoped in-memory clipboard holding queued Copy/Move entries across
 * folder navigation and mounted storage volumes (Phone storage ↔ SD Card).
 */
class ClipboardStore {
    private val _clipboard = MutableStateFlow<PendingClipboard?>(null)
    val clipboard: StateFlow<PendingClipboard?> = _clipboard.asStateFlow()

    fun set(entry: PendingClipboard) {
        _clipboard.value = entry
    }

    fun clear() {
        _clipboard.value = null
    }
}
