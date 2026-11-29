package com.honesty.docs.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.honesty.docs.data.DocumentView

/** One hit in the document, with the paragraph it lives in. */
data class FindHit(val path: String, val index: Int, val preview: String, val text: String)

/**
 * Find in document: search the text of every paragraph, show the matches in place, and jump to
 * one. This is the app's own search over the open document — no round-trip to the core.
 */
@Composable
fun FindPanel(
    document: DocumentView,
    onJump: (FindHit) -> Unit,
    onReplace: (FindHit, String, String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var showReplace by remember { mutableStateOf(false) }
    val hits = remember(query, document) {
        if (query.isBlank()) emptyList()
        else document.paragraphs.mapNotNull { p ->
            val idx = p.text().indexOf(query, ignoreCase = true)
            if (idx < 0) null
            else {
                val from = (idx - 32).coerceAtLeast(0)
                val to = (idx + query.length + 48).coerceAtMost(p.text().length)
                FindHit(p.path, idx, p.text().substring(from, to), p.text())
            }
        }
    }

    PanelScaffold(title = "Find") {
        Column(Modifier.padding(bottom = 8.dp)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(11.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.height(18.dp))
                    Spacer(Modifier.padding(end = 8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Find text", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            inner()
                        },
                    )
                }
                TextButton(onClick = { showReplace = !showReplace }) { Text("Replace") }
            }
            if (showReplace) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = replace,
                        onValueChange = { replace = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(11.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            if (replace.isEmpty()) Text("Replace with", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            inner()
                        },
                    )
                    TextButton(onClick = { hits.firstOrNull()?.let { onReplace(it, query, replace) } }) { Text("Replace all") }
                }
            }
            Text(
                when {
                    query.isBlank() -> "Search the whole document"
                    hits.isEmpty() -> "No matches"
                    hits.size == 1 -> "1 match"
                    else -> "${hits.size} matches"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            Column {
                hits.take(40).forEach { hit ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onJump(hit) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            highlight(hit, query),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** The hit's line with its match in bold. */
internal fun highlight(hit: FindHit, query: String) = buildAnnotatedString {
    val found = hit.text.indexOf(query, hit.index.coerceAtLeast(0), ignoreCase = true)
    val start = if (found < 0) hit.text.indexOf(query, ignoreCase = true) else found
    if (start < 0) {
        append(hit.text.take(120))
        return@buildAnnotatedString
    }
    val from = (start - 24).coerceAtLeast(0)
    val to = (start + query.length + 60).coerceAtMost(hit.text.length)
    append(if (from > 0) "…" else "")
    append(hit.text.substring(from, start))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = androidx.compose.ui.graphics.Color(0xFFFFE082))) {
        append(hit.text.substring(start, (start + query.length).coerceAtMost(hit.text.length)))
    }
    append(hit.text.substring((start + query.length).coerceAtMost(hit.text.length), to))
    append(if (to < hit.text.length) "…" else "")
}

/** Rewrite a paragraph's items to carry `text`, keeping each character's formatting in order. */
internal fun retext(items: List<com.honesty.docs.data.Item>, text: String): List<com.honesty.docs.data.Item> {
    if (items.isEmpty()) return listOf(com.honesty.docs.data.Item(text))
    // Keep every run's formatting and give it its share of the new text in order.
    val out = ArrayList<com.honesty.docs.data.Item>()
    var at = 0
    for (item in items) {
        val take = item.text.length.coerceAtMost(text.length - at)
        if (take <= 0) continue
        out += item.copy(text = text.substring(at, at + take))
        at += take
    }
    if (at < text.length) {
        out += items.last().copy(text = text.substring(at))
    }
    return out.ifEmpty { listOf(com.honesty.docs.data.Item(text)) }
}
