package com.honesty.docs.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.data.DocEntry
import com.honesty.docs.data.Folder
import com.honesty.docs.ui.theme.ScreenPadding
import com.honesty.docs.ui.theme.SerifFamily
import java.text.DateFormat
import java.util.Date

/** Which library view is showing. */
enum class LibraryTab { All, Pinned, Recents, Folder }

/**
 * The library: the app's home. Recent documents first, a big "new document" button, and the
 * actions that keep a long-lived library usable — pin, move, archive, delete, share.
 */
@Composable
fun HomeScreen(
    documents: List<DocEntry>,
    folders: List<Folder>,
    lastOpened: DocEntry?,
    tab: LibraryTab,
    viewMode: String,
    sort: String,
    onTab: (LibraryTab) -> Unit,
    onOpen: (DocEntry) -> Unit,
    onNew: () -> Unit,
    onImport: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onShare: (DocEntry) -> Unit,
    onPin: (DocEntry) -> Unit,
    onArchive: (DocEntry) -> Unit,
    onDelete: (DocEntry) -> Unit,
    onRename: (DocEntry) -> Unit,
    onViewMode: () -> Unit,
    onSort: (String) -> Unit,
    onFolder: (Folder?) -> Unit,
    onMoveTo: (DocEntry, Folder?) -> Unit,
) {
    var menuFor by remember { mutableStateOf<String?>(null) }
    var sortOpen by remember { mutableStateOf(false) }
    var folderPicker by remember { mutableStateOf<DocEntry?>(null) }

    val shown = when (tab) {
        LibraryTab.All -> documents
        LibraryTab.Pinned -> documents.filter { it.pinned }
        LibraryTab.Recents -> documents.sortedByDescending { it.modifiedAt }.take(8)
        LibraryTab.Folder -> documents
    }.let {
        when (sort) {
            "title" -> it.sortedBy { d -> d.title.lowercase() }
            "created" -> it.sortedByDescending { d -> d.createdAt }
            "words" -> it.sortedByDescending { d -> d.words }
            else -> it.sortedByDescending { d -> d.modifiedAt }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Rounded.Create, contentDescription = null) },
                text = { Text("New document") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            item("header") {
                HomeHeader(
                    onSettings = onSettings,
                    onSearch = onSearch,
                    onImport = onImport,
                    viewMode = viewMode,
                    onViewMode = onViewMode,
                    sort = sort,
                    onSortClick = { sortOpen = !sortOpen },
                )
                if (sortOpen) {
                    SortMenu(sort, onSort) { sortOpen = false }
                }
            }
            if (lastOpened != null) {
                item("continue") {
                    ContinueCard(lastOpened, onOpen)
                }
            }
            item("tabs") {
                LibraryTabs(tab, onTab, documents)
            }
            if (tab == LibraryTab.Folder && folders.isNotEmpty()) {
                item("folders") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ScreenPadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(folders, key = { it.id }) { folder ->
                            FolderChip(folder.name, documents.count { it.folderId == folder.id }) { onFolder(folder) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (shown.isEmpty()) {
                item("empty") { EmptyLibrary(onNew) }
            }
            items(shown, key = { it.id }) { entry ->
                if (viewMode == "grid") {
                    GridCard(entry, onClick = { onOpen(entry) }, onMenu = { menuFor = entry.id })
                } else {
                    DocumentRow(
                        entry = entry,
                        onClick = { onOpen(entry) },
                        onMenu = { menuFor = entry.id },
                        onShare = { onShare(entry) },
                        menuOpen = menuFor == entry.id,
                        onCloseMenu = { menuFor = null },
                        onPin = { onPin(entry); menuFor = null },
                        onArchive = { onArchive(entry); menuFor = null },
                        onDelete = { onDelete(entry); menuFor = null },
                        onRename = { onRename(entry); menuFor = null },
                        onMove = { folderPicker = entry; menuFor = null },
                    )
                }
            }
        }
    }

    folderPicker?.let { entry ->
        FolderPickerDialog(
            folders = folders,
            onDismiss = { folderPicker = null },
            onPick = { folder ->
                onMoveTo(entry, folder)
                folderPicker = null
            },
        )
    }
}

@Composable
private fun HomeHeader(
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onImport: () -> Unit,
    viewMode: String,
    onViewMode: () -> Unit,
    sort: String,
    onSortClick: () -> Unit,
) {
    Column(Modifier.statusBarsPadding().padding(horizontal = ScreenPadding)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Honesty Docs", fontFamily = SerifFamily, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Your writing, kept plainly",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, contentDescription = "Search") }
            IconButton(onClick = onViewMode) {
                Icon(if (viewMode == "grid") Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "View")
            }
            IconButton(onClick = onSortClick) { Icon(Icons.Rounded.Sort, contentDescription = "Sort") }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Settings") }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallPill("Open a file", Icons.Rounded.Folder, onImport)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SmallPill(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SortMenu(sort: String, onSort: (String) -> Unit, onClose: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(horizontal = ScreenPadding).fillMaxWidth(),
    ) {
        Column {
            listOf("recent" to "Last edited", "created" to "Date created", "title" to "Title", "words" to "Length").forEach { (id, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { onSort(id); onClose() }.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (sort == id) Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ContinueCard(entry: DocEntry, onOpen: (DocEntry) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.padding(horizontal = ScreenPadding).fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { onOpen(entry) },
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CONTINUE WRITING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f))
                Spacer(Modifier.height(4.dp))
                Text(entry.title, fontFamily = SerifFamily, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text("${entry.words} words · ${ago(entry.modifiedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f))
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun LibraryTabs(tab: LibraryTab, onTab: (LibraryTab) -> Unit, documents: List<DocEntry>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 12.dp),
    ) {
        item { TabChip("All ${documents.size}", tab == LibraryTab.All) { onTab(LibraryTab.All) } }
        item { TabChip("Pinned", tab == LibraryTab.Pinned) { onTab(LibraryTab.Pinned) } }
        item { TabChip("Recent", tab == LibraryTab.Recents) { onTab(LibraryTab.Recents) } }
        if (documents.any { it.folderId != null }) item { TabChip("Folders", tab == LibraryTab.Folder) { onTab(LibraryTab.Folder) } }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).clickable(onClick = onClick),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@Composable
private fun FolderChip(name: String, count: Int, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(name, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(6.dp))
            Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One document in the list: name, a line of its text, and when it was last touched. */
@Composable
private fun DocumentRow(
    entry: DocEntry,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    onShare: () -> Unit,
    menuOpen: Boolean,
    onCloseMenu: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
) {
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.pinned) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        entry.title,
                        fontFamily = SerifFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                val preview = entry.preview.replace('\n', ' ').trim()
                if (preview.isNotEmpty()) {
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "${entry.words} words · ${ago(entry.modifiedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
            IconButton(onClick = onMenu) { Icon(Icons.Rounded.MoreVert, contentDescription = "Actions") }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = onCloseMenu) {
            DropdownMenuItem(text = { Text("Share") }, onClick = { onCloseMenu(); onShare() }, leadingIcon = { Icon(Icons.Rounded.Share, null) })
            DropdownMenuItem(text = { Text(if (entry.pinned) "Unpin" else "Pin to top") }, onClick = onPin, leadingIcon = { Icon(Icons.Rounded.PushPin, null) })
            DropdownMenuItem(text = { Text("Rename") }, onClick = onRename)
            DropdownMenuItem(text = { Text("Move to folder") }, onClick = onMove, leadingIcon = { Icon(Icons.Rounded.Folder, null) })
            DropdownMenuItem(text = { Text("Archive") }, onClick = onArchive)
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Delete") }, onClick = onDelete, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
        }
    }
}

@Composable
private fun GridCard(entry: DocEntry, onClick: () -> Unit, onMenu: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(entry.title, fontFamily = SerifFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                entry.preview.replace('\n', ' ').take(140),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text("${entry.words} words · ${ago(entry.modifiedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun EmptyLibrary(onNew: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Nothing yet", fontFamily = SerifFamily, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Start writing, or open a .docx you already have.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onNew) { Text("Write the first page") }
    }
}

@Composable
private fun FolderPickerDialog(folders: List<Folder>, onDismiss: () -> Unit, onPick: (Folder?) -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to folder") },
        text = {
            Column {
                folders.forEach { folder ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(folder) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(folder.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (folders.isEmpty()) Text("No folders yet — make one in Settings.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Row(Modifier.fillMaxWidth().clickable { onPick(null) }.padding(vertical = 10.dp)) {
                    Text("No folder", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** "3 minutes ago"-style stamps, short enough to sit under a title. */
internal fun ago(at: Long): String {
    val delta = System.currentTimeMillis() - at
    val minutes = delta / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        minutes < 60 * 24 * 2 -> "yesterday"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} days ago"
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(at))
    }
}
