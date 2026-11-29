package com.honesty.docs.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.honesty.docs.data.Block
import com.honesty.docs.data.DocumentView
import com.honesty.docs.data.Session
import com.honesty.docs.ui.panels.FindPanel
import com.honesty.docs.ui.panels.FormatPanel
import com.honesty.docs.ui.panels.InsertPanel
import com.honesty.docs.ui.panels.PagePanel
import com.honesty.docs.ui.panels.ParagraphPanel
import com.honesty.docs.ui.panels.TablePanel
import kotlinx.coroutines.launch

/** The bottom sheet's contents: the panel the toolbar asked for, wired to the document. */
@Composable
fun EditorPanelHost(
    panel: Panel,
    document: DocumentView,
    caret: CaretInfo,
    caretPara: Block?,
    session: Session,
    onClose: () -> Unit,
    onFocus: (String, Int?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tableBlock: Block? = document.blocks.firstOrNull { it.isTable && (it.path == caret.path || it.paragraphs().any { p -> p.path == caret.path }) }
        ?: document.blocks.firstOrNull { it.isTable }
    val cell = rememberPair(tableBlock, caret.path)

    when (panel) {
        Panel.Format -> FormatPanel(session, document, caret) { session.setDirty(true) }
        Panel.Paragraph -> ParagraphPanel(session, document, caret)
        Panel.Insert -> InsertPanel(
            session = session,
            document = document,
            caretPath = caret.path,
            onPickImage = { },
            onInsertLink = { },
        )
        Panel.Table -> TablePanel(session, tableBlock, cell) { onClose() }
        Panel.Page -> PagePanel(session, document)
        Panel.Find -> FindPanel(
            document = document,
            onJump = { hit ->
                onFocus(hit.path, hit.index)
                onClose()
            },
            onReplace = { hit, query, replacement ->
                val p = document.paragraph(hit.path) ?: return@FindPanel
                if (query.isEmpty()) return@FindPanel
                val text = p.text().replace(query, replacement, ignoreCase = true)
                scope.launch {
                    session.setItems(p.path, com.honesty.docs.ui.panels.retext(p.items, text), null)
                }
            },
        )
        Panel.None -> Unit
    }
}

@Composable
private fun rememberPair(table: Block?, path: String): Pair<Int, Int> =
    androidx.compose.runtime.remember(table, path) {
        var row = 0
        var col = 0
        table?.rows?.forEachIndexed { r, cells ->
            cells.forEachIndexed { c, blocks ->
                if (blocks.any { it.path == path }) {
                    row = r
                    col = c
                }
            }
        }
        row to col
    }
