package com.codingku.editor.editor

import android.os.Bundle
import androidx.annotation.NonNull
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager
import io.github.rosemoe.sora.lang.analysis.AsyncIncrementalAnalyzeManager
import io.github.rosemoe.sora.lang.analysis.IncrementalAnalyzeManager.LineTokenizeResult
import io.github.rosemoe.sora.lang.completion.CompletionItem
import io.github.rosemoe.sora.lang.completion.CompletionPublisher
import io.github.rosemoe.sora.lang.format.Formatter
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandler
import io.github.rosemoe.sora.lang.styling.CodeBlock
import io.github.rosemoe.sora.lang.styling.Span
import io.github.rosemoe.sora.lang.styling.SpanFactory
import io.github.rosemoe.sora.lang.styling.TextStyle
import io.github.rosemoe.sora.text.CharPosition
import io.github.rosemoe.sora.text.Content
import io.github.rosemoe.sora.text.ContentReference
import io.github.rosemoe.sora.text.TextRange
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.SymbolPairMatch

/**
 * Editor language for Codingku built on top of Sora's incremental analyzer.
 * Highlights come from [SyntaxHighlighter] and auto-complete from language keywords + snippets.
 */
class CodeLanguage(private val lang: LanguageDef) : Language {

    private val analyzeManager = CodeAnalyzeManager(lang)

    @NonNull
    override fun getAnalyzeManager(): AnalyzeManager = analyzeManager

    override fun getInterruptionLevel(): Int = Language.INTERRUPTION_LEVEL_SLIGHT

    override fun requireAutoComplete(
        content: ContentReference,
        position: CharPosition,
        publisher: CompletionPublisher,
        extraArguments: Bundle
    ) {
        val lineText = content.getLine(position.line)
        var start = position.column
        while (start > 0 && (lineText[start - 1].isLetterOrDigit() || lineText[start - 1] == '_')) start--
        if (start >= position.column) return
        val prefix = lineText.subSequence(start, position.column).toString()
        if (prefix.isEmpty()) return

        val pool = lang.keywords + lang.types + lang.builtins
        for (kw in pool) {
            if (kw.length >= prefix.length && kw.startsWith(prefix, ignoreCase = true)) {
                publisher.addItem(CodeCompletionItem(kw, kw, "keyword"))
            }
        }
        for (snippet in Snippets.forLanguage(lang.id, prefix)) {
            publisher.addItem(CodeCompletionItem(snippet.body, snippet.label, snippet.desc, snippet = true))
        }
    }

    override fun getIndentAdvance(content: ContentReference, line: Int, column: Int): Int {
        val lineText = content.getLine(line).toString().trimEnd()
        return if (lineText.endsWith("{") || lineText.endsWith("(") || lineText.endsWith("[")) 4 else 0
    }

    override fun useTab(): Boolean = false

    override fun getFormatter(): Formatter = NoopFormatter

    override fun getSymbolPairs(): SymbolPairMatch = symbolPairs

    override fun getNewlineHandlers(): Array<NewlineHandler>? = null

    override fun destroy() {}

    companion object {
        private val symbolPairs: SymbolPairMatch by lazy { buildSymbolPairs() }

        private fun buildSymbolPairs(): SymbolPairMatch {
            val sp = SymbolPairMatch()
            sp.putPair('(', SymbolPairMatch.SymbolPair("(", ")"))
            sp.putPair('[', SymbolPairMatch.SymbolPair("[", "]"))
            sp.putPair('{', SymbolPairMatch.SymbolPair("{", "}"))
            sp.putPair('"', SymbolPairMatch.SymbolPair("\"", "\""))
            sp.putPair('\'', SymbolPairMatch.SymbolPair("'", "'"))
            sp.putPair('<', SymbolPairMatch.SymbolPair("<", ">"))
            return sp
        }
    }
}

/** Incremental analyze manager: tokenizes each line and converts tokens to editor spans. */
class CodeAnalyzeManager(private val lang: LanguageDef) :
    AsyncIncrementalAnalyzeManager<Unit, SyntaxHighlighter.Token>() {

    override fun getInitialState(): Unit = Unit

    override fun stateEquals(a: Unit, b: Unit): Boolean = true

    override fun tokenizeLine(
        line: CharSequence,
        state: Unit,
        lineIndex: Int
    ): LineTokenizeResult<Unit, SyntaxHighlighter.Token> {
        val tokens = SyntaxHighlighter.tokenize(line.toString(), lang)
        return LineTokenizeResult(Unit, tokens)
    }

    override fun generateSpansForLine(
        result: LineTokenizeResult<Unit, SyntaxHighlighter.Token>
    ): List<Span> {
        val spans = ArrayList<Span>(result.tokens.size)
        for (t in result.tokens) {
            spans.add(SpanFactory.obtainNoExt(t.offset, TextStyle.makeStyle(tokenColor(t.type))))
        }
        return spans
    }

    override fun computeBlocks(
        text: Content,
        delegate: AsyncIncrementalAnalyzeManager<*, *>.CodeBlockAnalyzeDelegate
    ): List<CodeBlock> {
        val blocks = ArrayList<CodeBlock>()
        val stack = ArrayDeque<CodeBlock>()
        var i = 0
        while (i < text.lineCount && delegate.isNotCancelled()) {
            val line = text.getLineString(i)
            var col = 0
            while (col < line.length) {
                val c = line[col]
                if (c == '{' || c == '[' || c == '(') {
                    val b = CodeBlock()
                    b.startLine = i
                    b.startColumn = col
                    stack.addLast(b)
                } else if ((c == '}' || c == ']' || c == ')') && stack.isNotEmpty()) {
                    val b = stack.removeLast()
                    b.endLine = i
                    b.endColumn = col
                    if (b.startLine != b.endLine) blocks.add(b)
                }
                col++
            }
            i++
        }
        return blocks
    }
}

/** Completion item that replaces the typed prefix with the given commit text. */
class CodeCompletionItem(
    private val commitText: String,
    label: String,
    desc: String = "",
    private val snippet: Boolean = false
) : CompletionItem(label, desc) {

    override fun performCompletion(editor: CodeEditor, text: Content, line: Int, column: Int) {
        val lineText = text.getLineString(line)
        var start = column
        while (start > 0 && (lineText[start - 1].isLetterOrDigit() || lineText[start - 1] == '_')) start--
        text.delete(line, start, line, column)
        text.insert(line, start, commitText)
        editor.setSelection(line, start + commitText.length)
        if (snippet) {
            editor.setSelection(line, start + commitText.length)
        }
    }
}

/** No-op formatter (we rely on external formatters / the AI assistant for formatting). */
object NoopFormatter : Formatter {
    override fun format(text: Content, cursorRange: TextRange) {}
    override fun formatRegion(text: Content, rangeToFormat: TextRange, cursorRange: TextRange) {}
    override fun setReceiver(receiver: Formatter.FormatResultReceiver?) {}
    override fun isRunning(): Boolean = false
    override fun destroy() {}
}
