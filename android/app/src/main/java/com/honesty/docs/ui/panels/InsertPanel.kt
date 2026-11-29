package com.honesty.docs.ui.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PageBreak
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honesty.docs.data.Session
import com.honesty.docs.data.DocumentView
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * The Insert panel: the things that are not typing — a table, a page break, a horizontal rule,
 * a block quote, a picture, a link, the date.
 */
@Composable
fun InsertPanel(
    session: Session,
    document: DocumentView,
    caretPath: String,
    onPickImage: () -> Unit,
    onInsertLink: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var rows by remember { mutableIntStateOf(3) }
    var cols by remember { mutableIntStateOf(3) }
    var showGrid by remember { mutableStateOf(false) }
    val index = document.blocks.indexOfFirst { it.path == caretPath }.let { if (it < 0) document.blocks.size else it + 1 }

    PanelScaffold(title = "Insert") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            InsertRow(Icons.Rounded.TableChart, "Table", "Rows and columns of cells") { showGrid = !showGrid }
            if (showGrid) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("Rows: $rows", style = MaterialTheme.typography.labelSmall)
                    Slider(value = rows.toFloat(), onValueChange = { rows = it.roundToInt().coerceIn(1, 12) }, valueRange = 1f..12f, steps = 10)
                    Text("Columns: $cols", style = MaterialTheme.typography.labelSmall)
                    Slider(value = cols.toFloat(), onValueChange = { cols = it.roundToInt().coerceIn(1, 8) }, valueRange = 1f..8f, steps = 6)
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                            scope.launch {
                                session.insertTable(index, rows, cols)
                                showGrid = false
                            }
                        },
                    ) {
                        Text(
                            "Insert ${rows}×${cols} table",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            InsertRow(Icons.Rounded.PageBreak, "Page break", "Start the next paragraph on a new page") {
                scope.launch {
                    val path = session.insertParagraph(caretPath)
                    if (path != null) session.formatParagraphs(listOf(path), JSONObject().put("break", true))
                }
            }
            InsertRow(Icons.Rounded.HorizontalRule, "Horizontal rule", "A thin line across the page") {
                scope.launch {
                    val path = session.insertParagraph(caretPath, text = "────────────")
                    if (path != null) session.formatParagraphs(listOf(path), JSONObject().put("a", "center"))
                }
            }
            InsertRow(Icons.Rounded.TextFields, "Block quote", "An indented quotation") {
                scope.launch {
                    val path = session.insertParagraph(caretPath, style = "Quote")
                    if (path != null) session.formatParagraphs(listOf(path), JSONObject().put("li", 24.0).put("ri", 24.0))
                }
            }
            InsertRow(Icons.Rounded.Image, "Picture", "From the photo library") { onPickImage() }
            InsertRow(Icons.Rounded.Link, "Link", "A tappable web address") { onInsertLink() }
            InsertRow(Icons.Rounded.Add, "Today's date", java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(java.util.Date())) {
                scope.launch { session.insertParagraph(caretPath, text = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date())) }
            }
        }
    }
}

@Composable
private fun InsertRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp)) {
            androidx.compose.foundation.layout.Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
