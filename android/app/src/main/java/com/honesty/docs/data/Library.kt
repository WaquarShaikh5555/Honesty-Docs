package com.honesty.docs.data

import android.content.Context
import android.net.Uri
import com.honesty.docs.core.Engine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * The library screen's state: the documents, the folders, and the one the user last had open.
 *
 * A document on disk is the core's JSON plus a `meta.json` index entry; opening one builds a
 * new [Session] from that JSON, so a document saved by an older version still opens (the core
 * fills in whatever its model gained).
 */
class Library(private val context: Context) {
    val store = DocumentStore(context)
    val settings = SettingsStore(context)

    /** Documents, folders and the archived/deleted lists. */
    suspend fun documents(): List<DocEntry> = store.list()

    suspend fun folders(): List<Folder> = store.folders()

    suspend fun archived(): List<DocEntry> = store.archived()

    suspend fun deleted(): List<DocEntry> = store.deleted()

    /** A brand-new document, saved at once so it can never be lost. */
    suspend fun create(page: String = "letter"): Pair<DocEntry, String> = withContext(Dispatchers.IO) {
        val engine = Engine(page)
        try {
            val json = engine.documentJson()
            val entry = store.create("Untitled", page, json)
            settings.lastDocumentId = entry.id
            entry to json
        } finally {
            engine.close()
        }
    }

    /** Open a library document: its JSON and a session over it. */
    suspend fun open(entry: DocEntry): Session? = withContext(Dispatchers.IO) {
        val json = store.readDocument(entry.id) ?: return@withContext null
        val engine = Engine(restoredJson = json)
        val session = Session(engine, scope = SessionScope.main(), initialRef = DocumentRef(fileName = entry.title, fileId = entry.id))
        session.refresh()
        settings.lastDocumentId = entry.id
        session
    }

    /** Import a file from a system location: read it, open it in the core, and keep a copy. */
    suspend fun import(uri: Uri): Pair<DocEntry, Session>? = withContext(Dispatchers.IO) {
        val bytes = store.readUri(uri) ?: return@withContext null
        val name = store.displayName(uri) ?: "Imported document"
        val mime = context.contentResolver.getType(uri)
        val engine = Engine()
        try {
            val reply = engine.request(
                JSONObject().put("call", "open").put("name", name).put("format", "auto").also {
                    if (mime != null) it.put("mime", mime)
                },
                bytes,
            )
            val json = engine.documentJson()
            val entry = store.create(name.substringBeforeLast('.').ifBlank { "Imported document" }, "letter", json)
            settings.lastDocumentId = entry.id
            val session = Session(engine, scope = SessionScope.main(), initialRef = DocumentRef(fileName = name, external = true, uri = uri.toString(), fileId = entry.id))
            session.refresh()
            entry to session
        } catch (e: com.honesty.docs.core.EngineException) {
            engine.close()
            null
        }
    }

    // ---------------------------------------------------------------------------------------

    /** Persist the open session's document under its library id. */
    suspend fun save(session: Session, preview: String): DocEntry? = withContext(Dispatchers.IO) {
        val ref = session.state.value.ref
        val entry = store.get(ref.fileId) ?: return@withContext null
        val view = session.state.value.document
        val json = session.documentJson()
        val saved = store.save(
            entry.id,
            json,
            entry.copy(title = if (view.title.isNotBlank()) view.title else entry.title),
            preview,
            view.words,
        )
        session.markSaved(session.state.value.ref)
        saved
    }

    /** Write the document back to the system file it came from. */
    suspend fun saveToSource(session: Session): Boolean = withContext(Dispatchers.IO) {
        val ref = session.state.value.ref
        val uri = ref.uri?.let(Uri::parse) ?: return@withContext false
        val bytes = session.export("docx")?.second ?: return@withContext false
        store.writeUri(uri, bytes)
    }

    /** The last document is offered on the home screen so the app opens where it left off. */
    fun lastOpened(): String? = settings.lastDocumentId

    /** Delete a document for good, with its text. */
    suspend fun purge(id: String) = store.purge(id)

    /** The app's cache of shared files (cleared now and then). */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        File(context.cacheDir, "shared").deleteRecursively()
    }
}
