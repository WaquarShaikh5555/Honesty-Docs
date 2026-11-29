package com.honesty.docs.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.honesty.docs.data.ParaFormat

/** The title bar: back, the document's name and save state, undo/redo, and the actions menu. */
@Composable
fun EditorTopBar(
    title: String,
    dirty: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    menuOpen: Boolean,
    onMenu: () -> Unit,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOutline: () -> Unit,
    onFind: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onCloseMenu: () -> Unit,
    onPageSetup: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (dirty) "Editing" else "Saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.Rounded.Redo, contentDescription = "Redo")
                }
                Box {
                    IconButton(onClick = onMenu) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = onCloseMenu) {
                        DropdownMenuItem(text = { Text("Outline") }, onClick = { onCloseMenu(); onOutline() })
                        DropdownMenuItem(text = { Text("Find in document") }, onClick = { onCloseMenu(); onFind() })
                        DropdownMenuItem(text = { Text("Page setup") }, onClick = { onCloseMenu(); onPageSetup() })
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { onCloseMenu(); onRename() })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("Share or export") }, onClick = { onCloseMenu(); onShare() })
                    }
                }
            }
        }
    }
}

/** The formatting bar shown above the keyboard while writing. */
@Composable
fun KeyboardToolbar(
    active: ParaFormat?,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onHighlight: () -> Unit,
    onBullet: () -> Unit,
    onNumber: () -> Unit,
    onPanel: (Panel) -> Unit,
    onDismissKeyboard: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InlineButton("Format", Icons.Rounded.Tune) { onPanel(Panel.Format) }
                ToolDivider()
                InlineButton("Bold", Icons.Rounded.FormatBold) { onBold() }
                InlineButton("Italic", Icons.Rounded.FormatItalic) { onItalic() }
                InlineButton("Underline", Icons.Rounded.FormatUnderlined) { onUnderline() }
                InlineButton("Highlight", Icons.Rounded.Highlight) { onHighlight() }
                ToolDivider()
                InlineButton("Bulleted list", Icons.Rounded.FormatListBulleted) { onBullet() }
                InlineButton("Numbered list", Icons.Rounded.FormatListNumbered) { onNumber() }
                ToolDivider()
                InlineButton("Paragraph", Icons.Rounded.FormatAlignLeft) { onPanel(Panel.Paragraph) }
                InlineButton("Insert", Icons.Rounded.TableChart) { onPanel(Panel.Insert) }
                InlineButton("Page", Icons.Rounded.MoreVert) { onPanel(Panel.Page) }
                ToolDivider()
                InlineButton("Undo", Icons.Rounded.Undo) { onUndo() }
                InlineButton("Redo", Icons.Rounded.Redo) { onRedo() }
                InlineButton("Hide keyboard", Icons.Rounded.KeyboardArrowDown) { onDismissKeyboard() }
            }
        }
    }
}

@Composable
private fun ToolDivider() {
    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(22.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
}

@Composable
private fun InlineButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(21.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The status strip: words, characters, page size and the save state. */
@Composable
fun CountStrip(words: Int, chars: Int, page: String, savedAt: Long, onTap: () -> Unit) {
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "$words words · ${chars} characters",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                page.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
