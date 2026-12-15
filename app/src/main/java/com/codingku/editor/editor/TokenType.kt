package com.codingku.editor.editor

/** Token categories produced by Codingku's built-in syntax highlighter. */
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
