package com.honesty.docs.ui.outline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Toc
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.honesty.docs.data.OutlineEntry
import com.honesty.docs.data.Session
import com.honesty.docs.ui.theme.ScreenPadding
import com.honesty.docs.ui.theme.SerifFamily

/**
 * The outline: the document's headings, indented by level. It is the navigation pane a long
 * document needs on a phone, and the one place the structure of the page is visible at once.
 */
@Composable
fun OutlineScreen(session: Session, onBack: () -> Unit, onJump: (String) -> Unit) {
    val state by session.state.collectAsStateWithLifecycle()
    val doc = state.document
    var entries by remember { mutableStateOf<List<OutlineEntry>>(emptyList()) }

    LaunchedEffect(doc) {
        entries = session.outline().ifEmpty {
            doc.paragraphs
                .filter { it.format.heading > 0 || it.format.style == "Title" }
                .map { OutlineEntry(it.path, if (it.format.style == "Title") 0 else it.format.heading, it.text().trim()) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Column(Modifier.weight(1f)) {
                    Text("Outline", style = MaterialTheme.typography.titleMedium)
                    Text("${entries.size} headings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.Toc, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
            }
        },
    ) { inner ->
        if (entries.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(inner).padding(ScreenPadding)) {
                Spacer(Modifier.height(40.dp))
                Text("No headings yet", fontFamily = SerifFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Give paragraphs a Heading 1, 2 or 3 style from the Paragraph panel and they gather here, in order.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(entries) { entry ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onJump(entry.path) }.padding(horizontal = ScreenPadding, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width((entry.level.coerceIn(0, 5) * 16).dp).height(1.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.text.ifBlank { "(empty heading)" },
                                fontFamily = SerifFamily,
                                fontSize = when (entry.level) {
                                    0 -> 22.sp
                                    1 -> 20.sp
                                    2 -> 18.sp
                                    else -> 16.sp
                                },
                                fontWeight = if (entry.level <= 1) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (entry.level == 0) "Title" else "Heading ${entry.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
