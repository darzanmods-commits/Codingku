package com.codingku.editor.editor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.Spannable
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.util.ArrayDeque

/**
 * Compose wrapper for Codingku's own Android text editor. It uses the platform EditText for IME,
 * selection, accessibility and text input, with a custom line-number gutter, syntax coloring,
 * indentation behavior, and bounded undo/redo history. No third-party editor engine is used.
 */
@Composable
fun CodeEditorHost(
    filePath: String?,
    initialContent: String,
    language: LanguageDef,
    fontSizeSp: Int,
    darkTheme: Boolean,
    wordWrap: Boolean,
    showLineNumbers: Boolean,
    onTextChanged: (String) -> Unit,
    onReady: (CodeEditorController) -> Unit,
    modifier: Modifier = Modifier
) {
    val onTextChangedRef = remember { mutableStateOf(onTextChanged) }
    onTextChangedRef.value = onTextChanged
    val settings = remember(filePath) {
        mutableListOf(fontSizeSp, if (darkTheme) 1 else 0, language.id, if (wordWrap) 1 else 0, if (showLineNumbers) 1 else 0)
    }

    key(filePath) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                CodeEditorView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp.toFloat())
                    setLanguage(language)
                    setDarkTheme(darkTheme)
                    setWordWrap(wordWrap)
                    setShowLineNumbers(showLineNumbers)
                    setText(initialContent)
                    setOnContentChanged { onTextChangedRef.value(it) }
                    onReady(CodeEditorController(this))
                }
            },
            update = { editor ->
                if (editor.text?.toString() != initialContent) editor.replaceFromAssistant(initialContent)
                if (settings[0] != fontSizeSp) {
                    editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp.toFloat())
                    settings[0] = fontSizeSp
                }
                val themeKey = if (darkTheme) 1 else 0
                if (settings[1] != themeKey) {
                    editor.setDarkTheme(darkTheme)
                    settings[1] = themeKey
                }
                if (settings[2] != language.id) {
                    editor.setLanguage(language)
                    settings[2] = language.id
                }
                val wrapKey = if (wordWrap) 1 else 0
                if (settings[3] != wrapKey) {
                    editor.setWordWrap(wordWrap)
                    settings[3] = wrapKey
                }
                val lineNumbersKey = if (showLineNumbers) 1 else 0
                if (settings[4] != lineNumbersKey) {
                    editor.setShowLineNumbers(showLineNumbers)
                    settings[4] = lineNumbersKey
                }
            }
        )
    }
}

/** Small controller used by the editor toolbar. */
class CodeEditorController internal constructor(private val editor: CodeEditorView) {
    fun undo() = editor.undo()
    fun redo() = editor.redo()
    fun getText(): String = editor.text?.toString().orEmpty()
    fun setText(text: String) = editor.setText(text)
}

/** A monospace editor view with a painted line-number gutter and basic language-aware coloring. */
class CodeEditorView(context: Context) : EditText(context) {
    private val gutterWidth = dp(48f)
    private val gutterPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = sp(12f)
        textAlign = Paint.Align.RIGHT
    }
    private val activeLinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var language: LanguageDef = Languages.fromFileName("txt")
    private var darkTheme = true
    private var showLineNumbers = true
    private var internalEdit = false
    private var onContentChanged: ((String) -> Unit)? = null
    private val undoHistory = ArrayDeque<String>()
    private val redoHistory = ArrayDeque<String>()
    private var lastSnapshot = ""
    private var applyingHistory = false
    private var lastChangeStart = 0
    private var lastChangeEnd = 0
    private var lastChangeCount = 0
    private var applyingAutoIndent = false

    init {
        setTextColor(Color.rgb(201, 209, 217))
        setHintTextColor(Color.GRAY)
        setBackgroundColor(Color.rgb(14, 17, 23))
        typeface = Typeface.MONOSPACE
        gravity = Gravity.TOP or Gravity.START
        setPadding(gutterWidth + dp(10f), dp(8f), dp(12f), dp(8f))
        setLineSpacing(0f, 1.15f)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI
        isVerticalScrollBarEnabled = true
        isHorizontalScrollBarEnabled = true
        setHorizontallyScrolling(true)
        isFocusable = true
        isFocusableInTouchMode = true
        includeFontPadding = false
        setOnClickListener {
            requestFocus()
            post { (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)
                ?.showSoftInput(this, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT) }
        }

        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                lastChangeStart = start
                lastChangeCount = after
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                lastChangeEnd = start + count
                lastChangeCount = count
            }
            override fun afterTextChanged(editable: Editable?) {
                editable ?: return
                if (!internalEdit && !applyingAutoIndent && lastChangeCount == 1 &&
                    lastChangeStart in 0 until (editable?.length ?: 0) && editable?.get(lastChangeStart) == '\n'
                ) {
                    val source = editable.toString()
                    val lineStart = source.lastIndexOf('\n', lastChangeStart - 1) + 1
                    val preceding = source.substring(lineStart, lastChangeStart)
                    val baseIndent = preceding.takeWhile { it == ' ' || it == '\t' }
                    val lastVisible = preceding.trimEnd().lastOrNull()
                    val extraIndent = if (lastVisible == '{' || lastVisible == '[' || lastVisible == '(') "    " else ""
                    val indent = baseIndent + extraIndent
                    if (indent.isNotEmpty()) {
                        applyingAutoIndent = true
                        internalEdit = true
                        editable.insert(lastChangeStart + 1, indent)
                        internalEdit = false
                        applyingAutoIndent = false
                        lastChangeEnd += indent.length
                    }
                }
                val current = editable?.toString().orEmpty()
                if (!internalEdit) {
                    if (!applyingHistory && current != lastSnapshot) {
                        undoHistory.addLast(lastSnapshot)
                        while (undoHistory.size > 100) undoHistory.removeFirst()
                        redoHistory.clear()
                    }
                    lastSnapshot = current
                    onContentChanged?.invoke(current)
                }
                applySyntaxColors(editable, lastChangeStart, lastChangeEnd)
                invalidate()
            }
        })

        setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && event.isShiftPressed && keyCode == KeyEvent.KEYCODE_TAB) {
                unindentSelection()
                true
            } else if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_TAB) {
                insertIndent()
                true
            } else false
        }
    }

    fun setOnContentChanged(listener: (String) -> Unit) {
        onContentChanged = listener
    }

    fun setLanguage(value: LanguageDef) {
        language = value
        applySyntaxColors(text)
        invalidate()
    }

    fun setWordWrap(enabled: Boolean) {
        setHorizontallyScrolling(!enabled)
        invalidate()
    }

    fun setShowLineNumbers(enabled: Boolean) {
        showLineNumbers = enabled
        setPadding(if (enabled) gutterWidth + dp(10f) else dp(10f), dp(8f), dp(12f), dp(8f))
        invalidate()
    }

    fun setDarkTheme(dark: Boolean) {
        darkTheme = dark
        val background = if (dark) Color.rgb(14, 17, 23) else Color.rgb(252, 252, 253)
        val foreground = if (dark) Color.rgb(201, 209, 217) else Color.rgb(36, 41, 47)
        setBackgroundColor(background)
        setTextColor(foreground)
        gutterPaint.color = if (dark) Color.rgb(14, 17, 23) else Color.rgb(246, 248, 250)
        numberPaint.color = if (dark) Color.rgb(90, 99, 115) else Color.rgb(150, 157, 165)
        activeLinePaint.color = if (dark) Color.rgb(22, 27, 34) else Color.rgb(240, 243, 246)
        invalidate()
        applySyntaxColors(text)
    }

    override fun onDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.translate(0f, -scrollY.toFloat())
        if (showLineNumbers) {
            canvas.drawRect(0f, scrollY.toFloat(), gutterWidth.toFloat(),
                (scrollY + height).toFloat(), gutterPaint)
            val textLayout = layout
            if (textLayout != null) {
                val activeLine = try { textLayout.getLineForOffset(selectionStart.coerceAtLeast(0)) } catch (_: Exception) { -1 }
                val first = textLayout.getLineForVertical(scrollY)
                val last = textLayout.getLineForVertical(scrollY + height).coerceAtMost(textLayout.lineCount - 1)
                for (line in first..last) {
                    val top = textLayout.getLineTop(line).toFloat()
                    val bottom = textLayout.getLineBottom(line).toFloat()
                    if (line == activeLine) {
                        canvas.drawRect(gutterWidth.toFloat(), top, width.toFloat() + scrollX, bottom, activeLinePaint)
                    }
                    numberPaint.color = if (line == activeLine) {
                        if (darkTheme) Color.LTGRAY else Color.DKGRAY
                    } else if (darkTheme) Color.rgb(90, 99, 115) else Color.rgb(150, 157, 165)
                    canvas.drawText((line + 1).toString(), gutterWidth - dp(8f).toFloat(),
                        top + (bottom - top - numberPaint.ascent() - numberPaint.descent()) / 2f,
                        numberPaint)
                }
            }
        }
        canvas.restoreToCount(save)
        super.onDraw(canvas)
    }

    fun undo() {
        if (undoHistory.isEmpty()) return
        redoHistory.addLast(text?.toString().orEmpty())
        restoreText(undoHistory.removeLast())
    }

    fun redo() {
        if (redoHistory.isEmpty()) return
        undoHistory.addLast(text?.toString().orEmpty())
        restoreText(redoHistory.removeLast())
    }

    fun replaceFromAssistant(value: String) {
        val current = text?.toString().orEmpty()
        if (current == value) return
        undoHistory.addLast(current)
        while (undoHistory.size > 100) undoHistory.removeFirst()
        redoHistory.clear()
        restoreText(value)
    }

    private fun restoreText(value: String) {
        applyingHistory = true
        setText(value)
        setSelection(value.length)
        applyingHistory = false
        lastSnapshot = value
        onContentChanged?.invoke(value)
    }

    private fun insertIndent() {
        val start = selectionStart.coerceAtLeast(0)
        val end = selectionEnd.coerceAtLeast(start)
        val indent = "    "
        text?.replace(start, end, indent)
        setSelection(start + indent.length)
    }

    private fun unindentSelection() {
        val editable = text ?: return
        val start = selectionStart.coerceAtLeast(0)
        val lineStart = editable.toString().lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { it + 1 }
        val removeEnd = minOf(lineStart + 4, editable.length)
        if (lineStart < editable.length && editable.substring(lineStart, removeEnd).all { it == ' ' }) {
            editable.delete(lineStart, removeEnd)
            setSelection((start - (removeEnd - lineStart)).coerceAtLeast(lineStart))
        }
    }

    private fun applySyntaxColors(
        editable: Editable?,
        changedFrom: Int = 0,
        changedTo: Int = editable?.length ?: 0
    ) {
        if (editable == null) return
        internalEdit = true
        try {
            val source = editable.toString()
            val startProbe = changedFrom.coerceIn(0, source.length)
            val endProbe = changedTo.coerceIn(startProbe, source.length)
            val firstLineStart = source.lastIndexOf('\n', startProbe - 1) + 1
            val nextLineBreak = source.indexOf('\n', endProbe)
            val regionEnd = if (nextLineBreak < 0) source.length else nextLineBreak

            editable.getSpans(firstLineStart, regionEnd, ForegroundColorSpan::class.java)
                .filter { editable.getSpanStart(it) < regionEnd && editable.getSpanEnd(it) > firstLineStart }
                .forEach { editable.removeSpan(it) }

            var lineStart = firstLineStart
            while (lineStart <= regionEnd) {
                val foundLineBreak = source.indexOf('\n', lineStart)
                val lineEnd = if (foundLineBreak < 0 || foundLineBreak > regionEnd) regionEnd else foundLineBreak
                val line = source.substring(lineStart, lineEnd)
                val tokens = SyntaxHighlighter.tokenize(line, language)
                tokens.forEachIndexed { index, token ->
                    val localStart = token.offset.coerceIn(0, line.length)
                    val localEnd = (tokens.getOrNull(index + 1)?.offset ?: line.length).coerceIn(localStart, line.length)
                    if (localEnd > localStart) {
                        editable.setSpan(ForegroundColorSpan(colorFor(token.type)), lineStart + localStart,
                            lineStart + localEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                if (lineEnd >= regionEnd) break
                lineStart = lineEnd + 1
            }
        } finally {
            internalEdit = false
        }
    }

    private fun colorFor(type: TokenType): Int = when (type) {
        TokenType.KEYWORD -> if (darkTheme) Color.rgb(126, 231, 135) else Color.rgb(207, 34, 46)
        TokenType.TYPE -> if (darkTheme) Color.rgb(121, 192, 255) else Color.rgb(5, 80, 174)
        TokenType.COMMENT -> if (darkTheme) Color.rgb(139, 148, 158) else Color.rgb(110, 119, 129)
        TokenType.STRING, TokenType.NUMBER, TokenType.ATTR_VALUE -> if (darkTheme) Color.rgb(255, 166, 87) else Color.rgb(10, 48, 105)
        TokenType.OPERATOR, TokenType.PUNCTUATION -> if (darkTheme) Color.rgb(255, 123, 114) else Color.rgb(207, 34, 46)
        TokenType.FUNCTION -> if (darkTheme) Color.rgb(210, 168, 255) else Color.rgb(130, 80, 223)
        TokenType.ANNOTATION, TokenType.PREPROCESSOR -> if (darkTheme) Color.rgb(255, 166, 87) else Color.rgb(5, 80, 174)
        TokenType.TAG -> if (darkTheme) Color.rgb(126, 231, 135) else Color.rgb(17, 99, 41)
        TokenType.ATTR -> if (darkTheme) Color.rgb(121, 192, 255) else Color.rgb(5, 80, 174)
        TokenType.NORMAL, TokenType.IDENTIFIER -> if (darkTheme) Color.rgb(201, 209, 217) else Color.rgb(36, 41, 47)
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()
    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
