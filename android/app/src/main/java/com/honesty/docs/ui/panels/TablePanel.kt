package com.honesty.docs.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honesty.docs.data.Block
import com.honesty.docs.data.Session
import kotlinx.coroutines.launch

/**
 * The Table panel: the selected table's structure. Rows and columns are added and removed
 * around the tapped cell; header rows and cell shading are one tap each.
 */
@Composable
fun TablePanel(session: Session, table: Block?, cell: Pair<Int, Int>, onPick: () -> Unit) {
    val scope = rememberCoroutineScope()
    var shade by remember { mutableStateOf(false) }

    PanelScaffold(title = if (table == null) "Table" else "Table · ${table.rows.size}×${table.rows.firstOrNull()?.size ?: 0}") {
        if (table == null) {
            Column(Modifier.padding(16.dp)) {
                Text("Tap a table on the page to edit it.", style = MaterialTheme.typography.bodyMedium)
            }
            return@PanelScaffold
        }
        val (row, col) = cell
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            GroupLabel("Row")
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("Above", Icons.Rounded.Add) { scope.launch { session.tableOp(table.path, "rowBefore", row, col) } }
                Action("Below", Icons.Rounded.Add) { scope.launch { session.tableOp(table.path, "rowAfter", row, col) } }
                Action("Delete", Icons.Rounded.Delete) { scope.launch { session.tableOp(table.path, "deleteRow", row, col); onPick() } }
            }
            Spacer(Modifier.height(10.dp))
            GroupLabel("Column")
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("Left", Icons.Rounded.Add) { scope.launch { session.tableOp(table.path, "colBefore", row, col) } }
                Action("Right", Icons.Rounded.Add) { scope.launch { session.tableOp(table.path, "colAfter", row, col) } }
                Action("Delete", Icons.Rounded.Delete) { scope.launch { session.tableOp(table.path, "deleteCol", row, col); onPick() } }
            }
            Spacer(Modifier.height(10.dp))
            GroupLabel("Header")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(10.dp)).clickable {
                    scope.launch { session.tableOp(table.path, "header", 0, 0) }
                },
            ) {
                Text("Mark the first row as a header", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            }
            Spacer(Modifier.height(10.dp))
            GroupLabel("Cell colour")
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Action("Shade cell", Icons.Rounded.FormatColorFill) { shade = !shade }
                Spacer(Modifier.width(8.dp))
                Action("Borders", Icons.Rounded.BorderAll) { scope.launch { session.tableOp(table.path, "borders", row, col) } }
            }
            if (shade) {
                Spacer(Modifier.height(8.dp))
                SwatchGrid(HIGHLIGHTS) { hex ->
                    scope.launch { session.shadeCell(table.path, row, col, hex) }
                    shade = false
                }
                TextButtonRow("No fill") { scope.launch { session.shadeCell(table.path, row, col, null) } }
            }
        }
    }
}

@Composable
private fun Action(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TextButtonRow(label: String, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 12.dp)) {
        Surface(color = Color.Transparent, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)) {
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp), color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** A table on the page: a real grid of cells, each showing its text; a tap selects a cell. */
@Composable
fun TableBlockView(block: Block, colors: com.honesty.docs.ui.theme.PageColors, onCellTap: (String) -> Unit) {
    val gridWidths = block.grid.ifEmpty { List(block.rows.firstOrNull()?.size ?: 1) { 96f } }
    val total = gridWidths.sum().coerceAtLeast(1f)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(1.dp, colors.rule, RoundedCornerShape(2.dp)),
    ) {
        block.rows.forEachIndexed { r, cells ->
            if (r > 0) Unit
            cells.forEachIndexed { c, cellBlocks ->
                val weight = (gridWidths.getOrNull(c) ?: 96f) / total
                Column(
                    Modifier
                        .weight(weight)
                        .border(0.5.dp, colors.rule)
                        .clickable { onCellTap(cellBlocks.firstOrNull()?.path ?: block.path) }
                        .padding(6.dp),
                ) {
                    cellBlocks.forEach { inner ->
                        Text(
                            inner.text().ifEmpty { " " },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink,
                            maxLines = 6,
                        )
                    }
                }
            }
        }
    }
}
