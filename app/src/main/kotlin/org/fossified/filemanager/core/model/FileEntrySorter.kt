package org.fossified.filemanager.core.model

/**
 * Pure Kotlin sorter for directory listings. Folders always stay grouped before files.
 */
object FileEntrySorter {
    fun sort(
        entries: List<FileEntry>,
        sortOption: BrowserSortOption,
    ): List<FileEntry> {
        if (entries.size <= 1) return entries
        return entries.sortedWith(comparatorFor(sortOption))
    }

    fun sortAppFolders(
        entries: List<FileEntry>,
        sortOption: BrowserAppSortOption,
    ): List<FileEntry> {
        if (entries.size <= 1) return entries
        return entries.sortedWith(
            when (sortOption) {
                BrowserAppSortOption.BY_ITEM_COUNT -> Comparator { a, b ->
                    val countCmp = (b.childCount ?: 0).compareTo(a.childCount ?: 0)
                    if (countCmp != 0) countCmp else compareNaturalIgnoreCase(a.name, b.name)
                }
                BrowserAppSortOption.BY_NAME -> Comparator { a, b ->
                    compareNaturalIgnoreCase(a.name, b.name)
                }
            },
        )
    }

    fun comparatorFor(sortOption: BrowserSortOption): Comparator<FileEntry> = Comparator { a, b ->
        // Keep folders grouped ahead of files across all sort modes.
        if (a.isDirectory != b.isDirectory) {
            return@Comparator if (a.isDirectory) -1 else 1
        }
        when (sortOption) {
            BrowserSortOption.BY_NAME -> compareNaturalIgnoreCase(a.name, b.name)
            BrowserSortOption.BY_TYPE -> {
                if (a.isDirectory) {
                    compareNaturalIgnoreCase(a.name, b.name)
                } else {
                    val extA = fileExtensionKey(a.name)
                    val extB = fileExtensionKey(b.name)
                    val extCmp = when {
                        extA.isEmpty() && extB.isNotEmpty() -> 1
                        extA.isNotEmpty() && extB.isEmpty() -> -1
                        else -> extA.compareTo(extB)
                    }
                    if (extCmp != 0) extCmp else compareNaturalIgnoreCase(a.name, b.name)
                }
            }
            BrowserSortOption.SMALLEST_FIRST -> {
                if (a.isDirectory) {
                    compareNaturalIgnoreCase(a.name, b.name)
                } else {
                    val sizeCmp = a.sizeBytes.compareTo(b.sizeBytes)
                    if (sizeCmp != 0) sizeCmp else compareNaturalIgnoreCase(a.name, b.name)
                }
            }
            BrowserSortOption.LARGEST_FIRST -> {
                if (a.isDirectory) {
                    compareNaturalIgnoreCase(a.name, b.name)
                } else {
                    val sizeCmp = b.sizeBytes.compareTo(a.sizeBytes)
                    if (sizeCmp != 0) sizeCmp else compareNaturalIgnoreCase(a.name, b.name)
                }
            }
            BrowserSortOption.OLDEST_FIRST -> {
                val dateCmp = a.lastModifiedMillis.compareTo(b.lastModifiedMillis)
                if (dateCmp != 0) dateCmp else compareNaturalIgnoreCase(a.name, b.name)
            }
            BrowserSortOption.NEWEST_FIRST -> {
                val dateCmp = b.lastModifiedMillis.compareTo(a.lastModifiedMillis)
                if (dateCmp != 0) dateCmp else compareNaturalIgnoreCase(a.name, b.name)
            }
        }
    }

    private fun fileExtensionKey(name: String): String {
        val lastDot = name.lastIndexOf('.')
        // Treat leading-dot dotfiles without another extension as extensionless.
        if (lastDot <= 0 || lastDot == name.lastIndex) return ""
        return name.substring(lastDot + 1).lowercase()
    }

    /** Case-insensitive natural numeric order (e.g., `file2` before `file10`). */
    internal fun compareNaturalIgnoreCase(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                val startA = i
                val startB = j
                while (i < a.length && a[i].isDigit()) i++
                while (j < b.length && b[j].isDigit()) j++
                val numA = a.substring(startA, i).trimStart('0').ifEmpty { "0" }
                val numB = b.substring(startB, j).trimStart('0').ifEmpty { "0" }
                if (numA.length != numB.length) return numA.length - numB.length
                val cmp = numA.compareTo(numB)
                if (cmp != 0) return cmp
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
            }
        }
        return a.length - b.length
    }
}
