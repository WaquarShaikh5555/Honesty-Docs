package com.honesty.docs.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.honesty.docs.data.DocEntry
import com.honesty.docs.data.DocumentStore
import com.honesty.docs.data.Folder
import com.honesty.docs.data.Library
import com.honesty.docs.data.Session
import com.honesty.docs.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The app's shell state: which screen shows, the library cache, and the one open document.
 *
 * A document session is created here and kept across screen changes (the editor may be left
 * for the outline and returned to without re-reading the file); it is closed when another
 * document opens or the app leaves.
 */
class AppController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    val library = Library(context)
    val settings: SettingsStore = library.settings
    val store: DocumentStore = library.store

    var documents by mutableStateOf<List<DocEntry>>(emptyList())
        private set
    var folders by mutableStateOf<List<Folder>>(emptyList())
        private set
    var session by mutableStateOf<Session?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var toast by mutableStateOf<String?>(null)
    var lastError by mutableStateOf<String?>(null)

    /** Refresh the library lists from disk. */
    fun reload() {
        scope.launch {
            loading = true
            documents = library.documents()
            folders = library.folders()
            loading = false
        }
    }

    suspend fun prepare() {
        documents = library.documents()
        folders = library.folders()
        loading = false
        withContext(Dispatchers.IO) { library.store.purgeAllDeleted() }
    }

    /** Start a new document and open it. */
    fun newDocument(onReady: (Session) -> Unit) {
        scope.launch {
            try {
                val (entry, _) = library.create()
                documents = library.documents()
                val session = library.open(entry)
                if (session == null) {
                    lastError = "The new document could not be created."
                    return@launch
                }
                closeSession()
                this@AppController.session = session
                onReady(session)
            } catch (e: Exception) {
                lastError = e.message ?: "Could not start a document."
            }
        }
    }

    /** Open a document from the library. */
    fun open(entry: DocEntry, onReady: (Session) -> Unit) {
        scope.launch {
            val opened = library.open(entry)
            if (opened == null) {
                lastError = "“${entry.title}” could not be opened."
                return@launch
            }
            closeSession()
            session = opened
            onReady(opened)
        }
    }

    /** Import a file through the system picker. */
    fun import(uri: Uri, onReady: (Session) -> Unit) {
        scope.launch {
            val imported = library.import(uri)
            if (imported == null) {
                lastError = "That file could not be opened. Word documents, OpenDocument text, RTF, Markdown, HTML and plain text are supported."
                return@launch
            }
            documents = library.documents()
            closeSession()
            session = imported.second
            onReady(imported.second)
        }
    }

    /** Save the open document into the library. */
    fun saveOpen() {
        val s = session ?: return
        scope.launch {
            runCatching { library.save(s, s.state.value.document.paragraphs.firstOrNull()?.text() ?: "") }
                .onSuccess { entry ->
                    documents = library.documents()
                    if (entry != null) s.info("Saved")
                }
                .onFailure { lastError = it.message }
        }
    }

    fun closeSession() {
        session?.let {
            runCatching { it.close() }
        }
        session = null
    }

    fun rename(entry: DocEntry, title: String) {
        scope.launch {
            library.store.rename(entry.id, title.ifBlank { "Untitled" })
            documents = library.documents()
        }
    }

    fun pin(entry: DocEntry) {
        scope.launch {
            library.store.setPinned(entry.id, !entry.pinned)
            documents = library.documents()
        }
    }

    fun archive(entry: DocEntry) {
        scope.launch {
            library.store.setArchived(entry.id, true)
            documents = library.documents()
            toast = "Archived"
        }
    }

    fun delete(entry: DocEntry) {
        scope.launch {
            library.store.delete(entry.id)
            documents = library.documents()
            toast = "Moved to Recently deleted"
        }
    }

    fun moveTo(entry: DocEntry, folder: Folder?) {
        scope.launch {
            library.store.setFolder(entry.id, folder?.id)
            documents = library.documents()
            toast = if (folder == null) "Moved to All" else "Moved to ${folder.name}"
        }
    }

    fun newFolder(name: String) {
        scope.launch {
            library.store.createFolder(name)
            folders = library.folders()
        }
    }

    /** The document the home screen offers to continue. */
    fun lastOpened(): DocEntry? {
        val id = settings.lastDocumentId ?: return null
        return documents.firstOrNull { it.id == id }
    }
}
