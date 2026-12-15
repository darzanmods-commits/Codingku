package com.codingku.editor.editor

/**
 * A lightweight, dependency-free regex/scan based syntax highlighter.
 *
 * It produces a contiguous list of [Token]s covering the whole line so the editor can colour it.
 * It is intentionally simple (no cross-line state) but gives good-looking results for the
 * languages shipped with Codingku.
 */
object SyntaxHighlighter {

    data class Token(val offset: Int, val type: TokenType)

    fun tokenize(line: String, lang: LanguageDef): List<Token> = when (lang.id) {
        "html" -> tokenizeHtml(line)
        "css" -> tokenizeCss(line)
        else -> tokenizeGeneric(line, lang)
    }

    private fun isOperatorChar(ch: Char): Boolean =
        ch in "+-*/%=<>!&|^~?:"

    private fun tokenizeGeneric(line: String, lang: LanguageDef): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = line.length
        while (i < n) {
            val c = line[i]

            if (c.isWhitespace()) {
                val start = i
                while (i < n && line[i].isWhitespace()) i++
                tokens.add(Token(start, TokenType.NORMAL))
                continue
            }

            // line comment
            if (lang.lineComment != null && line.startsWith(lang.lineComment, i)) {
                tokens.add(Token(i, TokenType.COMMENT))
                break
            }

            // block comment (single-line best effort)
            if (lang.blockCommentStart != null && line.startsWith(lang.blockCommentStart!!, i)) {
                val endIdx = if (lang.blockCommentEnd != null)
                    line.indexOf(lang.blockCommentEnd!!, i + lang.blockCommentStart!!.length) else -1
                val stop = if (endIdx >= 0) endIdx + lang.blockCommentEnd!!.length else n
                tokens.add(Token(i, TokenType.COMMENT))
                i = stop
                continue
            }

            // strings
            if (c in lang.stringDelimiters) {
                val delim = c
                val start = i
                i++
                while (i < n) {
                    if (line[i] == '\\' && i + 1 < n) { i += 2; continue }
                    if (line[i] == delim) { i++; break }
                    i++
                }
                tokens.add(Token(start, TokenType.STRING))
                continue
            }

            // numbers
            if (c.isDigit() || (c == '.' && i + 1 < n && line[i + 1].isDigit())) {
                val start = i
                while (i < n && (line[i].isDigit() || line[i] in "._xXa-fA-FoObB")) i++
                tokens.add(Token(start, TokenType.NUMBER))
                continue
            }

            // identifiers / keywords
            if (c.isLetter() || c == '_' || c == '$') {
                val start = i
                while (i < n && (line[i].isLetterOrDigit() || line[i] == '_' || line[i] == '$')) i++
                val word = line.substring(start, i)
                val type = when {
                    word in lang.keywords -> TokenType.KEYWORD
                    word in lang.types || word in lang.builtins -> TokenType.TYPE
                    else -> TokenType.IDENTIFIER
                }
                // function call detection
                var j = i
                while (j < n && line[j].isWhitespace()) j++
                if (j < n && line[j] == '(' && type != TokenType.KEYWORD) {
                    tokens.add(Token(start, TokenType.FUNCTION))
                } else {
                    tokens.add(Token(start, type))
                }
                continue
            }

            // preprocessor (#) and annotations (@)
            if (c == '#') {
                val start = i
                while (i < n && !line[i].isWhitespace()) i++
                tokens.add(Token(start, TokenType.PREPROCESSOR))
                continue
            }
            if (c == '@') {
                val start = i
                i++
                while (i < n && (line[i].isLetterOrDigit() || line[i] == '_')) i++
                tokens.add(Token(start, TokenType.ANNOTATION))
                continue
            }

            // operators / punctuation
            val start = i
            while (i < n) {
                val ch = line[i]
                if (ch.isWhitespace() || ch.isLetterOrDigit() || ch == '_' || ch in lang.stringDelimiters
                    || ch == '#' || ch == '@'
                ) break
                i++
            }
            if (i == start) i++ // guarantee progress
            val seg = line.substring(start, i)
            val op = seg.any { isOperatorChar(it) }
            tokens.add(Token(start, if (op) TokenType.OPERATOR else TokenType.PUNCTUATION))
        }
        if (tokens.isEmpty()) tokens.add(Token(0, TokenType.NORMAL))
        return tokens
    }

    private fun tokenizeHtml(line: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = line.length
        while (i < n) {
            val c = line[i]
            if (line.startsWith("<!--", i)) {
                val end = line.indexOf("-->", i)
                val stop = if (end >= 0) end + 3 else n
                tokens.add(Token(i, TokenType.COMMENT))
                i = stop
                continue
            }
            if (c == '<') {
                val start = i
                i++
                if (i < n && line[i] == '/') i++
                val nameStart = i
                while (i < n && (line[i].isLetterOrDigit() || line[i] == '-' || line[i] == ':' || line[i] == '_')) i++
                tokens.add(Token(start, TokenType.TAG))
                while (i < n && line[i] != '>') {
                    val ch = line[i]
                    when {
                        ch.isWhitespace() -> {
                            val ws = i
                            while (i < n && line[i].isWhitespace()) i++
                            tokens.add(Token(ws, TokenType.NORMAL))
                        }
                        ch == '"' || ch == '\'' -> {
                            val d = ch
                            val s = i
                            i++
                            while (i < n && line[i] != d) i++
                            if (i < n) i++
                            tokens.add(Token(s, TokenType.ATTR_VALUE))
                        }
                        ch == '=' -> {
                            tokens.add(Token(i, TokenType.OPERATOR))
                            i++
                        }
                        else -> {
                            val s = i
                            while (i < n && !line[i].isWhitespace() && line[i] != '=' && line[i] != '>' && line[i] != '"' && line[i] != '\'') i++
                            if (i > s) tokens.add(Token(s, TokenType.ATTR))
                        }
                    }
                }
                if (i < n && line[i] == '>') {
                    tokens.add(Token(i, TokenType.TAG))
                    i++
                }
                continue
            }
            val start = i
            while (i < n && line[i] != '<') i++
            if (i > start) tokens.add(Token(start, TokenType.NORMAL))
        }
        if (tokens.isEmpty()) tokens.add(Token(0, TokenType.NORMAL))
        return tokens
    }

    private fun tokenizeCss(line: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = line.length
        while (i < n) {
            val c = line[i]
            if (line.startsWith("/*", i)) {
                val e = line.indexOf("*/", i)
                val stop = if (e >= 0) e + 2 else n
                tokens.add(Token(i, TokenType.COMMENT))
                i = stop
                continue
            }
            if (c == '"' || c == '\'') {
                val d = c
                val s = i
                i++
                while (i < n && line[i] != d) i++
                if (i < n) i++
                tokens.add(Token(s, TokenType.STRING))
                continue
            }
            if (c.isWhitespace()) {
                val s = i
                while (i < n && line[i].isWhitespace()) i++
                tokens.add(Token(s, TokenType.NORMAL))
                continue
            }
            if (c.isLetter()) {
                val s = i
                while (i < n && (line[i].isLetterOrDigit() || line[i] == '-')) i++
                var j = i
                while (j < n && line[j].isWhitespace()) j++
                if (j < n && line[j] == ':') tokens.add(Token(s, TokenType.ATTR))
                else tokens.add(Token(s, TokenType.IDENTIFIER))
                continue
            }
            if (c.isDigit()) {
                val s = i
                while (i < n && (line[i].isDigit() || line[i] in "._%pxemremvhhwfr")) i++
                tokens.add(Token(s, TokenType.NUMBER))
                continue
            }
            val s = i
            while (i < n && !line[i].isWhitespace() && line[i] != '"' && line[i] != '\'' && !line.startsWith("/*", i) && line[i] != '{') {
                if (line[i].isLetter()) break
                i++
            }
            if (i == s) i++
            tokens.add(Token(s, TokenType.OPERATOR))
        }
        if (tokens.isEmpty()) tokens.add(Token(0, TokenType.NORMAL))
        return tokens
    }
}
