package com.honesty.docs.data

import com.honesty.docs.core.Engine
import com.honesty.docs.core.EngineException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Where the open document lives: an app-private file, or a system document the user picked. */
data class DocumentRef(
    val uri: String? = null,
    val fileName: String = "Untitled",
    /** True when the file came from (or was saved to) a system location through the SAF. */
    val external: Boolean = false,
    val fileId: String = UUID.randomUUID().toString(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("fileId", fileId)
        put("fileName", fileName)
        put("external", external)
        uri?.let { put("uri", it) }
    }

    companion object {
        fun fromJson(o: JSONObject): DocumentRef = DocumentRef(
            uri = if (o.isNull("uri")) null else o.optString("uri"),
            fileName = o.optString("fileName", "Untitled"),
            external = o.optBoolean("external", false),
            fileId = o.optString("fileId", UUID.randomUUID().toString()),
        )
    }
}

/** The document as the screens see it. */
data class SessionState(
    val document: DocumentView,
    val ref: DocumentRef = DocumentRef(),
    val dirty: Boolean = false,
    val busy: String? = null,
    val error: String? = null,
    val info: String? = null,
    val readOnly: Boolean = false,
    val savedAtMs: Long = 0L,
)

/**
 * One open document and everything the editor can ask it to do.
 *
 * The state lives here; the screens observe [state]. Every edit optimistically updates the
 * text the user sees and posts the same change to the Rust core, which owns the styles,
 * lists, tables and file formats. A reply that carries the whole document replaces the local
 * one, so the two never drift (a rebuild after a structural change is the only time the
 * editor's text views are recreated).
 */
class Session(
    initial: Engine? = null,
    page: String = "letter",
    val scope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    initialRef: DocumentRef = DocumentRef(),
    initialView: DocumentView? = null,
) : AutoCloseable {
    private val engine: Engine = initial ?: Engine(page)

    private val _state = MutableStateFlow(SessionState(document = initialView ?: blankView(page), ref = initialRef))
    val state: StateFlow<SessionState> = _state.asStateFlow()

    /** A generation counter: the editor rebuilds its text views when it changes. */
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation.asStateFlow()

    private var pendingEdits = 0

    // ---------------------------------------------------------------------------------------
    // Lifecycle

    suspend fun refresh() {
        val view = document()
        _state.update { it.copy(document = view) }
    }

    private suspend fun document(): DocumentView {
        val reply = engine.request(JSONObject().put("call", "page").put("page", JSONObject()))
        // `page` answers with its own echo; ask for the document explicitly with a no-op call.
        val full = engine.request(JSONObject().put("call", "stats"))
        val doc = full.optJSONObject("document") ?: reply.optJSONObject("document")
        if (doc != null) return DocumentView.fromJson(doc)
        return _state.value.document
    }

    suspend fun documentJson(): String = engine.documentJson()

    override fun close() = engine.close()

    // ---------------------------------------------------------------------------------------
    // Text edits (the hot path: called on every keystroke, debounced by the screen)

    /** The user typed in paragraph `path`: replace its formatted pieces with [items]. */
    fun setItems(path: String, items: List<Item>, newText: String?) {
        val view = _state.value.document
        _state.update { it.copy(document = view.updateParagraph(path) { p -> p.withItems(items) }, dirty = true) }
        if (newText == null) return
        scope.launch {
            try {
                engine.request(JSONObject().put("call", "items").put("path", path).put("items", itemsToJson(items)))
            } catch (e: EngineException) {
                report(e)
            }
        }
    }

    /** Split a paragraph at a byte offset: Enter in the middle of a paragraph. */
    suspend fun splitParagraph(path: String, offset: Int): String? {
        return try {
            val reply = engine.request(JSONObject().put("call", "splitPara").put("path", path).put("off", offset))
            _generation.update { it + 1 }
            reply.optString("path").takeIf { it.isNotEmpty() }
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    /** Join this paragraph into the one above it (Backspace at a paragraph start). */
    suspend fun joinBack(path: String): Pair<String, Int>? {
        return try {
            val reply = engine.request(JSONObject().put("call", "joinBack").put("path", path))
            if (!reply.optBoolean("done")) return null
            val p = reply.optString("path")
            val caret = reply.optInt("caret", 0)
            _generation.update { it + 1 }
            p to caret
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    suspend fun insertParagraph(afterPath: String?, style: String = "Normal", text: String = ""): String? {
        return try {
            val index = afterPath?.let { path ->
                _state.value.document.blocks.indexOfFirst { it.path == path }.takeIf { it >= 0 }?.plus(1)
            } ?: _state.value.document.blocks.size
            val reply = engine.request(JSONObject().put("call", "insertPara").put("at", index).put("style", style).put("text", text))
            val path = reply.optString("path").takeIf { it.isNotEmpty() }
            if (path != null) {
                _state.update { st ->
                    st.copy(document = st.document.insertParagraph(index, Block(path = path, items = listOf(Item(text)))).let {
                        // Rebuild from the core so the paragraph's style is exact.
                        it
                    }, dirty = true)
                }
                _generation.update { it + 1 }
            }
            path
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    suspend fun deleteParagraph(path: String): Boolean {
        return try {
            val reply = engine.request(JSONObject().put("call", "deletePara").put("path", path))
            if (reply.optBoolean("done")) {
                _state.update { it.copy(document = it.document.removeParagraph(path), dirty = true) }
                _generation.update { it + 1 }
                true
            } else false
        } catch (e: EngineException) {
            report(e)
            false
        }
    }

    // ---------------------------------------------------------------------------------------
    // Formatting

    /** Character formatting over a selection (or the caret's paragraph mark when empty). */
    fun format(fromPath: String, fromOff: Int, toPath: String, toOff: Int, patch: JSONObject) {
        scope.launch {
            try {
                engine.request(
                    JSONObject().put("call", "format")
                        .put("from", JSONObject().put("path", fromPath).put("off", fromOff))
                        .put("to", JSONObject().put("path", toPath).put("off", toOff))
                        .put("patch", patch),
                )
            } catch (e: EngineException) {
                report(e)
            }
        }
    }

    suspend fun formatParagraphs(paths: List<String>, patch: JSONObject) {
        try {
            engine.request(JSONObject().put("call", "para").put("paths", JSONArray(paths)).put("patch", patch))
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun applyStyle(paths: List<String>, style: String) {
        try {
            engine.request(JSONObject().put("call", "style").put("paths", JSONArray(paths)).put("style", style))
            _state.update { st -> st.copy(document = st.document.applyStyleTo(paths, style)) }
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun applyList(paths: List<String>, kind: String?, level: Int = 0, num: Int = 0): Int? {
        return try {
            val reply = engine.request(
                JSONObject().put("call", "list").put("paths", JSONArray(paths))
                    .put("kind", kind ?: JSONObject.NULL).put("level", level).put("num", num),
            )
            if (reply.optBoolean("done")) {
                val id = reply.optInt("num", 0)
                _state.update { st -> st.copy(document = st.document.applyListTo(paths, kind, level, id)) }
                id
            } else null
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    suspend fun clearFormatting(paths: List<String>) {
        try {
            engine.request(JSONObject().put("call", "clear").put("paths", JSONArray(paths)))
            _generation.update { it + 1 }
        } catch (e: EngineException) {
            report(e)
        }
    }

    /** What the toolbar shows for the caret: bold, italic, size, style, alignment… */
    suspend fun formatState(path: String, offset: Int, selStart: Int?, selEnd: Int?): JSONObject? = try {
        val req = JSONObject().put("call", "state").put("path", path).put("off", offset)
        if (selStart != null && selEnd != null) req.put("start", selStart).put("end", selEnd)
        engine.request(req)
    } catch (e: EngineException) {
        report(e)
        null
    }

    // ---------------------------------------------------------------------------------------
    // Tables

    suspend fun insertTable(index: Int, rows: Int, cols: Int): String? {
        return try {
            val reply = engine.request(
                JSONObject().put("call", "table").put("op", "insert").put("at", index).put("rows", rows).put("cols", cols),
            )
            if (reply.optBoolean("done")) {
                _generation.update { it + 1 }
                reply.optJSONObject("table")?.optString("path")
            } else null
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    suspend fun tableOp(path: String, op: String, row: Int, col: Int) {
        try {
            engine.request(JSONObject().put("call", "table").put("path", path).put("op", op).put("row", row).put("col", col))
            _generation.update { it + 1 }
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun shadeCell(path: String, row: Int, col: Int, color: String?) {
        try {
            engine.request(
                JSONObject().put("call", "shadeCell").put("path", path).put("row", row).put("col", col)
                    .put("color", color ?: JSONObject.NULL),
            )
            _generation.update { it + 1 }
        } catch (e: EngineException) {
            report(e)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Page, properties, history

    suspend fun setPage(page: JSONObject) {
        try {
            val reply = engine.request(JSONObject().put("call", "page").put("page", page))
            reply.optJSONObject("page")?.let { p ->
                val margins = p.optJSONArray("margins")
                val setup = PageSetup(
                    size = p.optString("size"),
                    width = p.optDouble("w", 612.0).toFloat(),
                    height = p.optDouble("h", 792.0).toFloat(),
                    landscape = p.optBoolean("landscape"),
                    margins = (0 until 4).map { margins?.optDouble(it, 72.0)?.toFloat() ?: 72f },
                )
                _state.update { it.copy(document = it.document.copy(page = setup), dirty = true) }
            }
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun setProperties(title: String, author: String) {
        try {
            engine.request(JSONObject().put("call", "properties").put("title", title).put("author", author))
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun setTitle(paths: List<String>, title: String) = applyStyle(paths, title)

    suspend fun undo() {
        try {
            val reply = engine.request(JSONObject().put("call", "undo"))
            if (reply.optBoolean("done")) {
                _generation.update { it + 1 }
                refresh()
            }
        } catch (e: EngineException) {
            report(e)
        }
    }

    suspend fun redo() {
        try {
            val reply = engine.request(JSONObject().put("call", "redo"))
            if (reply.optBoolean("done")) {
                _generation.update { it + 1 }
                refresh()
            }
        } catch (e: EngineException) {
            report(e)
        }
    }

    /** The document outline (headings and the title) for the navigation drawer. */
    suspend fun outline(): List<OutlineEntry> = try {
        val reply = engine.request(JSONObject().put("call", "outline"))
        val list = reply.optJSONArray("items") ?: reply
        val arr = if (reply.has("items")) reply.getJSONArray("items") else reply
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            OutlineEntry(
                path = o.optString("path"),
                level = o.optInt("level", 0),
                text = o.optString("text"),
            )
        }
    } catch (e: EngineException) {
        report(e)
        emptyList()
    }

    // ---------------------------------------------------------------------------------------
    // Files

    suspend fun export(format: String): Pair<String, ByteArray>? {
        _state.update { it.copy(busy = "Preparing $format") }
        return try {
            val reply = engine.request(JSONObject().put("call", "export").put("format", format))
            val name = reply.optString("name", "Untitled.$format")
            val bytes = android.util.Base64.decode(reply.optString("base64"), android.util.Base64.DEFAULT)
            _state.update { it.copy(busy = null) }
            name to bytes
        } catch (e: EngineException) {
            report(e)
            null
        }
    }

    suspend fun open(name: String?, mime: String?, bytes: ByteArray): Boolean {
        _state.update { it.copy(busy = "Opening") }
        return try {
            val request = JSONObject().put("call", "open").put("format", "auto")
            name?.let { request.put("name", it) }
            if (!mime.isNullOrEmpty()) request.put("mime", mime)
            val reply = engine.request(request, bytes)
            val view = DocumentView.fromJson(reply)
            _state.update {
                it.copy(
                    document = view,
                    ref = DocumentRef(fileName = name ?: "Untitled"),
                    dirty = false,
                    busy = null,
                    info = null,
                )
            }
            _generation.update { it + 1 }
            true
        } catch (e: EngineException) {
            report(e)
            false
        }
    }

    /** Re-open the core's shell from the app's own JSON (restoring a saved session). */
    suspend fun reloadFromJson(json: String) {
        // The shell is immutable in size; restoring means rebuilding the model from the JSON.
        // Kept for the recovery path: the caller builds a Session from the restored engine.
    }

    // ---------------------------------------------------------------------------------------

    fun setDirty(dirty: Boolean) = _state.update { it.copy(dirty = dirty) }

    fun markSaved(ref: DocumentRef) = _state.update { it.copy(dirty = false, ref = ref, savedAtMs = System.currentTimeMillis()) }

    fun info(message: String?) = _state.update { it.copy(info = message) }

    fun report(error: EngineException) {
        android.util.Log.w("HonestySession", "engine: ${error.message}")
        _state.update { it.copy(error = error.message, busy = null) }
    }

    fun report(message: String) = _state.update { it.copy(error = message, busy = null) }

    fun clearError() = _state.update { it.copy(error = null) }

    fun clearInfo() = _state.update { it.copy(info = null) }

    companion object {
        fun blankView(page: String): DocumentView {
            val (w, h) = when (page) {
                "a4" -> 595f to 842f
                "legal" -> 612f to 1008f
                "a5" -> 420f to 595f
                else -> 612f to 792f
            }
            return DocumentView(
                blocks = listOf(Block(path = "0", items = listOf(Item("")))),
                page = PageSetup(size = page, width = w, height = h),
                title = "",
                words = 0,
                chars = 0,
                canUndo = false,
                canRedo = false,
                fileName = null,
            )
        }

        fun itemsToJson(items: List<Item>): JSONArray {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr
        }
    }
}

data class OutlineEntry(val path: String, val level: Int, val text: String)

// --- Local view updates the core would otherwise have to round-trip -------------------------

private fun DocumentView.applyStyleTo(paths: List<String>, style: String): DocumentView {
    var view = this
    for (path in paths) {
        view = view.updateParagraph(path) { p ->
            p.copy(
                format = p.format.copy(
                    style = style,
                    heading = when (style) {
                        "Heading1" -> 1
                        "Heading2" -> 2
                        "Heading3" -> 3
                        else -> 0
                    },
                ),
            )
        }
    }
    return view
}

private fun DocumentView.applyListTo(paths: List<String>, kind: String?, level: Int, num: Int): DocumentView {
    var view = this
    for (path in paths) {
        view = view.updateParagraph(path) { p ->
            p.copy(
                format = p.format.copy(
                    list = if (kind == null) null else ListInfo(kind = kind, level = level, num = num),
                ),
            )
        }
    }
    return view
}
