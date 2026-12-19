package com.folkpatch.shlauncher.data

/** 从输入拆出的目录与文件名 */
data class SplitPath(val dir: String, val fileName: String)

object Paths {

    /** 形如 /data/local/tmp/6.1.sh 的完整路径（以 / 结尾视为目录；末段无点号也视为目录） */
    fun isFullPath(input: String): Boolean {
        val t = input.trim()
        if (!t.contains('/') || t.endsWith("/")) return false
        val last = t.substringAfterLast('/')
        return last.contains('.')
    }

    fun splitFullPath(input: String): SplitPath? {
        val t = input.trim().trimEnd('/')
        if (!t.contains('/')) return null
        val idx = t.lastIndexOf('/')
        val dir = t.substring(0, idx + 1)
        val name = t.substring(idx + 1)
        if (name.isBlank()) return null
        return SplitPath(normalizeDir(dir), name)
    }

    /** 目录统一成 /xxx/yyy/ 形式 */
    fun normalizeDir(input: String): String {
        var t = input.trim()
        if (t.isBlank()) return ""
        if (!t.startsWith("/")) t = "/$t"
        if (!t.endsWith("/")) t = "$t/"
        return t
    }

    fun normalizeFileName(input: String): String = input.trim().trimStart('/')

    /** 文件名去掉最后一个后缀作为备注建议 */
    fun suggestRemark(fileName: String): String {
        val n = fileName.trim()
        val dot = n.lastIndexOf('.')
        return if (dot > 0) n.substring(0, dot) else n
    }
}
