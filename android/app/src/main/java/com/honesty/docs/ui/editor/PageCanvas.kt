package com.honesty.docs.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.data.Block
import com.honesty.docs.data.DocumentView
import com.honesty.docs.data.Item
import com.honesty.docs.data.ParaFormat
import com.honesty.docs.data.Session
import com.honesty.docs.ui.theme.LocalPageColors
import com.honesty.docs.ui.theme.LocalTextScale

/**
 * The page: the document's blocks, one editable text view per paragraph, laid out on the paper
 * colour. Tables get their own cell grid and are edited through the Table panel; a tap on a row
 * puts the caret in the cell's first paragraph.
 */
@Composable
fun PageCanvas(
    document: DocumentView,
    session: Session,
    listState: LazyListState,
    caret: CaretInfo,
    textScale: Float,
    onCaret: (CaretInfo) -> Unit,
    onText: (String, List<Item>, String) -> Unit,
    onEnter: (String, Int) -> Unit,
    onBackspace: (String) -> Unit,
    onEmptyBackspace: () -> Unit,
) {
    val colors = LocalPageColors.current
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val narrow = config.screenWidthDp < 600
    val pad = if (narrow) 20.dp else 48.dp
    var focusedPath by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(colors.paper)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = pad, end = pad, top = 16.dp, bottom = 200.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "title") {
                var title by remember { mutableStateOf(document.title) }
                val currentTitle by rememberUpdatedState(document.title)
                LaunchedEffect(currentTitle) { if (title.isEmpty()) title = currentTitle }
                Column {
                    Spacer(Modifier.height(18.dp))
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            scope.launch { session.setProperties(it, "") }
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = com.honesty.docs.ui.theme.SerifFamily,
                            fontSize = 30.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = colors.ink,
                            lineHeight = 36.sp,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(
                                    "Untitled",
                                    fontFamily = com.honesty.docs.ui.theme.SerifFamily,
                                    fontSize = 30.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = colors.ink.copy(alpha = 0.25f),
                                )
                            }
                            inner()
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
            items(document.blocks, key = { it.path }) { block ->
                if (block.isTable) {
                    TableBlockView(block, colors, onCellTap = { path ->
                        focusedPath = path
                        onCaret(CaretInfo(path, 0, 0))
                    })
                } else {
                    ParagraphHost(
                        block = block,
                        colors = colors,
                        focused = focusedPath == block.path,
                        onFocus = { focusedPath = block.path },
                        onCaret = onCaret,
                        onText = { items, text -> onText(block.path, items, text) },
                        onEnter = { off -> onEnter(block.path, off) },
                        onBackspace = { onBackspace(block.path) },
                        textScale = textScale,
                        marker = document.markerFor(block.path),
                    )
                }
            }
            item(key = "tail") {
                TailTapZone(
                    onTap = {
                        scope.launch {
                            val last = document.blocks.lastOrNull()?.path
                            val path = session.insertParagraph(last)
                            if (path != null) {
                                focusedPath = path
                                onCaret(CaretInfo(path, 0, 0))
                            }
                        }
                    },
                )
            }
        }
    }
}

/** A paragraph with its list marker in the gutter and its spacing above and below. */
@Composable
private fun ParagraphHost(
    block: Block,
    colors: com.honesty.docs.ui.theme.PageColors,
    focused: Boolean,
    onFocus: () -> Unit,
    onCaret: (CaretInfo) -> Unit,
    onText: (List<Item>, String) -> Unit,
    onEnter: (Int) -> Unit,
    onBackspace: () -> Unit,
    textScale: Float,
    marker: String?,
) {
    val density = LocalDensity.current
    val format = block.format
    val spaceBefore = (format.spaceBefore * density.density / 72f).dp
    val spaceAfter = (format.spaceAfter * density.density / 72f).dp
    val basePad = ((format.spaceBefore) * density.density / 72f)

    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(spaceBefore))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            if (marker != null) {
                Text(
                    marker,
                    color = colors.inkSoft,
                    fontSize = 11.5.sp * textScale,
                    modifier = Modifier.width((format.list?.level ?: 0).let { (18 + it * 20).dp }).padding(top = 2.dp),
                    textAlign = TextAlign.End,
                )
            }
            ParagraphView(
                block = block,
                colors = colors,
                readOnly = false,
                autoFocus = focused,
                onFocusPath = { onFocus() },
                onText = onText,
                onEnter = onEnter,
                onBackspaceAtStart = onBackspace,
                onSelection = onCaret,
                onLink = { },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(spaceAfter))
    }
}

/** The empty space under the last paragraph: a tap makes a new paragraph there. */
@Composable
private fun TailTapZone(onTap: () -> Unit) {
    val current by rememberUpdatedState(onTap)
    Box(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerInput(Unit) { detectTapGestures { current() } },
    )
}

/** The list marker a paragraph shows (its label from the model, or a bullet). */
internal fun DocumentView.markerFor(path: String): String? {
    val p = paragraph(path) ?: return null
    val list = p.format.list ?: return null
    return when (list.kind) {
        "bullet" -> "•"
        else -> null
    }
}
