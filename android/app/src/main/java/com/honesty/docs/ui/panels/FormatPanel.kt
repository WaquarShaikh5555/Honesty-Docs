package com.honesty.docs.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HighlightAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.data.Block
import com.honesty.docs.data.Item
import com.honesty.docs.data.Session
import com.honesty.docs.ui.editor.CaretInfo
import com.honesty.docs.ui.editor.applyPatch
import com.honesty.docs.ui.theme.InterFamily
import com.honesty.docs.ui.theme.MonoFamily
import com.honesty.docs.ui.theme.SansFamily
import com.honesty.docs.ui.theme.SerifFamily
import org.json.JSONObject

/** The document's own faces, offered by the Font row. */
val DOC_FONTS: List<Pair<String, FontFamily>> = listOf(
    "Source Serif 4" to SerifFamily,
    "Source Sans 3" to SansFamily,
    "Inter" to InterFamily,
    "JetBrains Mono" to MonoFamily,
)

/** The sizes the size row offers (points). */
val DOC_SIZES: List<Float> = listOf(8f, 9f, 10f, 11f, 12f, 14f, 16f, 18f, 20f, 24f, 28f, 32f, 40f, 48f)

/** Word's 16 highlight colours. */
val HIGHLIGHTS: List<String> = listOf(
    "#ffff00", "#00ff00", "#00ffff", "#ff00ff", "#0000ff", "#ff0000", "#000080", "#008080",
    "#008000", "#800080", "#800000", "#808000", "#808080", "#c0c0c0", "#000000", "#ffffff",
)

/** The theme colours the text swatches offer. */
val TEXT_COLORS: List<String> = listOf(
    "#000000", "#434343", "#666666", "#999999", "#b7b7b7", "#ffffff",
    "#980000", "#ff0000", "#ff9900", "#ffff00", "#00ff00", "#00ffff",
    "#4a86e8", "#0000ff", "#9900ff", "#ff00ff",
    "#1f3a5f", "#0f4761", "#385723", "#833c0b",
)

/**
 * The Format panel: character formatting for the selection (or, with no selection, for the
 * next text typed at the caret). Every change also repaints the paragraph optimistically, so
 * the page answers instantly while the core records the same change.
 */
@Composable
fun FormatPanel(
    session: Session,
    document: com.honesty.docs.data.DocumentView,
    caret: CaretInfo,
    onDirty: () -> Unit,
) {
    val paragraph = document.paragraph(caret.path)
    val activeItems: List<Item> = remember(paragraph, caret) {
        paragraph?.let { p ->
            val a = minOf(caret.start, caret.end)
            val b = maxOf(caret.start, caret.end)
            if (a == b) p.items.take(1) else selectionOf(p, a, b)
        } ?: emptyList()
    }
    val first = activeItems.firstOrNull() ?: Item("")
    var showColor by remember { mutableStateOf(false) }
    var showHighlight by remember { mutableStateOf(false) }

    fun patch(json: JSONObject) {
        val p = paragraph ?: return
        val a = minOf(caret.start, caret.end)
        val b = maxOf(caret.start, caret.end)
        if (a == b) {
            session.format(p.path, caret.offset, p.path, caret.offset, json)
            return
        }
        session.format(p.path, a, p.path, b, json)
        val items = p.items.map {
            val start = p.items.takeWhile { i -> i !== it }.sumOf { i -> i.text.length }
            val end = start + it.text.length
            if (end <= a || start >= b) it
            else {
                val from = maxOf(a, start) - start
                val to = minOf(b, end) - start
                applyPatch(it, json)
            }
        }
        // Rebuild with the patch applied to the overlapped runs.
        var at = 0
        val updated = ArrayList<Item>()
        for (item in p.items) {
            val start = at
            val end = at + item.text.length
            at = end
            if (end <= a || start >= b) {
                updated += item
                continue
            }
            val from = maxOf(a, start) - start
            val to = minOf(b, end) - start
            if (from > 0) updated += item.copy(text = item.text.substring(0, from))
            updated += applyPatch(item.copy(text = item.text.substring(from, to)), json)
            if (to < item.text.length) updated += item.copy(text = item.text.substring(to))
        }
        session.setItems(p.path, updated, null)
        session.setDirty(true)
    }

    PanelScaffold(title = "Format") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            // Bold · italic · underline · strike · super · sub
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                ToggleSquare("Bold", first.bold, MaterialTheme.colorScheme.onSurface) { bold: Boolean -> patch(JSONObject().put("b", bold)) }
                Spacer(Modifier.width(8.dp))
                ToggleSquare("Italic", first.italic, MaterialTheme.colorScheme.onSurface) { on: Boolean -> patch(JSONObject().put("i", on)) }
                Spacer(Modifier.width(8.dp))
                ToggleSquare("Underline", first.underline, MaterialTheme.colorScheme.onSurface) { on ->
                    patch(JSONObject().put("u", on))
                }
                Spacer(Modifier.width(8.dp))
                ToggleSquare("Strike", first.strike, MaterialTheme.colorScheme.onSurface) { on -> patch(JSONObject().put("st", on)) }
                Spacer(Modifier.width(8.dp))
                ToggleSquare("Superscript", first.vertAlign == "sup", MaterialTheme.colorScheme.onSurface) { on ->
                    patch(JSONObject().put("va", if (on) "sup" else "base"))
                }
                Spacer(Modifier.width(8.dp))
                ToggleSquare("Subscript", first.vertAlign == "sub", MaterialTheme.colorScheme.onSurface) { on ->
                    patch(JSONObject().put("va", if (on) "sub" else "base"))
                }
            }
            Spacer(Modifier.height(12.dp))

            GroupLabel("Font")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DOC_FONTS) { (name, family) ->
                    Chip(name, selected = first.font == name) { patch(JSONObject().put("font", name)) }
                }
            }
            Spacer(Modifier.height(12.dp))

            GroupLabel("Size")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DOC_SIZES) { size ->
                    Chip(fmtSize(size), selected = kotlin.math.abs(first.size - size) < 0.4f) {
                        patch(JSONObject().put("size", size.toDouble()))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallAction("Text color", Icons.Rounded.FormatColorText, swatch = parse(first.color)) { showColor = !showColor }
                Spacer(Modifier.width(10.dp))
                SmallAction("Highlight", Icons.Rounded.HighlightAlt, swatch = first.highlight?.let { parse(it) }) {
                    showHighlight = !showHighlight
                }
                Spacer(Modifier.width(10.dp))
                SmallAction("Remove highlight", Icons.Rounded.HighlightAlt, swatch = null) {
                    patch(JSONObject().put("hl", JSONObject.NULL))
                }
            }
            if (showColor) {
                Spacer(Modifier.height(8.dp))
                SwatchGrid(TEXT_COLORS) { hex ->
                    patch(JSONObject().put("color", hex))
                    showColor = false
                }
            }
            if (showHighlight) {
                Spacer(Modifier.height(8.dp))
                SwatchGrid(HIGHLIGHTS) { hex ->
                    patch(JSONObject().put("hl", hex))
                    showHighlight = false
                }
            }
        }
    }
}

@Composable
internal fun selectionOf(block: Block, a: Int, b: Int): List<Item> {
    var at = 0
    val out = ArrayList<Item>()
    for (item in block.items) {
        val start = at
        val end = at + item.text.length
        at = end
        if (end <= a || start >= b) continue
        val from = maxOf(a, start) - start
        val to = minOf(b, end) - start
        if (from < to) out += item.copy(text = item.text.substring(from, to))
    }
    return out
}

internal fun fmtSize(size: Float): String = if (size == size.toInt().toFloat()) size.toInt().toString() else size.toString()

internal fun parse(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Gray)

/** The shared header of every panel: a title, a rule and a close affordance. */
@Composable
internal fun PanelScaffold(title: String, onClose: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (onClose != null) {
                    androidx.compose.material3.TextButton(onClick = onClose) { Text("Done") }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            content()
        }
    }
}

@Composable
internal fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
    )
}

@Composable
internal fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxLines = 1,
        )
    }
}

/** A square toggle that draws its own glyph, so bold looks bold and italic leans. */
@Composable
internal fun ToggleSquare(label: String, selected: Boolean, tint: Color, onToggle: (Boolean) -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable { onToggle(!selected) },
        contentAlignment = Alignment.Center,
    ) {
        when (label) {
            "Bold" -> Text("B", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = tint)
            "Italic" -> Text("I", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = tint, modifier = Modifier.padding(end = 3.dp))
            "Underline" -> Text("U", fontSize = 17.sp, color = tint, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
            "Strike" -> Text("S", fontSize = 17.sp, color = tint, textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
            "Superscript" -> Text("x²", fontSize = 13.sp, color = tint)
            "Subscript" -> Text("x₂", fontSize = 13.sp, color = tint)
            else -> Text(label.take(1), fontSize = 15.sp, color = tint)
        }
    }
}

@Composable
internal fun SmallAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, swatch: Color?, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
            if (swatch != null) {
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(12.dp).clip(CircleShape).background(swatch).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape))
            }
        }
    }
}

@Composable
internal fun SwatchGrid(colors: List<String>, onPick: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp)) {
        colors.chunked(10).forEach { row ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { hex ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(parse(hex))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                            .clickable { onPick(hex) },
                    )
                }
            }
        }
    }
}
