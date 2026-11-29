package com.honesty.docs.ui.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.data.Session
import com.honesty.docs.ui.editor.CaretInfo
import com.honesty.docs.ui.theme.SansFamily
import com.honesty.docs.ui.theme.SerifFamily
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

/** The styles the panel offers, in gallery order. */
val DOC_STYLES: List<Pair<String, String>> = listOf(
    "Normal" to "Body",
    "Title" to "Title",
    "Subtitle" to "Subtitle",
    "Heading1" to "Heading 1",
    "Heading2" to "Heading 2",
    "Heading3" to "Heading 3",
    "Quote" to "Quote",
    "Caption" to "Caption",
)

/**
 * The Paragraph panel: style, alignment, indents, spacing and lists for the caret's paragraph
 * (or for every paragraph a selection touches).
 */
@Composable
fun ParagraphPanel(
    session: Session,
    document: com.honesty.docs.data.DocumentView,
    caret: CaretInfo,
) {
    val paragraph = document.paragraph(caret.path) ?: return
    val format = paragraph.format
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    fun para(json: JSONObject) {
        scope.launch { session.formatParagraphs(listOf(paragraph.path), json) }
        session.setDirty(true)
    }

    PanelScaffold(title = "Paragraph") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            GroupLabel("Style")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DOC_STYLES) { (id, label) ->
                    StyleChip(id, label, selected = format.style == id) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        scope.launch { session.applyStyle(listOf(paragraph.path), id) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            GroupLabel("Alignment")
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlignButton(Icons.Rounded.FormatAlignLeft, format.align == "left") { para(JSONObject().put("a", "left")) }
                AlignButton(Icons.Rounded.FormatAlignCenter, format.align == "center") { para(JSONObject().put("a", "center")) }
                AlignButton(Icons.Rounded.FormatAlignRight, format.align == "right") { para(JSONObject().put("a", "right")) }
                AlignButton(Icons.Rounded.FormatAlignJustify, format.align == "justify") { para(JSONObject().put("a", "justify")) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { para(JSONObject().put("li", (format.indentLeft - 18f).coerceAtLeast(0f).toDouble())) }) {
                    Icon(Icons.Rounded.FormatIndentDecrease, contentDescription = "Decrease indent")
                }
                IconButton(onClick = { para(JSONObject().put("li", (format.indentLeft + 18f).toDouble())) }) {
                    Icon(Icons.Rounded.FormatIndentIncrease, contentDescription = "Increase indent")
                }
            }
            Spacer(Modifier.height(8.dp))

            GroupLabel("Lists")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LIST_KINDS) { (kind, label) ->
                    val active = format.list?.kind == kind
                    FilterChip(
                        selected = active,
                        onClick = {
                            scope.launch {
                                session.applyList(listOf(paragraph.path), if (active) null else kind, format.list?.level ?: 0, format.list?.num ?: 0)
                            }
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { scope.launch { session.applyList(listOf(paragraph.path), null, 0, 0) } }) { Text("No list") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    // Tab on a list item: one level in.
                    scope.launch { session.applyList(listOf(paragraph.path), format.list?.kind ?: "bullet", ((format.list?.level ?: 0) + 1).coerceAtMost(8), format.list?.num ?: 0) }
                }) { Text("Level in") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    scope.launch { session.applyList(listOf(paragraph.path), format.list?.kind ?: "bullet", ((format.list?.level ?: 0) - 1).coerceAtLeast(0), format.list?.num ?: 0) }
                }) { Text("Level out") }
            }
            Spacer(Modifier.height(14.dp))

            GroupLabel("Spacing before (${format.spaceBefore.roundToInt()} pt)")
            Slider(
                value = format.spaceBefore.coerceIn(0f, 72f),
                onValueChange = { para(JSONObject().put("sb", it.toDouble())) },
                valueRange = 0f..72f,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            GroupLabel("Spacing after (${format.spaceAfter.roundToInt()} pt)")
            Slider(
                value = format.spaceAfter.coerceIn(0f, 72f),
                onValueChange = { para(JSONObject().put("sa", it.toDouble())) },
                valueRange = 0f..72f,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            GroupLabel("Line spacing (${fmtSize(format.lineSpacing)}×)")
            Slider(
                value = format.lineSpacing.coerceIn(0.8f, 3f),
                onValueChange = { para(JSONObject().put("ls", it.toDouble())) },
                valueRange = 0.8f..3f,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundToggle("Page break before", format.pageBreakBefore) { para(JSONObject().put("break", it)) }
                RoundToggle("Keep with next", format.keepNext) { para(JSONObject().put("keep", it)) }
            }
        }
    }
}

/** The list kinds the panel offers. */
val LIST_KINDS: List<Pair<String, String>> = listOf(
    "bullet" to "• Bullets",
    "decimal" to "1. Numbers",
    "lowerLetter" to "a. Letters",
    "upperLetter" to "A. CAPITALS",
    "lowerRoman" to "i. Roman",
    "legal" to "1.1 Legal",
)

@Composable
private fun StyleChip(id: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val family = when {
        id.startsWith("Heading") || id == "Title" -> SerifFamily
        id == "Caption" -> SansFamily
        else -> SerifFamily
    }
    val size = when (id) {
        "Title" -> 20
        "Heading1" -> 18
        "Heading2" -> 16
        "Heading3" -> 15
        "Subtitle" -> 14
        else -> 16
    }
    androidx.compose.material3.Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            label,
            fontFamily = family,
            fontSize = size.sp,
            fontWeight = if (id.startsWith("Heading") || id == "Title") androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun AlignButton(icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        androidx.compose.foundation.layout.Box(Modifier.padding(10.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.width(20.dp).height(20.dp))
        }
    }
}

@Composable
private fun RoundToggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(selected = on, onClick = { onChange(!on) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
}
