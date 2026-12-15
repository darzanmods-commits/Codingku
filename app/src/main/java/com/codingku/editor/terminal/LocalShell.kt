package com.codingku.editor.terminal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A small, dependency-free local shell.
 *
 * It executes commands with a working directory using ProcessBuilder and captures combined
 * stdout/stderr. Interactive programs (vim, top, ...) are not supported — it is a build/run
 * style console (ls, cd, cat, git, python, node, ...).
 */
class LocalShell(private var cwd: File) {

    fun pwd(): String = cwd.absolutePath

    fun reset(dir: File) {
        if (dir.exists() && dir.isDirectory) cwd = dir
    }

    fun cd(path: String): String {
        val target = when {
            path == "~" || path.isEmpty() -> File(System.getProperty("user.home") ?: "/")
            path.startsWith("/") -> File(path)
            else -> File(cwd, path)
        }
        return if (target.exists() && target.isDirectory) {
            cwd = target
            cwd.absolutePath
        } else {
            "cd: no such directory: $path"
        }
    }

    suspend fun exec(command: String): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return@withContext ShellResult("", 0)

        val parts = trimmed.split(Regex("\\s+"))
        when (parts[0]) {
            "cd" -> {
                val msg = if (parts.size > 1) cd(parts[1]) else cd("~")
                return@withContext ShellResult(msg, if (msg.startsWith("cd:")) 1 else 0)
            }
            "clear", "cls" -> return@withContext ShellResult("", 0)
            "exit" -> return@withContext ShellResult("", 0)
        }

        try {
            val pb = ProcessBuilder(parts)
            pb.directory(cwd)
            pb.redirectErrorStream(true)
            val process = pb.start()
            val out = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            ShellResult(if (out.isBlank()) "" else out, code)
        } catch (e: Exception) {
            ShellResult(e.message ?: "command failed", 1)
        }
    }
}

data class ShellResult(val output: String, val exitCode: Int)
