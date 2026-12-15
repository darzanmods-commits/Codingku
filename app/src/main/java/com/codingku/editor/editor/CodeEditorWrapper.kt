package com.codingku.editor.editor

import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * Adaptive dark/light color scheme for the Sora editor.
 */
class CodingkuColorScheme(private val dark: Boolean) : EditorColorScheme() {
    override fun applyDefault() {
        super.applyDefault()
        if (dark) {
            setColor(WHOLE_BACKGROUND, 0xFF0E1117.toInt())
            setColor(LINE_NUMBER_BACKGROUND, 0xFF0E1117.toInt())
            setColor(LINE_NUMBER, 0xFF5A6373.toInt())
            setColor(LINE_NUMBER_CURRENT, 0xFF8B949E.toInt())
            setColor(TEXT_NORMAL, 0xFFC9D1D9.toInt())
            setColor(CURRENT_LINE, 0xFF161B22.toInt())
            setColor(SELECTED_TEXT_BACKGROUND, 0xFF264F78.toInt())
            setColor(KEYWORD, 0xFF7EE787.toInt())
            setColor(IDENTIFIER_VAR, 0xFF79C0FF.toInt())
            setColor(IDENTIFIER_NAME, 0xFFC9D1D9.toInt())
            setColor(COMMENT, 0xFF8B949E.toInt())
            setColor(LITERAL, 0xFFFFA657.toInt())
            setColor(OPERATOR, 0xFFFF7B72.toInt())
            setColor(FUNCTION_NAME, 0xFFD2A8FF.toInt())
            setColor(ANNOTATION, 0xFFFFA657.toInt())
            setColor(HTML_TAG, 0xFF7EE787.toInt())
            setColor(ATTRIBUTE_NAME, 0xFF79C0FF.toInt())
            setColor(ATTRIBUTE_VALUE, 0xFFFFA657.toInt())
        } else {
            setColor(WHOLE_BACKGROUND, 0xFFFCFCFD.toInt())
            setColor(LINE_NUMBER_BACKGROUND, 0xFFFCFCFD.toInt())
            setColor(LINE_NUMBER, 0xFF9AA0A6.toInt())
            setColor(LINE_NUMBER_CURRENT, 0xFF24292F.toInt())
            setColor(TEXT_NORMAL, 0xFF24292F.toInt())
            setColor(CURRENT_LINE, 0xFFF0F3F6.toInt())
            setColor(SELECTED_TEXT_BACKGROUND, 0xFFADD6FF.toInt())
            setColor(KEYWORD, 0xFFCF222E.toInt())
            setColor(IDENTIFIER_VAR, 0xFF0550AE.toInt())
            setColor(IDENTIFIER_NAME, 0xFF24292F.toInt())
            setColor(COMMENT, 0xFF6E7781.toInt())
            setColor(LITERAL, 0xFF0A3069.toInt())
            setColor(OPERATOR, 0xFFCF222E.toInt())
            setColor(FUNCTION_NAME, 0xFF8250DF.toInt())
            setColor(ANNOTATION, 0xFF0550AE.toInt())
            setColor(HTML_TAG, 0xFF116329.toInt())
            setColor(ATTRIBUTE_NAME, 0xFF0550AE.toInt())
            setColor(ATTRIBUTE_VALUE, 0xFF0A3069.toInt())
        }
    }
}

/**
 * Small controller exposed to Compose so the toolbar can drive the underlying [CodeEditor]
 * (undo / redo / programmatic text) without holding a direct reference to the Android view.
 */
class CodeEditorController(val editor: CodeEditor) {
    fun undo() = editor.undo()
    fun redo() = editor.redo()
    fun getText(): String = editor.text.toString()
    fun setText(text: String) = editor.setText(text)
}

/**
 * Compose host that owns a single [CodeEditor] instance.
 *
 * The editor is recreated whenever [filePath] changes (each open file gets a fresh editor with its
 * own undo stack), while theme / font size / language changes are applied in place to avoid
 * disturbing the user's editing session.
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
    val cbRef = remember { mutableStateOf<((String) -> Unit)?>(null) }
    cbRef.value = onTextChanged

    // Tracks the last applied dynamic settings so we only touch the editor when something changed.
    val applied = remember(filePath) { mutableListOf<Any>(fontSizeSp, darkTheme, language.id) }

    key(filePath) {
        AndroidView(
        modifier = modifier,
        factory = { context ->
            val editor = CodeEditor(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setTypefaceText(Typeface.MONOSPACE)
                setTextSize(fontSizeSp.toFloat())
                setText(initialContent)
                setEditorLanguage(CodeLanguage(language))
                colorScheme = CodingkuColorScheme(darkTheme)
                setLineNumberEnabled(true)
                setHighlightCurrentLine(true)
                setPinLineNumber(true)
                isVerticalScrollBarEnabled = true
            }
            editor.subscribeEvent(ContentChangeEvent::class.java) { _, _ ->
                cbRef.value?.invoke(editor.text.toString())
            }
            onReady(CodeEditorController(editor))
            editor
        },
        update = { editor ->
            if (applied[0] != fontSizeSp) {
                editor.setTextSize(fontSizeSp.toFloat())
                applied[0] = fontSizeSp
            }
            if (applied[1] != darkTheme) {
                editor.colorScheme = CodingkuColorScheme(darkTheme)
                applied[1] = darkTheme
            }
            if (applied[2] != language.id) {
                editor.setEditorLanguage(CodeLanguage(language))
                applied[2] = language.id
            }
        }
        )
    }
}
