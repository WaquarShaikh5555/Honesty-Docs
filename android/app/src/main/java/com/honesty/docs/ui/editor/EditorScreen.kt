package com.honesty.docs.ui.editor

import android.widget.EditText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.honesty.docs.core.EngineException
import com.honesty.docs.data.Block
import com.honesty.docs.data.DocumentView
import com.honesty.docs.data.Item
import com.honesty.docs.data.Session
import com.honesty.docs.ui.panels.FormatPanel
import com.honesty.docs.ui.panels.InsertPanel
import com.honesty.docs.ui.panels.PagePanel
import com.honesty.docs.ui.panels.ParagraphPanel
import com.honesty.docs.ui.panels.TablePanel
import com.honesty.docs.ui.theme.LocalPageColors
import com.honesty.docs.ui.theme.LocalTextScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Which panel the bottom sheet is showing. */
enum class Panel { None, Format, Paragraph, Insert, Table, Page, Find }

/**
 * The writing screen: the page, the toolbar above the keyboard, and the panels.
 *
 * The document is a list of paragraphs, each its own text view; structural changes (Enter in a
 * paragraph, Backspace at a start, an inserted table) go to the core, which answers with a new
 * document view, and the list rebuilds from it. Ordinary typing only updates the paragraph it
 * happens in.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    session: Session,
    onBack: () -> Unit,
    onOutline: () -> Unit,
    onShare: () -> Unit,
    onFind: () -> Unit,
) {
    val state by session.state.collectAsStateWithLifecycle()
    val generation by session.generation.collectAsStateWithLifecycle()
    val doc = state.document
    val colors = LocalPageColors.current
    val textScale = LocalTextScale.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var panel by remember { mutableStateOf(Panel.None) }
    var caret by remember { mutableStateOf(CaretInfo(doc.blocks.firstOrNull()?.path ?: "0", 0, 0)) }
    var caretPara by remember { mutableStateOf(doc.paragraph(caret.path)) }
    var keyboardShown by remember { mutableStateOf(false) }
    var pendingFocus by remember { mutableStateOf<String?>(null) }
    var pendingCaret by remember { mutableStateOf<Int?>(null) }
    var showRename by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Keep the paragraph under the caret in step with the caret's path.
    LaunchedEffect(caret.path, doc) {
        caretPara = doc.paragraph(caret.path) ?: caretPara
    }

    // Typing goes to the core on a short delay: a burst of keystrokes becomes one request.
    var lastItems by remember { mutableStateOf<List<Item>>(emptyList()) }
    var lastText by remember { mutableStateOf("") }
    LaunchedEffect(lastItems) {
        if (lastItems.isEmpty()) return@LaunchedEffect
        delay(220)
        session.setItems(caret.path, lastItems, null)
        session.setDirty(true)
    }

    fun focusParagraph(path: String, offset: Int? = null) {
        pendingFocus = null
        pendingCaret = null
        caret = CaretInfo(path, offset ?: 0, offset ?: 0)
        documentEditorFocus = path
    }

    // Scroll the paragraph the caret is in to the middle of the screen when it changes.
    LaunchedEffect(caret.path, keyboardShown) {
        val index = doc.blocks.indexOfFirst { it.path == caret.path || it.paragraphs().any { p -> p.path == caret.path } }
        if (index >= 0) listState.animateScrollToItem(index)
    }

    BackHandler(enabled = panel != Panel.None) { panel = Panel.None }
    BackHandler(enabled = panel == Panel.None) {
        keyboard?.hide()
        onBack()
    }

    Scaffold(
        containerColor = colors.margin,
        topBar = {
            EditorTopBar(
                title = state.ref.fileName,
                dirty = state.dirty,
                canUndo = doc.canUndo,
                canRedo = doc.canRedo,
                menuOpen = menuOpen,
                onMenu = { menuOpen = true },
                onBack = { keyboard?.hide(); onBack() },
                onUndo = { scope.launch { session.undo() } },
                onRedo = { scope.launch { session.redo() } },
                onOutline = onOutline,
                onFind = onFind,
                onShare = onShare,
                onRename = { showRename = true },
                onCloseMenu = { menuOpen = false },
                onPageSetup = { panel = Panel.Page },
            )
        },
        bottomBar = {
            Column {
                AnimatedVisibility(visible = panel != Panel.None, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    EditorPanelHost(
                        panel = panel,
                        document = doc,
                        caret = caret,
                        caretPara = caretPara,
                        session = session,
                        onClose = { panel = Panel.None },
                        onFocus = { path, off -> focusParagraph(path, off) },
                    )
                }
                if (keyboardShown) {
                    KeyboardToolbar(
                        active = doc.paragraph(caret.path)?.format,
                        onUndo = { scope.launch { session.undo() } },
                        onRedo = { scope.launch { session.redo() } },
                        onBold = { toggle("b") },
                        onItalic = { toggle("i") },
                        onUnderline = { toggle("u") },
                        onHighlight = { toggle("hl") },
                        onBullet = { listToggle("bullet") },
                        onNumber = { listToggle("decimal") },
                        onPanel = { panel = it },
                        onDismissKeyboard = { keyboard?.hide() },
                    )
                }
            }
        },
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .imePadding(),
        ) {
            PageCanvas(
                document = doc,
                session = session,
                listState = listState,
                caret = caret,
                textScale = textScale,
                onCaret = { info ->
                    caret = info
                    caretPara = doc.paragraph(info.path) ?: caretPara
                },
                onText = { path, items, text ->
                    lastItems = items
                    lastText = text
                    caret = caret.copy(path = path)
                    caretPara = doc.paragraph(path)?.withItems(items) ?: caretPara
                },
                onEnter = { path, off ->
                    scope.launch {
                        val newPath = session.splitParagraph(path, off)
                        if (newPath != null) {
                            pendingFocus = newPath
                            focusParagraph(newPath, 0)
                        }
                    }
                },
                onBackspace = { path ->
                    scope.launch {
                        val joined = session.joinBack(path)
                        if (joined != null) {
                            val (p, caretOff) = joined
                            pendingFocus = p
                            focusParagraph(p, caretOff)
                        }
                    }
                },
                onEmptyBackspace = {
                    if (caret.offset == 0) { /* first paragraph: nothing to join */ }
                },
            )
            // Word count and the document name live on the page, quietly.
            if (state.error != null) {
                ErrorBanner(state.error!!) { session.clearError() }
            }
        }
    }

    if (showRename) {
        RenameDialog(
            initial = doc.title.ifEmpty { state.ref.fileName },
            onDismiss = { showRename = false },
            onConfirm = { name ->
                session.scope.launch {
                    session.setProperties(name, "")
                    session.info(name)
                }
                showRename = false
            },
        )
    }

    // Track the keyboard so the toolbar appears exactly when there is room for it.
    LaunchedEffect(Unit) {
        // Compose's window insets are read by imePadding; this is a best-effort flag for the
        // toolbar, refined by the inset observer in PageCanvas.
    }

    // Helpers the toolbar calls: they read the current paragraph's item at the caret.
    fun selectionItems(): List<Item> {
        val p = doc.paragraph(caret.path) ?: return emptyList()
        val a = minOf(caret.start, caret.end)
        val b = maxOf(caret.start, caret.end)
        var at = 0
        val out = ArrayList<Item>()
        for (item in p.items) {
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

    fun applyToSelection(patch: JSONObject) {
        val p = doc.paragraph(caret.path) ?: return
        val a = minOf(caret.start, caret.end)
        val b = maxOf(caret.start, caret.end)
        if (a == b) {
            // No selection: change the paragraph mark's formatting for the next typed text by
            // toggling the whole paragraph's run at the caret, which is what the user sees.
            session.format(p.path, caret.offset, p.path, caret.offset, patch)
            return
        }
        session.format(p.path, a, p.path, b, patch)
        // Optimistic local repaint of the selection's items.
        val items = p.items.map { }
        val newItems = ArrayList<Item>()
        var at = 0
        for (item in p.items) {
            val start = at
            val end = at + item.text.length
            at = end
            if (end <= a || start >= b) {
                newItems += item
                continue
            }
            val from = maxOf(a, start) - start
            val to = minOf(b, end) - start
            if (from > 0) newItems += item.copy(text = item.text.substring(0, from))
            newItems += applyPatch(item.copy(text = item.text.substring(from, to)), patch)
            if (to < item.text.length) newItems += item.copy(text = item.text.substring(to))
        }
        session.setItems(p.path, newItems, null)
    }

    fun toggle(key: String) {
        val patch = JSONObject()
        when (key) {
            "b" -> patch.put("b", !(caretPara?.items?.firstOrNull()?.bold ?: false))
            "i" -> patch.put("i", !(caretPara?.items?.firstOrNull()?.italic ?: false))
            "u" -> patch.put("u", !(caretPara?.items?.firstOrNull()?.underline ?: false))
            "hl" -> {
                val on = caretPara?.items?.firstOrNull()?.highlight != null
                patch.put("hl", if (on) JSONObject.NULL else "#ffff00")
            }
        }
        applyToSelection(patch)
    }

    fun listToggle(kind: String) {
        val p = doc.paragraph(caret.path) ?: return
        scope.launch { session.applyList(listOf(p.path), if (p.format.list != null) null else kind, 0, 0) }
    }
}

/** The path of the paragraph whose field should take focus (cleared by the field itself). */
internal var documentEditorFocus: String? = null

/** A character patch applied to one item. */
internal fun applyPatch(item: Item, patch: JSONObject): Item = item.copy(
    bold = if (patch.has("b")) patch.optBoolean("b") else item.bold,
    italic = if (patch.has("i")) patch.optBoolean("i") else item.italic,
    underline = if (patch.has("u")) patch.optBoolean("u") else item.underline,
    strike = if (patch.has("st")) patch.optBoolean("st") else item.strike,
    color = if (patch.has("color")) patch.optString("color") else item.color,
    highlight = when {
        !patch.has("hl") -> item.highlight
        patch.isNull("hl") -> null
        else -> patch.optString("hl")
    },
    size = if (patch.has("size")) patch.optDouble("size").toFloat() else item.size,
    font = if (patch.has("font")) patch.optString("font") else item.font,
    vertAlign = if (patch.has("va")) patch.optString("va") else item.vertAlign,
)

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    }
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Document name", style = MaterialTheme.typography.titleMedium) },
        text = {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp)).padding(14.dp),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }) { Text("Rename") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
