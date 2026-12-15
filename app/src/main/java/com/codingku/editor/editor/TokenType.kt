package com.codingku.editor.editor

import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * Token categories produced by the syntax highlighter and mapped to editor color ids.
 */
enum class TokenType {
    NORMAL,
    KEYWORD,
    TYPE,
    COMMENT,
    STRING,
    NUMBER,
    OPERATOR,
    FUNCTION,
    IDENTIFIER,
    PREPROCESSOR,
    ANNOTATION,
    TAG,
    ATTR,
    ATTR_VALUE,
    PUNCTUATION
}

/** Maps a token type to an [EditorColorScheme] color id. */
fun tokenColor(type: TokenType): Int = when (type) {
    TokenType.KEYWORD -> EditorColorScheme.KEYWORD
    TokenType.TYPE -> EditorColorScheme.IDENTIFIER_VAR
    TokenType.COMMENT -> EditorColorScheme.COMMENT
    TokenType.STRING -> EditorColorScheme.LITERAL
    TokenType.NUMBER -> EditorColorScheme.LITERAL
    TokenType.OPERATOR -> EditorColorScheme.OPERATOR
    TokenType.FUNCTION -> EditorColorScheme.FUNCTION_NAME
    TokenType.IDENTIFIER -> EditorColorScheme.IDENTIFIER_NAME
    TokenType.PREPROCESSOR -> EditorColorScheme.ANNOTATION
    TokenType.ANNOTATION -> EditorColorScheme.ANNOTATION
    TokenType.TAG -> EditorColorScheme.HTML_TAG
    TokenType.ATTR -> EditorColorScheme.ATTRIBUTE_NAME
    TokenType.ATTR_VALUE -> EditorColorScheme.ATTRIBUTE_VALUE
    TokenType.PUNCTUATION -> EditorColorScheme.OPERATOR
    TokenType.NORMAL -> EditorColorScheme.TEXT_NORMAL
}
