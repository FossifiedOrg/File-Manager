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

    /**
     * Zero-allocation case-insensitive natural numeric order (e.g., `file2` before `file10`).
     */
    internal fun compareNaturalIgnoreCase(a: String, b: String): Int {
        var i = 0
        var j = 0
        val lenA = a.length
        val lenB = b.length
        while (i < lenA && j < lenB) {
            val ca = a[i]
            val cb = b[j]
            if (ca in '0'..'9' && cb in '0'..'9') {
                // Advance past leading zeros in-place without allocating substrings.
                var zeroEndA = i
                while (zeroEndA < lenA && a[zeroEndA] == '0') zeroEndA++
                var endA = zeroEndA
                while (endA < lenA && a[endA] in '0'..'9') endA++

                var zeroEndB = j
                while (zeroEndB < lenB && b[zeroEndB] == '0') zeroEndB++
                var endB = zeroEndB
                while (endB < lenB && b[endB] in '0'..'9') endB++

                val sigLenA = endA - zeroEndA
                val sigLenB = endB - zeroEndB
                if (sigLenA != sigLenB) return sigLenA - sigLenB

                var k = 0
                while (k < sigLenA) {
                    val da = a[zeroEndA + k]
                    val db = b[zeroEndB + k]
                    if (da != db) return da - db
                    k++
                }
                // Tie-break equal numeric values by keeping shorter leading-zero run? Leave position synced.
                i = endA
                j = endB
            } else {
                val la = if (ca in 'A'..'Z') ca + 32 else ca.lowercaseChar()
                val lb = if (cb in 'A'..'Z') cb + 32 else cb.lowercaseChar()
                if (la != lb) return la - lb
                i++
                j++
            }
        }
        return lenA - lenB
    }
}
