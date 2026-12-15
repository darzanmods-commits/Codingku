package com.codingku.editor.data.model

import com.codingku.editor.editor.LanguageDef

/** An open editor tab backed by a file on disk. */
data class OpenFile(
    val path: String,
    val name: String,
    val language: LanguageDef,
    val content: String,
    val savedContent: String
) {
    val isDirty: Boolean get() = content != savedContent
    val extension: String get() = name.substringAfterLast('.', "").lowercase()
}
