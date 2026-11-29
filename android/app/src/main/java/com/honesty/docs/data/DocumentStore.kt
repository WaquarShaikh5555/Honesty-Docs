package com.honesty.docs.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** A document as the home screen lists it. */
data class DocEntry(
    val id: String,
    val title: String,
    val preview: String,
    val words: Int,
    val modifiedAt: Long,
    val createdAt: Long,
    val pinned: Boolean = false,
    val uri: String? = null,
    /** Set when the document is kept behind a lock (its title still shows). */
    val locked: Boolean = false,
    /** Set when the document is in the archive. */
    val archived: Boolean = false,
    /** A folder id, or null for the top level. */
    val folderId: String? = null,
    val deletedAt: Long? = null,
)

data class Folder(val id: String, val name: String, val createdAt: Long)

/**
 * The library: every document the app holds, in app-private storage.
 *
 * Each document is a directory holding the core's JSON (`doc.json`, the source of truth while
 * the app edits it), a small index file (`meta.json`) the home screen reads without loading
 * text, and the text preview. Documents imported from other apps stay in their system
 * location; [DocEntry.uri] records it and `doc.json` keeps the last read copy.
 */
class DocumentStore(private val context: Context) {
    private val root: File get() = File(context.filesDir, "documents").apply { mkdirs() }
    private val trash: File get() = File(context.filesDir, "trash").apply { mkdirs() }
    private val meta: SettingsStore get() = SettingsStore(context)

    private fun dir(id: String): File = File(root, id).apply { mkdirs() }

    private fun metaFile(id: String) = File(dir(id), "meta.json")
    private fun docFile(id: String) = File(dir(id), "doc.json")

    // ---------------------------------------------------------------------------------------
    // Create and load

    /** A new document: the core writes its first JSON, the store records the entry. */
    suspend fun create(title: String, page: String = "letter", json: String): DocEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val entry = DocEntry(
            id = id,
            title = title,
            preview = "",
            words = 0,
            modifiedAt = now,
            createdAt = now,
        )
        docFile(id).writeText(json)
        writeMeta(entry)
        entry
    }

    suspend fun list(): List<DocEntry> = withContext(Dispatchers.IO) {
        val out = ArrayList<DocEntry>()
        root.listFiles()?.forEach { d ->
            val f = File(d, "meta.json")
            if (f.exists()) runCatching { out += readMeta(f.readText()) }
        }
        out.filter { it.deletedAt == null && !it.archived }
            .sortedWith(compareByDescending<DocEntry> { it.pinned }.thenByDescending { it.modifiedAt })
    }

    suspend fun archived(): List<DocEntry> = withContext(Dispatchers.IO) {
        val out = ArrayList<DocEntry>()
        root.listFiles()?.forEach { d ->
            val f = File(d, "meta.json")
            if (f.exists()) runCatching { out += readMeta(f.readText()) }
        }
        out.filter { it.archived && it.deletedAt == null }.sortedByDescending { it.modifiedAt }
    }

    suspend fun deleted(): List<DocEntry> = withContext(Dispatchers.IO) {
        val out = ArrayList<DocEntry>()
        trash.listFiles()?.forEach { d ->
            val f = File(d, "meta.json")
            if (f.exists()) runCatching { out += readMeta(f.readText()) }
        }
        out.sortedByDescending { it.deletedAt ?: 0L }
    }

    suspend fun get(id: String): DocEntry? = withContext(Dispatchers.IO) {
        val f = metaFile(id)
        if (f.exists()) runCatching { readMeta(f.readText()) }.getOrNull() else null
    }

    suspend fun readDocument(id: String): String? = withContext(Dispatchers.IO) {
        val f = docFile(id)
        if (f.exists()) f.readText() else null
    }

    // ---------------------------------------------------------------------------------------
    // Save

    /** Store the document's JSON and refresh its index entry. */
    suspend fun save(id: String, json: String, entry: DocEntry, preview: String, words: Int): DocEntry = withContext(Dispatchers.IO) {
        docFile(id).writeText(json)
        val updated = entry.copy(
            preview = preview.take(400),
            words = words,
            modifiedAt = System.currentTimeMillis(),
        )
        writeMeta(updated)
        updated
    }

    suspend fun updateMeta(entry: DocEntry) = withContext(Dispatchers.IO) { writeMeta(entry) }

    // ---------------------------------------------------------------------------------------
    // Organize

    suspend fun rename(id: String, title: String) = withContext(Dispatchers.IO) {
        get(id)?.let { updateMeta(it.copy(title = title, modifiedAt = System.currentTimeMillis())) }
    }

    suspend fun setPinned(id: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        get(id)?.let { updateMeta(it.copy(pinned = pinned)) }
    }

    suspend fun setFolder(id: String, folderId: String?) = withContext(Dispatchers.IO) {
        get(id)?.let { updateMeta(it.copy(folderId = folderId)) }
    }

    suspend fun setArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        get(id)?.let { updateMeta(it.copy(archived = archived)) }
    }

    suspend fun setLocked(id: String, locked: Boolean) = withContext(Dispatchers.IO) {
        get(id)?.let { updateMeta(it.copy(locked = locked)) }
    }

    /** Move a document to the trash (kept for 30 days, then swept). */
    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val entry = get(id) ?: return@withContext
        val from = dir(id)
        val to = File(trash, id)
        if (to.exists()) to.deleteRecursively()
        from.renameTo(to)
        File(to, "meta.json").takeIf { it.exists() }?.writeText(jsonOf(entry.copy(deletedAt = System.currentTimeMillis())))
    }

    suspend fun restore(id: String) = withContext(Dispatchers.IO) {
        val from = File(trash, id)
        val f = File(from, "meta.json")
        if (f.exists()) {
            val entry = readMeta(f.readText()).copy(deletedAt = null)
            val to = dir(id)
            if (to.exists()) to.deleteRecursively()
            from.renameTo(to)
            writeMeta(entry)
        }
    }

    /** Remove a document for good, along with its text. */
    suspend fun purge(id: String) = withContext(Dispatchers.IO) {
        File(trash, id).deleteRecursively()
        File(root, id).deleteRecursively()
    }

    suspend fun purgeAllDeleted() = withContext(Dispatchers.IO) {
        trash.listFiles()?.forEach { d ->
            val f = File(d, "meta.json")
            val deletedAt = if (f.exists()) runCatching { readMeta(f.readText()).deletedAt }.getOrNull() else null
            if (deletedAt == null || System.currentTimeMillis() - deletedAt > 30L * 24 * 3600 * 1000) d.deleteRecursively()
        }
    }

    // ---------------------------------------------------------------------------------------
    // Folders

    suspend fun folders(): List<Folder> = withContext(Dispatchers.IO) {
        val raw = meta.read("folders")
        if (raw.isNullOrEmpty()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Folder.fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    suspend fun createFolder(name: String): Folder = withContext(Dispatchers.IO) {
        val folder = Folder(UUID.randomUUID().toString(), name, System.currentTimeMillis())
        val list = folders().toMutableList()
        list += folder
        meta.write("folders", JSONArray(list.map { it.toJson().toString() }).toString())
        folder
    }

    suspend fun renameFolder(id: String, name: String) = withContext(Dispatchers.IO) {
        val list = folders().map { if (it.id == id) it.copy(name = name) else it }
        meta.write("folders", JSONArray(list.map { it.toJson().toString() }).toString())
    }

    suspend fun deleteFolder(id: String) = withContext(Dispatchers.IO) {
        val list = folders().filterNot { it.id == id }
        meta.write("folders", JSONArray(list.map { it.toJson().toString() }).toString())
    }

    // ---------------------------------------------------------------------------------------
    // Import and export

    /** Read a file from a system location. */
    suspend fun readUri(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
    }

    /** Write a file to a system location the user picked. */
    suspend fun writeUri(uri: Uri, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
        }.getOrDefault(false)
    }

    /** The display name of a system file. */
    suspend fun displayName(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    /** Import bytes as a new library document under `title`; returns the entry and its JSON. */
    suspend fun importAs(title: String, json: String): DocEntry = create(title, "letter", json)

    // ---------------------------------------------------------------------------------------

    private fun writeMeta(entry: DocEntry) {
        val f = metaFile(entry.id)
        f.writeText(jsonOf(entry))
    }

    private fun jsonOf(entry: DocEntry): String = entry.toJson().toString()

    private fun readMeta(text: String): DocEntry = DocEntry.fromJson(JSONObject(text))
}

fun DocEntry.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("preview", preview)
    put("words", words)
    put("modifiedAt", modifiedAt)
    put("createdAt", createdAt)
    put("pinned", pinned)
    put("locked", locked)
    put("archived", archived)
    if (uri != null) put("uri", uri)
    if (folderId != null) put("folderId", folderId)
    if (deletedAt != null) put("deletedAt", deletedAt)
}

fun DocEntry.Companion.fromJson(o: JSONObject): DocEntry = DocEntry(
    id = o.optString("id"),
    title = o.optString("title", "Untitled"),
    preview = o.optString("preview"),
    words = o.optInt("words"),
    modifiedAt = o.optLong("modifiedAt"),
    createdAt = o.optLong("createdAt"),
    pinned = o.optBoolean("pinned"),
    uri = if (o.isNull("uri")) null else o.optString("uri"),
    locked = o.optBoolean("locked"),
    archived = o.optBoolean("archived"),
    folderId = if (o.isNull("folderId")) null else o.optString("folderId"),
    deletedAt = if (o.isNull("deletedAt")) null else o.optLong("deletedAt"),
)

private fun Folder.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("createdAt", createdAt)
}

private fun Folder.Companion.fromJson(o: JSONObject): Folder = Folder(
    id = o.optString("id"),
    name = o.optString("name"),
    createdAt = o.optLong("createdAt"),
)
