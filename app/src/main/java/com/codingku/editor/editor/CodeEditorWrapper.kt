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
    onTextChanged: (String) -> Unit,
    onReady: (CodeEditorController) -> Unit,
    modifier: Modifier = Modifier
) {
    val onTextChangedRef = remember { mutableStateOf(onTextChanged) }
    onTextChangedRef.value = onTextChanged
    val settings = remember(filePath) { mutableListOf(fontSizeSp, if (darkTheme) 1 else 0, language.id) }

    key(filePath) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                CodeEditorView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp.toFloat())
                    setLanguage(language)
                    setDarkTheme(darkTheme)
                    setText(initialContent)
                    setOnContentChanged { onTextChangedRef.value(it) }
                    onReady(CodeEditorController(this))
                }
            },
            update = { editor ->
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
    private var internalEdit = false
    private var onContentChanged: ((String) -> Unit)? = null
    private val undoHistory = ArrayDeque<String>()
    private val redoHistory = ArrayDeque<String>()
    private var lastSnapshot = ""
    private var applyingHistory = false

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
        includeFontPadding = false

        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(editable: Editable?) {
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
                applySyntaxColors(editable)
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
        canvas.drawRect(0f, scrollY.toFloat(), gutterWidth.toFloat(),
            (scrollY + height).toFloat(), gutterPaint)
        val layout = layout
        if (layout != null) {
            val activeLine = try { layout.getLineForOffset(selectionStart.coerceAtLeast(0)) } catch (_: Exception) { -1 }
            val first = layout.getLineForVertical(scrollY)
            val last = layout.getLineForVertical(scrollY + height).coerceAtMost(layout.lineCount - 1)
            for (line in first..last) {
                val top = layout.getLineTop(line).toFloat()
                val bottom = layout.getLineBottom(line).toFloat()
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

    private fun applySyntaxColors(editable: Editable?) {
        if (editable == null) return
        internalEdit = true
        val spans = editable.getSpans(0, editable.length, ForegroundColorSpan::class.java)
        spans.forEach { editable.removeSpan(it) }
        val source = editable.toString()
        var offset = 0
        source.split('\n').forEach { line ->
            val tokens = SyntaxHighlighter.tokenize(line, language)
            tokens.forEachIndexed { index, token ->
                val localStart = token.offset.coerceIn(0, line.length)
                val localEnd = (tokens.getOrNull(index + 1)?.offset ?: line.length).coerceIn(localStart, line.length)
                if (localEnd > localStart) {
                    editable.setSpan(ForegroundColorSpan(colorFor(token.type)), offset + localStart,
                        offset + localEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            offset += line.length + 1
        }
        internalEdit = false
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
