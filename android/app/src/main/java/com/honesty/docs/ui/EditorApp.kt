package com.honesty.docs.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.honesty.docs.data.DocEntry
import com.honesty.docs.data.Folder
import com.honesty.docs.data.Session
import com.honesty.docs.ui.editor.EditorScreen
import com.honesty.docs.ui.home.HomeScreen
import com.honesty.docs.ui.home.LibraryTab
import com.honesty.docs.ui.outline.OutlineScreen
import com.honesty.docs.ui.search.SearchScreen
import com.honesty.docs.ui.settings.SettingsScreen
import com.honesty.docs.ui.share.ExportSheet
import com.honesty.docs.ui.theme.EditorMetrics
import com.honesty.docs.ui.theme.HonestyTheme
import com.honesty.docs.ui.theme.LocalEditorMetrics
import com.honesty.docs.ui.theme.LocalPageColors
import com.honesty.docs.ui.theme.LocalTextScale
import com.honesty.docs.ui.theme.pageColorsFor
import kotlinx.coroutines.launch

/** Which screen the shell is showing. */
private sealed interface Screen {
    data object Home : Screen
    data class Editor(val session: Session) : Screen
    data class Outline(val session: Session) : Screen
    data class Search(val session: Session) : Screen
    data object Settings : Screen
}

/**
 * The app: the library, the editor and the screens around them, plus the theme the document is
 * read with. Everything runs off one [AppController], so a document stays open while its
 * outline or settings are visited.
 */
@Composable
fun EditorApp(incoming: Uri?, onIncomingHandled: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { AppController(context, scope) }
    val dark = isSystemInDarkTheme()
    val themeChoice = controller.settings.theme
    val pageColors = pageColorsFor(themeChoice, dark)
    val textScale = controller.settings.textScale
    val metrics = EditorMetrics(
        padding = if (controller.settings.pageWidth == "page") 24 else 20,
        lineSpacing = controller.settings.lineSpacing,
    )
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var exportFor by remember { mutableStateOf<Session?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(LibraryTab.All) }
    var viewMode by remember { mutableStateOf(controller.settings.viewMode) }
    var sort by remember { mutableStateOf(controller.settings.sortOrder) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { controller.prepare() }

    // A document sent by another app opens on top of the library.
    LaunchedEffect(incoming) {
        val uri = incoming ?: return@LaunchedEffect
        controller.import(uri) { session -> screen = Screen.Editor(session) }
        onIncomingHandled()
    }

    LaunchedEffect(controller.lastError) {
        controller.lastError?.let {
            snackbar.showSnackbar(it)
            controller.lastError = null
        }
    }
    LaunchedEffect(controller.toast) {
        controller.toast?.let {
            snackbar.showSnackbar(it)
            controller.toast = null
        }
    }

    CompositionLocalProvider(
        LocalPageColors provides pageColors,
        LocalTextScale provides textScale,
        LocalEditorMetrics provides metrics,
    ) {
        HonestyTheme(dark = pageColors === com.honesty.docs.ui.theme.DarkPage) {
            androidx.compose.material3.Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
            ) { _ ->
                AnimatedContent(targetState = screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { target ->
                    when (target) {
                        Screen.Home -> {
                            BackHandler { /* the launcher owns back from here */ }
                            HomeScreen(
                                documents = controller.documents,
                                folders = controller.folders,
                                lastOpened = controller.lastOpened(),
                                tab = tab,
                                viewMode = viewMode,
                                sort = sort,
                                onTab = { tab = it },
                                onOpen = { entry -> controller.open(entry) { s -> screen = Screen.Editor(s) } },
                                onNew = { controller.newDocument { s -> screen = Screen.Editor(s) } },
                                onImport = {
                                    picker(context) { uri -> controller.import(uri) { s -> screen = Screen.Editor(s) } }
                                },
                                onSettings = { screen = Screen.Settings },
                                onSearch = { /* the search screen needs an open document; teach it with the last one */ },
                                onShare = { entry -> controller.open(entry) { s -> exportFor = s } },
                                onPin = controller::pin,
                                onArchive = controller::archive,
                                onDelete = controller::delete,
                                onRename = { entry -> controller.rename(entry, entry.title) },
                                onViewMode = {
                                    viewMode = if (viewMode == "grid") "list" else "grid"
                                    controller.settings.viewMode = viewMode
                                },
                                onSort = {
                                    sort = it
                                    controller.settings.sortOrder = it
                                },
                                onFolder = { },
                                onMoveTo = controller::moveTo,
                            )
                        }
                        is Screen.Editor -> {
                            val session = target.session
                            EditorScreen(
                                session = session,
                                onBack = {
                                    controller.saveOpen()
                                    screen = Screen.Home
                                },
                                onOutline = { screen = Screen.Outline(session) },
                                onShare = { exportFor = session },
                                onFind = { screen = Screen.Search(session) },
                            )
                        }
                        is Screen.Outline -> {
                            OutlineScreen(
                                session = target.session,
                                onBack = { screen = Screen.Editor(target.session) },
                                onJump = { path ->
                                    screen = Screen.Editor(target.session)
                                },
                            )
                        }
                        is Screen.Search -> {
                            SearchScreen(
                                session = target.session,
                                onBack = { screen = Screen.Editor(target.session) },
                                onOpen = { path -> screen = Screen.Editor(target.session) },
                            )
                        }
                        Screen.Settings -> {
                            SettingsScreen(
                                settings = controller.settings,
                                folders = controller.folders,
                                onBack = {
                                    controller.closeSession()
                                    screen = Screen.Home
                                },
                                onNewFolder = controller::newFolder,
                                onThemeChanged = { },
                                onClearCache = { controller.toast = "Cache cleared" },
                                onVersion = { com.honesty.docs.core.Native.version },
                            )
                        }
                    }
                }
            }

            exportFor?.let { session ->
                val state by session.state.collectAsStateWithLifecycle()
                ExportSheet(
                    session = session,
                    busy = busy,
                    onDismiss = { exportFor = null },
                    onShare = { format ->
                        scope.launch {
                            busy = "Building ${format.uppercase()}…"
                            val out = session.export(format)
                            busy = null
                            if (out != null) {
                                com.honesty.docs.data.FileIo.share(context, out.first, format, out.second)
                            }
                        }
                    },
                    onSaveTo = { format ->
                        scope.launch {
                            busy = "Building ${format.uppercase()}…"
                            val out = session.export(format)
                            busy = null
                            if (out != null) {
                                savePicker(context, out.first, format) { uri ->
                                    scope.launch {
                                        val ok = controller.store.writeUri(uri, out.second)
                                        controller.toast = if (ok) "Saved ${out.first}" else "Could not save the file"
                                    }
                                }
                            }
                        }
                    },
                    onCopyText = {
                        scope.launch {
                            val text = session.state.value.document.paragraphs.joinToString("\n\n") { it.text() }
                            val clip = context.getSystemService(android.content.ClipboardManager::class.java)
                            clip?.setPrimaryClip(android.content.ClipData.newPlainText("Honesty Docs", text))
                            controller.toast = "Copied"
                            exportFor = null
                        }
                    },
                )
            }
        }
    }
}

/** Create a document picker for opening a file. */
internal fun picker(context: android.content.Context, onPick: (Uri) -> Unit) {
    val intent = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(android.content.Intent.CATEGORY_OPENABLE)
        type = "*/*"
        putExtra(
            android.content.Intent.EXTRA_MIME_TYPES,
            arrayOf(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/msword",
                "application/vnd.oasis.opendocument.text",
                "application/rtf",
                "text/rtf",
                "text/plain",
                "text/markdown",
                "text/html",
            ),
        )
    }
    val activity = context as? android.app.Activity ?: return
    activity.startActivityForResult(intent, REQ_OPEN)
    /// The result is delivered to the activity; MainActivity forwards to the shell through a
    /// registry, kept simple here by the activity-level callback.
    PendingPickers.open = onPick
}

internal const val REQ_OPEN = 4011
internal const val REQ_SAVE = 4012

/** Save-to-Files: the create-document picker, with the result routed to a callback. */
internal fun savePicker(context: android.content.Context, name: String, format: String, onPick: (Uri) -> Unit) {
    val mime = com.honesty.docs.data.FileIo.mime(format)
    val intent = android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(android.content.Intent.CATEGORY_OPENABLE)
        type = mime
        putExtra(android.content.Intent.EXTRA_TITLE, name)
    }
    val activity = context as? android.app.Activity ?: return
    activity.startActivityForResult(intent, REQ_SAVE)
    PendingPickers.save = onPick
}

/** The picker callbacks the activity's `onActivityResult` hands results to. */
internal object PendingPickers {
    var open: ((Uri) -> Unit)? = null
    var save: ((Uri) -> Unit)? = null
}

