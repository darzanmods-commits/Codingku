package com.codingku.editor.data.workspace

import java.io.File

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val size: Long
)

/**
 * Simple file manager over an app-private workspace directory.
 * Uses getExternalFilesDir so no storage permission is required.
 */
class WorkspaceManager(private val root: File) {

    init {
        if (!root.exists()) root.mkdirs()
    }

    fun root(): File = root

    fun currentDir(dir: File): File = if (dir.exists() && dir.isDirectory) dir else root

    fun list(dir: File): List<FileItem> {
        val d = currentDir(dir)
        val items = d.listFiles()?.toList() ?: emptyList()
        return items.map { f ->
            FileItem(f, f.name, f.isDirectory, if (f.isFile) f.length() else 0L)
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    fun createFile(parent: File, name: String): File {
        val file = File(parent, sanitize(name))
        if (!file.exists()) file.createNewFile()
        return file
    }

    fun createDir(parent: File, name: String): File {
        val dir = File(parent, sanitize(name))
        dir.mkdirs()
        return dir
    }

    fun read(file: File): String = if (file.exists() && file.isFile) file.readText() else ""

    fun write(file: File, content: String) = file.writeText(content)

    fun delete(file: File): Boolean = if (file.isDirectory) file.deleteRecursively() else file.delete()

    fun rename(file: File, newName: String): File {
        val target = File(file.parentFile, sanitize(newName))
        file.renameTo(target)
        return target
    }

    private fun sanitize(name: String): String =
        name.trim().replace(Regex("[/\\\\]"), "_").ifBlank { "untitled" }
}
