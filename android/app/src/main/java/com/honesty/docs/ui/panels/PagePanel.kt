package com.honesty.docs.ui.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.honesty.docs.data.DocumentView
import com.honesty.docs.data.Session
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

/** The page sizes the setup panel offers. */
val PAGE_SIZES: List<Pair<String, String>> = listOf(
    "letter" to "Letter 8.5×11",
    "a4" to "A4 210×297",
    "legal" to "Legal 8.5×14",
    "a5" to "A5 148×210",
)

/**
 * The Page panel: the paper, its orientation and its margins. A page change goes to the core
 * and the editor keeps its place: the text column is measured in points, so the page a PDF is
 * printed on and the page on screen are the same page.
 */
@Composable
fun PagePanel(session: Session, document: DocumentView) {
    val page = document.page
    val scope = rememberCoroutineScope()

    fun set(json: JSONObject) {
        val merged = JSONObject()
            .put("size", page.size)
            .put("landscape", page.landscape)
            .put("margins", org.json.JSONArray(page.margins.map { it.toDouble() }))
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            merged.put(k, json.get(k))
        }
        scope.launch { session.setPage(merged) }
        session.setDirty(true)
    }

    fun margins(which: Int, value: Float): org.json.JSONArray {
        val m = page.margins.toMutableList()
        m[which] = value
        return org.json.JSONArray(m.map { it.toDouble() })
    }

    PanelScaffold(title = "Page setup") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            GroupLabel("Paper")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PAGE_SIZES) { (id, label) ->
                    Chip(label, selected = page.size == id) { set(JSONObject().put("size", id)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Landscape", style = MaterialTheme.typography.bodyLarge)
                    Text("Turn the page sideways", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = page.landscape, onCheckedChange = { set(JSONObject().put("landscape", it)) })
            }
            Spacer(Modifier.height(10.dp))
            MarginRow("Top", page.margins[0]) { set(JSONObject().put("margins", margins(0, it))) }
            MarginRow("Right", page.margins[1]) { set(JSONObject().put("margins", margins(1, it))) }
            MarginRow("Bottom", page.margins[2]) { set(JSONObject().put("margins", margins(2, it))) }
            MarginRow("Left", page.margins[3]) { set(JSONObject().put("margins", margins(3, it))) }
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Text column", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${page.measure.roundToInt()} pt wide" + if (page.measure > 400) " · set margins to 60–72 pt for comfortable reading" else " · comfortable",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

/** One margin slider: a value in points, from a quarter inch to two inches. */
@Composable
private fun MarginRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${value.roundToInt()} pt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value.coerceIn(18f, 144f), onValueChange = onChange, valueRange = 18f..144f)
    }
}
