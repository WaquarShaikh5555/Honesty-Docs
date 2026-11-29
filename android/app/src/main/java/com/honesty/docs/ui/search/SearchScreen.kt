package com.honesty.docs.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.honesty.docs.data.Session
import com.honesty.docs.ui.theme.ScreenPadding
import com.honesty.docs.ui.theme.SerifFamily

/**
 * Search inside the open document: every paragraph with a match, in place, with the match in
 * bold. Tapping a hit returns to the page at that paragraph.
 */
@Composable
fun SearchScreen(session: Session, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val state by session.state.collectAsStateWithLifecycle()
    val doc = state.document
    var query by remember { mutableStateOf("") }
    val hits = remember(query, doc) {
        if (query.isBlank()) emptyList()
        else doc.paragraphs.filter { it.text().contains(query, ignoreCase = true) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Row(
                    Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text("Search this document", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.width(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.width(16.dp))
                        }
                    }
                }
            }
        },
    ) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner)) {
            if (query.isNotBlank()) {
                item {
                    Text(
                        if (hits.isEmpty()) "No matches" else "${hits.size} paragraphs match",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(ScreenPadding),
                    )
                }
            }
            items(hits) { p ->
                val text = p.text()
                val at = text.indexOf(query, ignoreCase = true).coerceAtLeast(0)
                val from = (at - 40).coerceAtLeast(0)
                val to = (at + query.length + 120).coerceAtMost(text.length)
                Column(
                    Modifier.fillMaxWidth().clickable { onOpen(p.path) }.padding(horizontal = ScreenPadding, vertical = 10.dp),
                ) {
                    Text(
                        buildAnnotatedString {
                            if (from > 0) append("…")
                            append(text.substring(from, at))
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = androidx.compose.ui.graphics.Color(0xFFFFE082))) {
                                append(text.substring(at, (at + query.length).coerceAtMost(text.length)))
                            }
                            append(text.substring((at + query.length).coerceAtMost(text.length), to))
                            if (to < text.length) append("…")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        p.format.style,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (query.isBlank()) {
                item {
                    Column(Modifier.padding(ScreenPadding)) {
                        Text("Find a word", fontFamily = SerifFamily, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Type to search every paragraph of “${doc.title.ifBlank { "Untitled" }}”.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
