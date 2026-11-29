package com.honesty.docs.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.data.Folder
import com.honesty.docs.data.SettingsStore
import com.honesty.docs.ui.theme.ScreenPadding
import com.honesty.docs.ui.theme.SepiaPage

/**
 * Settings: how the page looks, how text is set, and the library's housekeeping. The theme
 * choices are the page colours the editor draws with, so what is chosen here is what a page
 * looks like, not a separate skin.
 */
@Composable
fun SettingsScreen(
    settings: SettingsStore,
    folders: List<Folder>,
    onBack: () -> Unit,
    onNewFolder: (String) -> Unit,
    onThemeChanged: () -> Unit,
    onClearCache: () -> Unit,
    onVersion: () -> String,
) {
    var theme by remember { mutableStateOf(settings.theme) }
    var textScale by remember { mutableStateOf(settings.textScale) }
    var lineSpacing by remember { mutableStateOf(settings.lineSpacing) }
    var fontChoice by remember { mutableStateOf(settings.fontChoice) }
    var pageWidth by remember { mutableStateOf(settings.pageWidth) }
    var wordCount by remember { mutableStateOf(settings.showWordCount) }
    var autoSave by remember { mutableStateOf(settings.autoSave) }
    var typewriter by remember { mutableStateOf(settings.typewriterScroll) }
    var newFolder by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Settings", style = MaterialTheme.typography.titleMedium)
            }
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            Section("Page") {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("system" to "System", "light" to "Paper", "sepia" to "Sepia", "dark" to "Night").forEach { (id, label) ->
                        ThemeChip(label, id, theme, theme) {
                            theme = id
                            settings.theme = id
                            onThemeChanged()
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Wide page", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (pageWidth == "page") "Margins around the text" else "Text fills the screen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = pageWidth == "page", onCheckedChange = { pageWidth = if (it) "page" else "phone"; settings.pageWidth = pageWidth })
                }
            }
            Section("Writing") {
                SliderRow("Text size", "${(textScale * 100).toInt()}%") {
                    Slider(value = textScale, onValueChange = { textScale = it; settings.textScale = it }, valueRange = 0.8f..2.0f)
                }
                SliderRow("Line spacing", String.format("%.2f×", lineSpacing)) {
                    Slider(value = lineSpacing, onValueChange = { lineSpacing = it; settings.lineSpacing = it }, valueRange = 1.0f..2.2f)
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reading face", style = MaterialTheme.typography.bodyLarge)
                        Text(fontChoice.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("serif" to "Serif", "sans" to "Sans", "mono" to "Mono").forEach { (id, label) ->
                            SmallChip(label, fontChoice == id) { fontChoice = id; settings.fontChoice = id }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Auto-save", "Keep every edit as you type", autoSave) { autoSave = it; settings.autoSave = it }
                ToggleRow("Word count", "Show the count in the editor", wordCount) { wordCount = it; settings.showWordCount = it }
                ToggleRow("Typewriter scrolling", "Keep the caret near the middle", typewriter) { typewriter = it; settings.typewriterScroll = it }
            }
            Section("Folders") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("${folders.size} folders", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { newFolder = true }) { Text("New folder") }
                }
                folders.forEach { folder ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text(folder.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (newFolder) {
                    FolderNameDialog(
                        onDismiss = { newFolder = false },
                        onConfirm = {
                            onNewFolder(it)
                            newFolder = false
                        },
                    )
                }
            }
            Section("Storage") {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        onClearCache()
                    }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Clear shared files", style = MaterialTheme.typography.bodyLarge)
                        Text("Documents sent to other apps are copied to a cache; this empties it.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Section("About") {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Honesty Docs", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "A word processor that keeps your words yours. Built on the WordCraft engine.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "Engine ${runCatching { onVersion() }.getOrDefault("unavailable")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = ScreenPadding, bottom = 6.dp),
        )
        content()
        HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
}

@Composable
private fun ThemeChip(label: String, id: String, selected: String, current: String, onClick: () -> Unit) {
    val paper = when (id) {
        "sepia" -> SepiaPage.paper
        "dark" -> com.honesty.docs.ui.theme.DarkPage.paper
        "light" -> com.honesty.docs.ui.theme.LightPage.paper
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(paper)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (current == id) Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SmallChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
private fun SliderRow(label: String, value: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun ToggleRow(label: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FolderNameDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New folder") },
        text = {
            androidx.compose.foundation.text.BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp)).padding(14.dp),
            )
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
