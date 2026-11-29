package com.honesty.docs.ui.editor

import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.Spannable
import android.text.Spanned
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikeThroughSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.widget.EditText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.viewinterop.AndroidView
import com.honesty.docs.data.Block
import com.honesty.docs.data.Item
import com.honesty.docs.data.ParaFormat
import com.honesty.docs.ui.theme.LocalTextScale
import com.honesty.docs.ui.theme.MonoFamily
import com.honesty.docs.ui.theme.PageColors
import com.honesty.docs.ui.theme.SansFamily
import com.honesty.docs.ui.theme.SerifFamily

/** Where the caret is: the paragraph's path and its two offsets (UTF-16, as Android counts). */
data class CaretInfo(val path: String, val start: Int, val end: Int) {
    val hasSelection: Boolean get() = start != end
    val offset: Int get() = if (start == end) start else minOf(start, end)
}

/** The body size of a paragraph: a heading's size, a title's, or the document's own. */
internal fun bodySize(format: ParaFormat, scale: Float, basePointSize: Float): Float {
    val base = when (format.heading) {
        1 -> 24f
        2 -> 19f
        3 -> 16f
        4 -> 14f
        5 -> 13f
        6 -> 12f
        else -> when (format.style) {
            "Title" -> 30f
            "Subtitle" -> 16f
            "Quote" -> basePointSize + 1f
            else -> basePointSize
        }
    }
    return base * scale
}

/** The bundled family a documented font name draws with. */
internal fun familyFor(font: String): FontFamily = when {
    font.contains("Mono", true) || font.contains("Courier", true) -> MonoFamily
    font.contains("Inter", true) || font.contains("Arial", true) ||
        font.contains("Helvetica", true) || font.contains("Verdana", true) -> SansFamily
    else -> SerifFamily
}

private fun typefaceFor(font: String, bold: Boolean, italic: Boolean): Typeface {
    val base = when (familyFor(font)) {
        MonoFamily -> Typeface.MONOSPACE
        SansFamily -> Typeface.SANS_SERIF
        else -> Typeface.SERIF
    }
    return when {
        bold && italic -> Typeface.create(base, Typeface.BOLD_ITALIC)
        bold -> Typeface.create(base, Typeface.BOLD)
        italic -> Typeface.create(base, Typeface.ITALIC)
        else -> Typeface.create(base, Typeface.NORMAL)
    }
}

internal fun parseColor(text: String, fallback: Int): Int = runCatching {
    if (text.isBlank()) return fallback
    Color(android.graphics.Color.parseColor(text)).toArgb()
}.getOrDefault(fallback)

/**
 * One paragraph of the page, as an editable `EditText`.
 *
 * Android's text stack owns the caret, the selection handles, IME composition and touch
 * selection, so each paragraph is a real text view. Its characters carry the document's
 * formatting as spans; typing turns the spans back into formatted items for the core.
 */
@Composable
fun ParagraphView(
    block: Block,
    colors: PageColors,
    readOnly: Boolean,
    autoFocus: Boolean,
    onFocusPath: (String) -> Unit,
    onText: (List<Item>, String) -> Unit,
    onEnter: (Int) -> Unit,
    onBackspaceAtStart: () -> Unit,
    onSelection: (CaretInfo) -> Unit,
    onLink: (String) -> Unit,
    onReady: (EditText) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scale = LocalTextScale.current
    val currentItems by rememberUpdatedState(block.items)
    val textHandler by rememberUpdatedState(onText)
    val selectionHandler by rememberUpdatedState(onSelection)

    val view = remember(block.path) { ParagraphField(context) }

    DisposableEffect(block.path) {
        view.path = block.path
        view.onCaret = { start, end -> selectionHandler(CaretInfo(block.path, start, end)) }
        view.onEnterKey = onEnter
        view.onDeleteAtStart = onBackspaceAtStart
        view.onLinkTap = onLink
        view.onFocus = { onFocusPath(block.path) }
        val watcher = object : MarkingWatcher() {
            override fun afterTextChanged(s: Editable?) {
                if (mine || s == null) return
                val pxToPoint = 1f / (view.context.resources.displayMetrics.scaledDensity * scale)
                textHandler(itemsOf(s, view.base, view.defaultTextColor, pxToPoint), s.toString())
            }
        }
        view.watcher = watcher
        view.addTextChangedListener(watcher)
        onReady(view)
        onDispose { view.removeTextChangedListener(watcher) }
    }

    // Rebuild only when the document changed underneath the field.
    DisposableEffect(block.items, block.format, colors.ink, scale) {
        val items = currentItems
        val hadFocus = view.hasFocus()
        val selStart = view.selectionStart.coerceAtLeast(0)
        val selEnd = view.selectionEnd.coerceAtLeast(0)
        view.watcher?.mark()
        if (view.text?.toString() != block.text()) {
            writeBlock(view, block.copy(items = items), colors, scale, readOnly)
            if (hadFocus) {
                val len = view.text?.length ?: 0
                view.setSelection(selStart.coerceAtMost(len), selEnd.coerceAtMost(len))
            }
        } else {
            val sb = SpannableStringBuilder(view.text ?: "")
            applySpans(sb, items, block.format, colors, scale, view.defaultTextColor)
            view.applyParagraph(block.format, colors, scale, readOnly)
            view.setText(sb, android.widget.TextView.BufferType.SPANNABLE)
            if (hadFocus) {
                val len = view.text?.length ?: 0
                view.setSelection(selStart.coerceAtMost(len), selEnd.coerceAtMost(len))
            }
        }
        view.base = baseItem(items)
        view.readOnly = readOnly
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus && !view.hasFocus()) {
            view.requestFocus()
            view.setSelection(view.text?.length ?: 0)
        }
    }

    AndroidView(factory = { view }, modifier = modifier.fillMaxWidth())
}

/** The paragraph's base formatting: the most common item, so unspanned typing inherits it. */
internal fun baseItem(items: List<Item>): Item {
    if (items.isEmpty()) return Item("")
    return items.maxByOrNull { it.text.length } ?: items.first()
}

/**
 * The editable paragraph view: reports Enter and Backspace-at-start (the two keys that change
 * the document's structure rather than one paragraph's text) and forwards selection changes.
 */
internal class ParagraphField(context: Context) : EditText(context) {
    var path: String = ""
    var base: Item = Item("")
    var onCaret: ((Int, Int) -> Unit)? = null
    var onEnterKey: ((Int) -> Unit)? = null
    var onDeleteAtStart: (() -> Unit)? = null
    var onLinkTap: ((String) -> Unit)? = null
    var onFocus: (() -> Unit)? = null
    var watcher: MarkingWatcher? = null
    var readOnly: Boolean = false
    val defaultTextColor: Int get() = currentTextColor

    init {
        setSingleLine(false)
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            breakStrategy = android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY
        }
        includeFontPadding = false
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        onCaret?.invoke(selStart, selEnd)
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        if (focused) onFocus?.invoke()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (readOnly) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (!event.isShiftPressed) {
                        onEnterKey?.invoke(selectionStart.coerceAtLeast(0))
                        return true
                    }
                }
                KeyEvent.KEYCODE_DEL -> {
                    val text = text
                    if ((selectionStart == 0 && selectionEnd == 0) || (text != null && text.isEmpty())) {
                        onDeleteAtStart?.invoke()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun setText(text: CharSequence?, type: BufferType?) {
        super.setText(text, type)
    }

    fun setTextKeepState(text: CharSequence) {
        super.setText(text, BufferType.SPANNABLE)
    }
}

/** A text watcher the screen can silence while it writes a document change into the view. */
internal open class MarkingWatcher : TextWatcher {
    var mine = false
    fun mark() {
        mine = true
    }
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
    override fun afterTextChanged(s: Editable?) = Unit
}

/** Write a whole paragraph (characters and formatting) into a field. */
internal fun writeBlock(view: ParagraphField, block: Block, colors: PageColors, scale: Float, readOnly: Boolean) {
    val sb = SpannableStringBuilder()
    for (item in block.items) sb.append(item.text)
    applySpans(sb, block.items, block.format, colors, scale, colors.ink.toArgb())
    view.applyParagraph(block.format, colors, scale, readOnly)
    view.setText(sb, android.widget.TextView.BufferType.SPANNABLE)
    view.readOnly = readOnly
}

/** Paint the item formatting onto a spannable, so the screen shows the same document. */
internal fun applySpans(
    sb: SpannableStringBuilder,
    items: List<Item>,
    format: ParaFormat,
    colors: PageColors,
    scale: Float,
    ink: Int,
) {
    val base = bodySize(format, scale, 11.5f)
    var at = 0
    for (item in items) {
        val start = at
        val end = at + item.text.length
        at = end
        if (start >= end) continue
        val style = when {
            item.bold && item.italic -> Typeface.BOLD_ITALIC
            item.bold -> Typeface.BOLD
            item.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        if (style != Typeface.NORMAL) {
            sb.setSpan(StyleSpan(style), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        sb.setSpan(
            TextViewFace(typefaceFor(item.font, item.bold, item.italic), (item.size / 11.5f) * base),
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        if (item.underline) sb.setSpan(UnderlineSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (item.strike) sb.setSpan(StrikeThroughSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        when (item.vertAlign) {
            "sup" -> sb.setSpan(SuperscriptSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            "sub" -> sb.setSpan(SubscriptSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val color = parseColor(item.color, ink)
        if (color != ink) sb.setSpan(ForegroundColorSpan(color), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        item.highlight?.let { sb.setSpan(BackgroundColorSpan(parseColor(it, 0xFFFFF176.toInt())), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE) }
        item.link?.let { sb.setSpan(LinkSpan(it), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE) }
    }
}

/** A span carrying both a typeface and a size, so one pass covers font and point size. */
internal class TextViewFace(val face: Typeface, val sizePx: Float) : android.text.style.MetricAffectingSpan() {
    override fun updateMeasureState(paint: android.text.TextPaint) {
        paint.typeface = face
        paint.textSize = sizePx
    }

    override fun updateDrawState(paint: android.text.TextPaint) {
        paint.typeface = face
        paint.textSize = sizePx
    }
}

/** A tappable link inside a paragraph. */
internal class LinkSpan(val url: String) : android.text.style.ClickableSpan() {
    override fun onClick(widget: android.view.View) = Unit
    override fun updateDrawState(ds: android.text.TextPaint) {
        // Links are drawn as the document's text: the page stays quiet, the tap still works.
    }
}

/** Paragraph typography: size, family, alignment, list indent and line spacing. */
internal fun EditText.applyParagraph(format: ParaFormat, colors: PageColors, scale: Float, readOnly: Boolean) {
    val size = bodySize(format, scale, 11.5f) * resources.displayMetrics.scaledDensity
    setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
    typeface = typefaceFor("Source Serif 4", format.heading > 0 || format.style == "Title", false)
    gravity = when (format.align) {
        "center" -> Gravity.CENTER_HORIZONTAL
        "right" -> Gravity.END
        "justify", "distribute" -> Gravity.FILL_HORIZONTAL
        else -> Gravity.START
    }
    setLineSpacing(0f, (format.lineSpacing.coerceIn(0.8f, 3f)) * 1.12f)
    val left = ((format.indentLeft + (format.list?.level ?: 0) * 20f) * resources.displayMetrics.scaledDensity).toInt()
    val right = (format.indentRight * resources.displayMetrics.scaledDensity).toInt()
    setPadding(left, 0, right, 0)
    setTextColor(if (format.style == "Quote") colors.inkSoft.toArgb() else colors.ink.toArgb())
    isFocusable = !readOnly
    isFocusableInTouchMode = !readOnly
    isCursorVisible = !readOnly
}

/**
 * The items behind a spannable: read the spans back into formatted pieces, so a keystroke keeps
 * every character's bold, size, colour and link.
 */
internal fun itemsOf(text: Spanned, base: Item, ink: Int, pxToPoint: Float): List<Item> {
    val n = text.length
    if (n == 0) {
        return listOf(base.copy(text = ""))
    }
    val faces = arrayOfNulls<Pair<Typeface, Float>>(n)
    val bold = BooleanArray(n)
    val italic = BooleanArray(n)
    val underline = BooleanArray(n)
    val strike = BooleanArray(n)
    val vert = arrayOfNulls<String>(n)
    val colors = IntArray(n) { ink }
    val highlights = arrayOfNulls<Int>(n)
    val links = arrayOfNulls<String>(n)

    for (span in text.getSpans(0, n, Any::class.java)) {
        val start = text.getSpanStart(span).coerceAtLeast(0)
        val end = text.getSpanEnd(span).coerceAtMost(n)
        if (start >= end) continue
        when (span) {
            is StyleSpan -> for (i in start until end) {
                bold[i] = span.style == Typeface.BOLD || span.style == Typeface.BOLD_ITALIC
                italic[i] = span.style == Typeface.ITALIC || span.style == Typeface.BOLD_ITALIC
            }
            is TextViewFace -> for (i in start until end) faces[i] = span.face to span.sizePx
            is UnderlineSpan -> for (i in start until end) underline[i] = true
            is StrikeThroughSpan -> for (i in start until end) strike[i] = true
            is SuperscriptSpan -> for (i in start until end) vert[i] = "sup"
            is SubscriptSpan -> for (i in start until end) vert[i] = "sub"
            is ForegroundColorSpan -> for (i in start until end) colors[i] = span.foregroundColor
            is BackgroundColorSpan -> for (i in start until end) highlights[i] = span.backgroundColor
            is LinkSpan -> for (i in start until end) links[i] = span.url
        }
    }

    val out = ArrayList<Item>()
    var runStart = 0
    fun itemFor(i: Int): Item {
        val face = faces[i]
        return base.copy(
            text = "",
            bold = bold[i],
            italic = italic[i],
            underline = underline[i],
            strike = strike[i],
            vertAlign = vert[i] ?: base.vertAlign,
            color = hexColor(colors[i], base.color),
            highlight = highlights[i]?.let { hexColor(it, "#ffff00") },
            link = links[i],
            size = if (face != null) (face.second * pxToPoint).coerceIn(6f, 96f) else base.size,
            font = base.font,
        )
    }
    var current = itemFor(0)
    for (i in 1 until n) {
        val next = itemFor(i)
        if (next != current) {
            out += current.copy(text = text.subSequence(runStart, i).toString())
            runStart = i
            current = next
        }
    }
    out += current.copy(text = text.subSequence(runStart, n).toString())
    return out.filter { it.text.isNotEmpty() }
}

internal fun hexColor(argb: Int, fallback: String): String =
    if (argb == 0) fallback else String.format("#%02x%02x%02x", android.graphics.Color.red(argb), android.graphics.Color.green(argb), android.graphics.Color.blue(argb))

/** A paragraph's face, for the screen's own measuring of a caret's rectangle. */
internal fun faceOf(format: ParaFormat): Typeface = typefaceFor("Source Serif 4", format.heading > 0, false)
