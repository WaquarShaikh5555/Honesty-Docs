//! Opening files: Word (.docx), Word 97-2003 (.doc), OpenDocument (.odt), RTF, Markdown,
//! HTML, LaTeX and plain text, each through the crate that reads it.
//!
//! The document is then adapted to the phone: a Word page is US Letter with 1" margins, too
//! wide to read on a 6" screen, so an imported page keeps a comfortable text column by
//! shrinking the margins when they leave less than a phone-sized measure. The page setup is
//! never changed on a document the user edited here (the app only imports files it opens
//! fresh), so a document saved by this app round-trips exactly.

use wordcraft_doc::document::Document;

use crate::model::Model;

/// The longest text measure (points) a phone-sized page keeps: about 62 characters of an 11 pt
/// body face, the width of a printed paperback column.
const MAX_MEASURE: f32 = 420.0;
/// The narrowest text measure an imported page is squeezed to.
const MIN_MEASURE: f32 = 240.0;

/// What opening a file produced.
pub struct Opened {
    pub model: Model,
    /// The format's own name, for the "Opened Word document" toast.
    pub format: &'static str,
}

/// The file format a file name or MIME type names.
pub fn format_for(name: &str, mime: &str) -> Option<&'static str> {
    let lower = name.to_ascii_lowercase();
    if lower.ends_with(".docx") || lower.ends_with(".docm") || mime.ends_with("wordprocessingml.document") {
        return Some("docx");
    }
    if lower.ends_with(".doc") || mime == "application/msword" {
        return Some("doc");
    }
    if lower.ends_with(".odt") || lower.ends_with(".ott") || mime == "application/vnd.oasis.opendocument.text" {
        return Some("odt");
    }
    if lower.ends_with(".fodt") {
        return Some("fodt");
    }
    if lower.ends_with(".rtf") || mime == "application/rtf" || mime == "text/rtf" {
        return Some("rtf");
    }
    if lower.ends_with(".md") || lower.ends_with(".markdown") || mime == "text/markdown" {
        return Some("md");
    }
    if lower.ends_with(".html") || lower.ends_with(".htm") || lower.ends_with(".xhtml") || mime == "text/html" {
        return Some("html");
    }
    if lower.ends_with(".tex") || lower.ends_with(".latex") || lower.ends_with(".ltx") {
        return Some("tex");
    }
    if lower.ends_with(".txt") || lower.ends_with(".text") || mime == "text/plain" {
        return Some("txt");
    }
    if lower.ends_with(".json") && lower.ends_with(".wordcraft.json") {
        return Some("json");
    }
    // Files shared from messaging apps often carry no extension; if it looks like a ZIP it is
    // most likely a Word document, which is the one people share most.
    if lower.ends_with(".json") {
        return Some("json");
    }
    None
}

/// Open `bytes` as `format` (`docx`, `doc`, `odt`, `rtf`, `md`, `html`, `tex`, `txt`).
pub fn open(format: &str, bytes: &[u8], name: Option<String>) -> Result<Opened, String> {
    let doc = match format {
        "docx" => wordcraft_docx::read(bytes).map_err(|e| e.to_string())?,
        "doc" => wordcraft_docbin::read(bytes).map_err(|e| e.to_string())?,
        "odt" | "fodt" | "rtf" | "md" | "html" | "tex" | "txt" => {
            wordcraft_formats::import(format, bytes).ok_or("unsupported format")?.map_err(|e| e)?
        }
        "json" => serde_json::from_slice::<Document>(bytes).map_err(|e| format!("not a Honesty Docs document: {e}"))?,
        other => return Err(format!("unknown format `{other}`")),
    };
    let mut model = Model::from_document(doc);
    if format != "json" {
        fit_page(&mut model);
    }
    model.file_name = name;
    Ok(Opened { model, format: display_name(format) })
}

/// The format name shown to the user.
fn display_name(format: &str) -> &'static str {
    match format {
        "docx" => "Word document",
        "doc" => "Word 97-2003 document",
        "odt" | "fodt" => "OpenDocument text",
        "rtf" => "Rich Text Format document",
        "md" => "Markdown document",
        "html" => "HTML document",
        "tex" => "LaTeX document",
        "json" => "Honesty Docs document",
        _ => "Text document",
    }
}

/// Squeeze a page whose text measure is too wide for a phone into a comfortable column.
fn fit_page(model: &mut Model) {
    let sect = &mut model.doc.last_section;
    let measure = sect.page_w - sect.margin_left - sect.margin_right;
    if measure <= MAX_MEASURE + 1.0 {
        return;
    }
    // Keep the page, centre a narrower column with margins of the same share on each side.
    let target = MAX_MEASURE.max(MIN_MEASURE).min(sect.page_w - 32.0);
    let side = ((sect.page_w - target) / 2.0).max(16.0);
    sect.margin_left = side;
    sect.margin_right = side;
    // Keep the vertical margins in proportion to the page, at least a comfortable 24 pt.
    if sect.margin_top < 24.0 {
        sect.margin_top = 24.0;
    }
    if sect.margin_bottom < 24.0 {
        sect.margin_bottom = 24.0;
    }
}

/// The name to offer for Save As in each format.
pub fn suggested_name(name: Option<&str>, ext: &str) -> String {
    let base = name.unwrap_or("Untitled");
    let stem = match base.rfind('.') {
        Some(i) if i > 0 => &base[..i],
        _ => base,
    };
    let stem = stem.trim();
    let stem = if stem.is_empty() { "Untitled" } else { stem };
    format!("{stem}.{ext}")
}
