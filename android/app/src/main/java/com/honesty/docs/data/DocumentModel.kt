package com.honesty.docs.data

import org.json.JSONArray
import org.json.JSONObject

/** One piece of a paragraph's text in a formatting state (a span the editor can toggle). */
data class Item(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val color: String = "#000000",
    val highlight: String? = null,
    val size: Float = 11f,
    val font: String = "Source Serif 4",
    val vertAlign: String = "base",
    val link: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("text", text)
        put("b", bold)
        put("i", italic)
        put("u", underline)
        put("st", strike)
        put("color", color)
        put("size", size.toDouble())
        put("font", font)
        put("va", vertAlign)
        highlight?.let { put("hl", it) }
        link?.let { put("link", it) }
    }

    companion object {
        fun fromJson(o: JSONObject): Item = Item(
            text = o.optString("text"),
            bold = o.optBoolean("b"),
            italic = o.optBoolean("i"),
            underline = o.optBoolean("u"),
            strike = o.optBoolean("st"),
            color = o.optString("color", "#000000"),
            highlight = if (o.isNull("hl")) null else o.optString("hl", "#ffff00"),
            size = o.optDouble("size", 11.0).toFloat(),
            font = o.optString("font", "Source Serif 4"),
            vertAlign = o.optString("va", "base"),
            link = if (o.isNull("link")) null else o.optString("link"),
        )
    }
}

/** How a list item is marked. */
data class ListInfo(
    val kind: String,
    val level: Int,
    val num: Int,
    val label: String? = null,
)

/** Paragraph formatting (resolved). */
data class ParaFormat(
    val style: String = "Normal",
    val heading: Int = 0,
    val align: String = "left",
    val indentLeft: Float = 0f,
    val indentRight: Float = 0f,
    val indentFirst: Float = 0f,
    val spaceBefore: Float = 0f,
    val spaceAfter: Float = 0f,
    val lineSpacing: Float = 1f,
    val pageBreakBefore: Boolean = false,
    val keepNext: Boolean = false,
    val shading: String? = null,
    val list: ListInfo? = null,
)

/**
 * One block on the page: either a paragraph (the common case, edited in place) or a table
 * (rows of cells, each holding blocks).
 *
 * The text lives in [items]; the editor builds a `Spannable` from them and only writes the
 * items back when the user types, so a paragraph's formatting survives an edit even though
 * Android's text view has no idea about Word styles.
 */
data class Block(
    val path: String,
    val type: String = "para",
    val items: List<Item> = listOf(Item("")),
    val format: ParaFormat = ParaFormat(),
    /** Table grid widths in points. */
    val grid: List<Float> = emptyList(),
    val rows: List<List<List<Block>>> = emptyList(),
) {
    val isTable: Boolean get() = type == "table"
    val isParagraph: Boolean get() = !isTable

    fun text(): String = items.joinToString("") { it.text }

    fun withItems(items: List<Item>): Block = copy(items = if (items.isEmpty()) listOf(Item("")) else items)

    fun withFormat(format: ParaFormat): Block = copy(format = format)

    /** Replace the paragraph at `path` inside this table with `update`'s result. */
    fun updateParagraph(path: String, update: (Block) -> Block): Block {
        if (!isTable) return this
        val newRows = rows.map { row ->
            row.map { cell ->
                cell.map { child -> if (child.path == path) update(child) else child.updateParagraph(path, update) }
            }
        }
        return copy(rows = newRows)
    }

    /** Every paragraph in this block (itself, or a table's cells), in reading order. */
    fun paragraphs(): List<Block> =
        if (isParagraph) listOf(this)
        else rows.flatten().flatten().flatMap { it.paragraphs() }

    companion object {
        fun fromJson(o: JSONObject): Block {
            val type = o.optString("type", "para")
            val path = o.optString("path")
            if (type == "table") {
                val rowsJson = o.optJSONArray("rows") ?: JSONArray()
                val rows = (0 until rowsJson.length()).map { r ->
                    val cellsJson = rowsJson.getJSONObject(r).optJSONArray("cells") ?: JSONArray()
                    (0 until cellsJson.length()).map { c ->
                        val blocksJson = cellsJson.getJSONObject(c).optJSONArray("blocks") ?: JSONArray()
                        (0 until blocksJson.length()).map { b -> fromJson(blocksJson.getJSONObject(b)) }
                    }
                }
                val gridJson = o.optJSONArray("grid") ?: JSONArray()
                val grid = (0 until gridJson.length()).map { gridJson.optDouble(it, 96.0).toFloat() }
                return Block(path = path, type = "table", grid = grid, rows = rows)
            }
            val itemsJson = o.optJSONArray("items") ?: JSONArray()
            val items = (0 until itemsJson.length()).map { Item.fromJson(itemsJson.getJSONObject(it)) }
            val p = o.optJSONObject("p") ?: JSONObject()
            val listJson = p.optJSONObject("list")
            val format = ParaFormat(
                style = p.optString("style", "Normal"),
                heading = p.optInt("h", 0),
                align = p.optString("a", "left"),
                indentLeft = p.optDouble("li", 0.0).toFloat(),
                indentRight = p.optDouble("ri", 0.0).toFloat(),
                indentFirst = p.optDouble("fi", 0.0).toFloat(),
                spaceBefore = p.optDouble("sb", 0.0).toFloat(),
                spaceAfter = p.optDouble("sa", 0.0).toFloat(),
                lineSpacing = p.optDouble("ls", 1.0).toFloat(),
                pageBreakBefore = p.optBoolean("break", false),
                keepNext = p.optBoolean("keep", false),
                shading = if (p.isNull("shade")) null else p.optString("shade"),
                list = listJson?.let {
                    ListInfo(
                        kind = it.optString("kind", "bullet"),
                        level = it.optInt("level", 0),
                        num = it.optInt("num", 0),
                    )
                },
            )
            return Block(path = path, type = "para", items = if (items.isEmpty()) listOf(Item("")) else items, format = format)
        }
    }
}

/** The page setup the model shows. */
data class PageSetup(
    val size: String = "letter",
    val width: Float = 612f,
    val height: Float = 792f,
    val landscape: Boolean = false,
    val margins: List<Float> = listOf(72f, 72f, 72f, 72f),
) {
    val measure: Float get() = width - margins[1] - margins[3]
}

/** A whole document as the core describes it. */
data class DocumentView(
    val blocks: List<Block>,
    val page: PageSetup,
    val title: String,
    val words: Int,
    val chars: Int,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val fileName: String?,
) {
    val paragraphs: List<Block> get() = blocks.flatMap { it.paragraphs() }

    fun paragraph(path: String): Block? = paragraphs.firstOrNull { it.path == path }

    fun withBlocks(blocks: List<Block>): DocumentView = copy(blocks = blocks)

    /** Replace one paragraph by path, wherever it lives (including inside tables). */
    fun updateParagraph(path: String, update: (Block) -> Block): DocumentView =
        copy(blocks = blocks.map { if (it.path == path) update(it) else it.updateParagraph(path, update) })

    fun removeParagraph(path: String): DocumentView {
        val para = paragraph(path) ?: return this
        val parent = path.substringBeforeLast('.', "")
        // A paragraph inside a cell: drop it from its cell, keeping at least one.
        if (parent.isNotEmpty()) {
            return copy(blocks = blocks.map { it.removeParagraphInside(path) })
        }
        if (blocks.size <= 1) return this
        return copy(blocks = blocks.filterNot { it.path == path })
    }

    fun insertParagraph(index: Int, block: Block): DocumentView {
        val list = blocks.toMutableList()
        list.add(index.coerceIn(0, list.size), block)
        return copy(blocks = list)
    }

    companion object {
        fun fromJson(o: JSONObject): DocumentView {
            val pageJson = o.optJSONObject("page") ?: JSONObject()
            val marginsJson = pageJson.optJSONArray("margins") ?: JSONArray()
            val margins = (0 until 4).map { marginsJson.optDouble(it, 72.0).toFloat() }
            val page = PageSetup(
                size = pageJson.optString("size", "letter"),
                width = pageJson.optDouble("w", 612.0).toFloat(),
                height = pageJson.optDouble("h", 792.0).toFloat(),
                landscape = pageJson.optBoolean("landscape", false),
                margins = margins,
            )
            val blocksJson = o.optJSONArray("blocks") ?: JSONArray()
            val blocks = (0 until blocksJson.length()).map { Block.fromJson(blocksJson.getJSONObject(it)) }
            return DocumentView(
                blocks = blocks,
                page = page,
                title = o.optString("title", ""),
                words = o.optInt("words", 0),
                chars = o.optInt("chars", 0),
                canUndo = o.optBoolean("canUndo", false),
                canRedo = o.optBoolean("canRedo", false),
                fileName = if (o.isNull("fileName")) null else o.optString("fileName"),
            )
        }
    }
}

private fun Block.removeParagraphInside(path: String): Block {
    if (!isTable) return this
    return copy(rows = rows.map { row ->
        row.map { cell ->
            val filtered = cell.filterNot { it.path == path }
            if (filtered.isEmpty()) cell else filtered
        }
    })
}
