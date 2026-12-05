package com.tuxunsentry.android.logic

import java.io.File

/**
 * 外置存储扫描：只扫接上的那台 U 盘 / 移动硬盘 / 读卡器，
 * 绝不动手机内部文件。纯逻辑，可单测。
 */
object StorageScanner {

    data class Entry(
        val name: String,
        val isDir: Boolean,
        val sizeBytes: Long,
        val lastModified: Long,
    )

    data class ScanResult(
        val rootPath: String,
        val fileSystem: String,
        val totalBytes: Long,
        val freeBytes: Long,
        val entries: List<Entry>,
        /** 扫到上限了（只预览，不全量扫）。 */
        val truncated: Boolean,
    )

    const val MAX_ENTRIES = 200
    const val MAX_DEPTH = 2

    /** 从 /proc/mounts 文本里找挂载点的文件系统（vfat / exfat / ntfs …）。 */
    fun parseFileSystem(mountsText: String, mountPoint: String): String {
        for (line in mountsText.lines()) {
            val parts = line.split("\\s+".toRegex())
            if (parts.size >= 3 && parts[1] == mountPoint) {
                return parts[2]
            }
        }
        return ""
    }

    /** 列出根目录下两层内的条目：文件夹在前，文件按名字排，只取前 200 条。 */
    fun listPreview(root: File, maxEntries: Int = MAX_ENTRIES, maxDepth: Int = MAX_DEPTH): Pair<List<Entry>, Boolean> {
        val out = mutableListOf<Entry>()
        var truncated = false

        fun walk(dir: File, depth: Int) {
            if (out.size >= maxEntries) {
                truncated = true
                return
            }
            val children = dir.listFiles()?.sortedWith(
                compareBy({ !it.isDirectory }, { it.name.lowercase() }),
            ) ?: return
            for (child in children) {
                if (out.size >= maxEntries) {
                    truncated = true
                    return
                }
                out += Entry(
                    name = if (depth == 0) child.name else "${dir.name}/${child.name}",
                    isDir = child.isDirectory,
                    sizeBytes = if (child.isDirectory) 0 else child.length(),
                    lastModified = child.lastModified(),
                )
                if (child.isDirectory && depth + 1 < maxDepth) {
                    walk(child, depth + 1)
                }
            }
        }
        if (root.isDirectory) walk(root, 0)
        return out to truncated
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.1f MB".format(mb)
        val gb = mb / 1024.0
        return "%.1f GB".format(gb)
    }

    /** 从 /storage/XXXX-XXXX/Android/data/... 这样的路径里截出卷根目录。 */
    fun volumeRootFromAppDir(appDir: File): File? {
        val parts = appDir.absolutePath.split(File.separator)
        // /storage/<卷名>/Android/data/<包名>/files
        val androidIndex = parts.indexOf("Android")
        if (androidIndex < 2) return null
        val root = parts.subList(0, androidIndex).joinToString(File.separator)
        val file = File(root)
        return if (file.isDirectory) file else null
    }
}
